package com.donyaep.netflow.data.local

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import com.donyaep.netflow.core.usage.hasUsageAccess
import com.donyaep.netflow.data.model.AppIdentity
import com.donyaep.netflow.data.model.AppTraffic

class AppUsageLocalDataSource(private val context: Context) {
    private val statsManager by lazy {
        context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
    }

    /** Momento de la última consulta, en `elapsedRealtime`; 0 si no hubo ninguna. */
    @Volatile
    var lastQueryElapsedMs = 0L
        private set

    fun hasAccess(): Boolean = context.hasUsageAccess()

    /** Bytes por UID en el intervalo. Vacío si el usuario retiró el acceso. */
    fun readTraffic(startMillis: Long, endMillis: Long): Map<Int, AppTraffic> {
        val totals = HashMap<Int, AppTraffic>()
        try {
            forEachBucket(ConnectivityManager.TYPE_WIFI, startMillis, endMillis) { uid, bytes ->
                val current = totals[uid] ?: AppTraffic(uid)
                totals[uid] = current.copy(wifiBytes = current.wifiBytes + bytes)
            }
            // Antes de Android 10 la red móvil exige el identificador de la SIM, que pide el
            // permiso READ_PHONE_STATE. La app no lo declara, así que ahí solo se lee WiFi.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                forEachBucket(ConnectivityManager.TYPE_MOBILE, startMillis, endMillis) { uid, bytes ->
                    val current = totals[uid] ?: AppTraffic(uid)
                    totals[uid] = current.copy(mobileBytes = current.mobileBytes + bytes)
                }
            }
        } catch (_: SecurityException) {
            return emptyMap()
        } finally {
            lastQueryElapsedMs = SystemClock.elapsedRealtime()
        }
        return totals
    }

    fun identify(uid: Int): AppIdentity {
        when {
            uid == NetworkStats.Bucket.UID_REMOVED -> return AppIdentity("Apps desinstaladas")
            uid == NetworkStats.Bucket.UID_TETHERING -> return AppIdentity("Internet compartido")
            uid < Process.FIRST_APPLICATION_UID -> return AppIdentity("Sistema Android")
        }
        val packageManager = context.packageManager
        val packages = packageManager.getPackagesForUid(uid).orEmpty()
        val packageName = packages.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null }
            ?: packages.firstOrNull()
            ?: return OTHER_SERVICES
        return try {
            val info = packageManager.getApplicationInfo(packageName, 0)
            AppIdentity(packageManager.getApplicationLabel(info).toString(), packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            OTHER_SERVICES
        }
    }

    private inline fun forEachBucket(
        networkType: Int,
        startMillis: Long,
        endMillis: Long,
        onBucket: (uid: Int, bytes: Long) -> Unit,
    ) {
        statsManager.querySummary(networkType, null, startMillis, endMillis)?.use { stats ->
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                onBucket(bucket.uid, bucket.rxBytes + bucket.txBytes)
            }
        }
    }

    private companion object {
        // Paquetes que el sistema oculta a esta app porque no tienen icono en el lanzador.
        val OTHER_SERVICES = AppIdentity("Otros servicios")
    }
}
