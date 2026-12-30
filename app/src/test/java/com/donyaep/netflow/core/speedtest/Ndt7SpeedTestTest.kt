package com.donyaep.netflow.core.speedtest

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class Ndt7SpeedTestTest {
    private val server = MockWebServer()
    private val uploaded = AtomicLong()
    private val socketClosed = CountDownLatch(1)
    private var locate: () -> MockResponse = { locateResponse("/download") }

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.url.encodedPath) {
                "/locate" -> locate()
                "/download" -> webSocket(downloadServer)
                "/endless" -> webSocket(endlessServer)
                "/upload" -> webSocket(uploadServer)
                else -> MockResponse(code = 503)
            }
        }
        server.start()
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `mide bajada, subida y latencia`() = runBlocking {
        val steps = speedTest().run().toList()

        assertEquals(SpeedTestPhase.Connecting, steps.first().phase)
        assertTrue(steps.any { it.phase == SpeedTestPhase.Download })
        assertTrue(steps.any { it.phase == SpeedTestPhase.Upload })

        val result = steps.last()
        assertEquals(SpeedTestPhase.Done, result.phase)
        assertTrue(result.downloadBytesPerSecond!! > 0L)
        assertEquals(23, result.latencyMs)
        assertTrue(uploaded.get() > 0L)
        assertTrue(result.transferredBytes > DOWNLOAD_BYTES)
    }

    @Test
    fun `la subida usa lo que el servidor dice haber recibido`() = runBlocking {
        assertEquals(2_000_000L, speedTest().run().toList().last().uploadBytesPerSecond)
    }

    @Test
    fun `si un servidor no responde prueba el siguiente`() = runBlocking {
        locate = { locateResponse("/caido", "/download") }

        assertEquals(SpeedTestPhase.Done, speedTest().run().toList().last().phase)
    }

    @Test
    fun `sin capacidad en M-Lab avisa de que no hay servidores`() = runBlocking {
        locate = { MockResponse(code = 204) }

        try {
            speedTest().run().toList()
            fail("Debía fallar")
        } catch (_: NoServerAvailableException) {
        }
    }

    @Test
    fun `si ningun servidor responde falla`() = runBlocking {
        locate = { locateResponse("/caido") }

        try {
            speedTest().run().toList()
            fail("Debía fallar")
        } catch (_: IOException) {
        }
    }

    @Test
    fun `cancelar cierra la conexion`() = runBlocking {
        locate = { locateResponse("/endless") }

        speedTest().run().first { it.phase == SpeedTestPhase.Download }

        assertTrue(socketClosed.await(5, TimeUnit.SECONDS))
    }

    private fun speedTest() = Ndt7SpeedTest(
        client = OkHttpClient(),
        locateUrl = server.url("/locate").toString(),
        phaseMillis = 400L,
        phaseLimitMillis = 1_500L,
    )

    private fun locateResponse(vararg downloadPaths: String): MockResponse {
        val base = "ws://${server.hostName}:${server.port}"
        val results = downloadPaths.joinToString(",") { path ->
            """{"urls":{
                "wss:///ndt/v7/download":"$base$path","wss:///ndt/v7/upload":"$base/upload"}}"""
        }
        return MockResponse(body = """{"results":[$results]}""")
    }

    private fun webSocket(listener: WebSocketListener): MockResponse =
        MockResponse.Builder().webSocketUpgrade(listener).build()

    private val downloadServer = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            repeat(DOWNLOAD_BYTES / CHUNK.size) { webSocket.send(CHUNK) }
            webSocket.send("""{"TCPInfo":{"MinRTT":23456,"RTT":30000}}""")
            webSocket.close(1000, null)
        }
    }

    private val endlessServer = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(CHUNK)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = socketClosed.countDown()
    }

    private val uploadServer = object : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
            uploaded.addAndGet(bytes.size.toLong())
            webSocket.send("""{"TCPInfo":{"BytesReceived":500000,"ElapsedTime":250000}}""")
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
        }
    }

    private companion object {
        val CHUNK = ByteArray(8_192).toByteString()
        const val DOWNLOAD_BYTES = 8_192 * 64
    }
}
