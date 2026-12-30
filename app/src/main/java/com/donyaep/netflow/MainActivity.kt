package com.donyaep.netflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.donyaep.netflow.data.model.ThemeMode
import com.donyaep.netflow.ui.NetFlowApp
import com.donyaep.netflow.ui.theme.NetFlowTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as NetFlowApplication).appContainer
        lifecycleScope.launch {
            // Mide el consumo por app mientras NetFlow está a la vista, para que el Historial lo
            // tenga listo al abrirse.
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                val appUsage = appContainer.appUsageRepository
                if (appUsage.hasAccess()) appUsage.liveUsage.collect {}
            }
        }
        setContent {
            val settings by appContainer.settingsRepository.settings.collectAsStateWithLifecycle()

            NetFlowTheme(themeMode = settings?.themeMode ?: ThemeMode.System) {
                NetFlowApp()
            }
        }
    }
}