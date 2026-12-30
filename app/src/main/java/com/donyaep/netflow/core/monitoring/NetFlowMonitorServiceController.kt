package com.donyaep.netflow.core.monitoring

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import com.donyaep.netflow.NetFlowApplication
import com.donyaep.netflow.core.notification.NetFlowNotificationFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

object NetFlowMonitorServiceController {
    fun start(context: Context) {
        persistRestoreAfterBoot(context, true)
        val intent = Intent(context, NetFlowMonitorService::class.java).apply {
            action = NetFlowMonitorService.ACTION_START
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stop(context: Context) {
        val intent = Intent(context, NetFlowMonitorService::class.java).apply {
            action = NetFlowMonitorService.ACTION_STOP
        }
        context.startService(intent)
    }

    /** Pone a cero lo que el servicio lleva en memoria. En pausa no hay nada que reiniciar. */
    fun resetToday(context: Context) {
        if (!MonitoringStateStore.state.value.isRunning) return
        val intent = Intent(context, NetFlowMonitorService::class.java).apply {
            action = NetFlowMonitorService.ACTION_RESET_TODAY
        }
        context.startService(intent)
    }

    /**
     * Detiene el monitoreo, quita la app de Recientes y termina el proceso, que es lo que
     * libera la memoria. Al abrirla otra vez, Inicio vuelve a arrancar el monitoreo.
     */
    suspend fun closeApp(activity: Activity) {
        val app = activity.application as NetFlowApplication
        app.appContainer.settingsRepository.updateRestoreMonitoringAfterBoot(false)
        // El servicio es START_STICKY: si siguiera iniciado al morir el proceso, el sistema
        // lo volvería a levantar.
        activity.stopService(Intent(activity, NetFlowMonitorService::class.java))
        withTimeoutOrNull(SERVICE_STOP_TIMEOUT_MS) { MonitoringStateStore.state.first { !it.isRunning } }
        val notificationManager = activity.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NetFlowNotificationFactory.notificationId)
        activity.finishAndRemoveTask()
        Process.killProcess(Process.myPid())
    }

    private const val SERVICE_STOP_TIMEOUT_MS = 2_000L

    fun persistRestoreAfterBoot(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val settingsRepository = (appContext as NetFlowApplication).appContainer.settingsRepository
        CoroutineScope(Dispatchers.IO).launch {
            settingsRepository.updateRestoreMonitoringAfterBoot(enabled)
        }
    }
}