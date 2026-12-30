package com.donyaep.netflow.core.speedtest

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import okio.utf8Size
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import kotlin.random.Random

enum class SpeedTestPhase {
    Connecting,
    Download,
    Upload,
    Done,
}

/** Lo medido hasta el momento. Las velocidades son la media desde que empezó cada sentido. */
data class SpeedTestProgress(
    val phase: SpeedTestPhase = SpeedTestPhase.Connecting,
    /** Avance de 0 a 1 dentro de [phase]. */
    val fraction: Float = 0f,
    val downloadBytesPerSecond: Long? = null,
    val uploadBytesPerSecond: Long? = null,
    val latencyMs: Int? = null,
    val transferredBytes: Long = 0L,
    /** La bajada tuvo caídas bruscas de velocidad. */
    val isUnstable: Boolean = false,
)

/** M-Lab no dio servidor: se pasó su máximo de pruebas al día o no le queda capacidad. */
class NoServerAvailableException : IOException("M-Lab no ofreció ningún servidor")

/**
 * Test de velocidad contra los servidores de M-Lab con su protocolo ndt7: una conexión que baja
 * datos durante unos diez segundos y otra que los sube.
 *
 * Especificación: https://github.com/m-lab/ndt-server/blob/main/spec/ndt7-protocol.md
 */
class Ndt7SpeedTest(
    private val client: OkHttpClient,
    private val locateUrl: String = LOCATE_URL,
    private val phaseMillis: Long = 10_000L,
    private val phaseLimitMillis: Long = 13_000L,
) {
    /** Hace una prueba completa. Cancelar la recolección cierra la conexión en curso. */
    fun run(): Flow<SpeedTestProgress> = flow {
        var progress = SpeedTestProgress()
        emit(progress)

        val servers = locateServers()
        lateinit var server: Server
        var connected = false
        for ((index, candidate) in servers.withIndex()) {
            val stability = StabilityMeter()
            try {
                download(candidate.downloadUrl).collect { reading ->
                    connected = true
                    stability.add(reading.elapsedMicros, reading.transferredBytes)
                    progress = progress.copy(
                        phase = SpeedTestPhase.Download,
                        fraction = fractionOf(reading),
                        downloadBytesPerSecond = reading.bytesPerSecond,
                        latencyMs = reading.minRttMicros?.let { (it / 1_000L).toInt() } ?: progress.latencyMs,
                        transferredBytes = reading.transferredBytes,
                        isUnstable = stability.isUnstable,
                    )
                    emit(progress)
                }
                server = candidate
                break
            } catch (exception: IOException) {
                // Si el servidor no llegó a responder se prueba el siguiente.
                if (connected || index == servers.lastIndex) throw exception
            }
        }

        val downloaded = progress.transferredBytes
        progress = progress.copy(phase = SpeedTestPhase.Upload, fraction = 0f)
        emit(progress)
        upload(server.uploadUrl).collect { reading ->
            progress = progress.copy(
                fraction = fractionOf(reading),
                uploadBytesPerSecond = reading.bytesPerSecond,
                transferredBytes = downloaded + reading.transferredBytes,
            )
            emit(progress)
        }
        emit(progress.copy(phase = SpeedTestPhase.Done, fraction = 1f))
    }.flowOn(Dispatchers.IO)

    private fun fractionOf(reading: Reading): Float =
        (reading.elapsedMicros / 1_000f / phaseMillis).coerceIn(0f, 1f)

    private suspend fun locateServers(): List<Server> = runInterruptible(Dispatchers.IO) {
        client.newCall(Request.Builder().url(locateUrl).build()).execute().use { response ->
            if (response.code == HttpURLConnection.HTTP_NO_CONTENT) throw NoServerAvailableException()
            if (!response.isSuccessful) throw IOException("Locate respondió ${response.code}")
            parseServers(response.body.string()).ifEmpty { throw NoServerAvailableException() }
        }
    }

    private fun parseServers(body: String): List<Server> = try {
        val results = JSONObject(body).optJSONArray("results")
        List(results?.length() ?: 0) { results!!.getJSONObject(it) }.mapNotNull { result ->
            val urls = result.optJSONObject("urls") ?: return@mapNotNull null
            Server(
                downloadUrl = urls.optString(DOWNLOAD_KEY).ifEmpty { return@mapNotNull null },
                uploadUrl = urls.optString(UPLOAD_KEY).ifEmpty { return@mapNotNull null },
            )
        }
    } catch (exception: JSONException) {
        throw IOException("Respuesta de Locate ilegible", exception)
    }

    private fun download(url: String): Flow<Reading> = callbackFlow {
        val listener = object : WebSocketListener() {
            private var startNanos = 0L
            private var bytes = 0L
            private var minRttMicros: Long? = null

            override fun onOpen(webSocket: WebSocket, response: Response) {
                startNanos = System.nanoTime()
                launch {
                    delay(phaseLimitMillis)
                    close()
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) = count(bytes.size.toLong())

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseTcpInfo(text)?.optLong("MinRTT")?.takeIf { it > 0L }?.let { minRttMicros = it }
                count(text.utf8Size())
            }

            private fun count(size: Long) {
                bytes += size
                val elapsedMicros = (System.nanoTime() - startNanos) / 1_000L
                trySend(Reading(bytes, elapsedMicros, bytes, minRttMicros))
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(NORMAL_CLOSURE, null)
                close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(failureUnlessFinished(startNanos, t))
            }
        }
        val socket = client.newWebSocket(request(url), listener)
        awaitClose { socket.cancel() }
    }.conflate()

    private fun upload(url: String): Flow<Reading> = callbackFlow {
        val listener = object : WebSocketListener() {
            private var startNanos = 0L

            @Volatile
            private var sentBytes = 0L

            // Una vez que el servidor informa de lo que recibe, esa cuenta manda: la del teléfono
            // incluye lo que aún está en los búferes del sistema sin haber salido.
            @Volatile
            private var serverReports = false

            override fun onOpen(webSocket: WebSocket, response: Response) {
                startNanos = System.nanoTime()
                launch { sendUntilTimeout(webSocket) }
            }

            private suspend fun sendUntilTimeout(webSocket: WebSocket) {
                var message = randomMessage(MIN_MESSAGE_BYTES)
                var enqueued = 0L
                var elapsedMicros = 0L
                while (elapsedMicros < phaseMillis * 1_000L) {
                    if (webSocket.queueSize() + message.size > MAX_QUEUE_BYTES) {
                        delay(QUEUE_POLL_MILLIS)
                    } else {
                        if (!webSocket.send(message)) break
                        enqueued += message.size
                    }
                    sentBytes = enqueued - webSocket.queueSize()
                    elapsedMicros = (System.nanoTime() - startNanos) / 1_000L
                    if (!serverReports && sentBytes > 0L) {
                        trySend(Reading(sentBytes, elapsedMicros, sentBytes))
                    }
                    // Mensajes pequeños en redes lentas y grandes en las rápidas, como pide ndt7.
                    if (message.size < MAX_MESSAGE_BYTES && message.size < sentBytes / 16) {
                        message = randomMessage(message.size * 2)
                    }
                }
                webSocket.close(NORMAL_CLOSURE, null)
                // Lo que quede en la cola ya no cuenta: solo se espera a la última medición.
                delay(CLOSE_GRACE_MILLIS)
                close()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val tcpInfo = parseTcpInfo(text) ?: return
                val received = tcpInfo.optLong("BytesReceived")
                val elapsedMicros = tcpInfo.optLong("ElapsedTime")
                if (received <= 0L || elapsedMicros <= 0L) return
                serverReports = true
                trySend(Reading(received, elapsedMicros, maxOf(sentBytes, received)))
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(NORMAL_CLOSURE, null)
                close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(failureUnlessFinished(startNanos, t))
            }
        }
        val socket = client.newWebSocket(request(url), listener)
        awaitClose { socket.cancel() }
    }.conflate()

    // Algunos servidores cortan la conexión al terminar en vez de cerrarla: con más de media
    // prueba hecha, la medida vale.
    private fun failureUnlessFinished(startNanos: Long, cause: Throwable): Throwable? {
        val elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000L
        if (startNanos != 0L && elapsedMillis > phaseMillis / 2) return null
        return cause as? IOException ?: IOException(cause)
    }

    private fun request(url: String): Request =
        Request.Builder().url(url).header("Sec-WebSocket-Protocol", SUBPROTOCOL).build()

    private fun parseTcpInfo(text: String): JSONObject? = try {
        JSONObject(text).optJSONObject("TCPInfo")
    } catch (_: JSONException) {
        null
    }

    private fun randomMessage(size: Int): ByteString = Random.nextBytes(size).toByteString()

    private class Server(val downloadUrl: String, val uploadUrl: String)

    private class Reading(
        measuredBytes: Long,
        val elapsedMicros: Long,
        val transferredBytes: Long,
        val minRttMicros: Long? = null,
    ) {
        val bytesPerSecond: Long =
            if (elapsedMicros > 0L) (measuredBytes * 1_000_000.0 / elapsedMicros).toLong() else 0L
    }

    private companion object {
        const val LOCATE_URL = "https://locate.measurementlab.net/v2/nearest/ndt/ndt7"
        const val DOWNLOAD_KEY = "wss:///ndt/v7/download"
        const val UPLOAD_KEY = "wss:///ndt/v7/upload"
        const val SUBPROTOCOL = "net.measurementlab.ndt.v7"
        const val NORMAL_CLOSURE = 1000
        const val MIN_MESSAGE_BYTES = 1 shl 13
        const val MAX_MESSAGE_BYTES = 1 shl 20

        // OkHttp cierra la conexión si la cola pasa de 16 MB.
        const val MAX_QUEUE_BYTES = 8L shl 20
        const val QUEUE_POLL_MILLIS = 2L
        const val CLOSE_GRACE_MILLIS = 500L
    }
}
