package com.donyaep.netflow.core.monitoring

import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import java.util.concurrent.ConcurrentHashMap

data class PhysicalNetwork(val interfaceName: String, val type: NetworkType)

/**
 * Mantiene la lista de redes WiFi y móviles con internet, sin contar las VPN. Llama a
 * [onNewInterface] cuando aparece una, para leer su contador antes de que avance.
 */
class PhysicalNetworkTracker(
    private val connectivityManager: ConnectivityManager,
    private val onNewInterface: () -> Unit,
) {
    // El sistema llama desde un hilo propio y el bucle de muestreo lee desde el suyo.
    private val types = ConcurrentHashMap<Network, NetworkType>()
    private val interfaceNames = ConcurrentHashMap<Network, String>()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            types[network] = networkCapabilities.toNetworkType()
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            val name = linkProperties.interfaceName ?: return
            if (interfaceNames.put(network, name) != name) onNewInterface()
        }

        override fun onLost(network: Network) {
            types.remove(network)
            interfaceNames.remove(network)
        }
    }

    val networks: List<PhysicalNetwork>
        get() = interfaceNames
            .mapNotNull { (network, name) -> types[network]?.let { type -> PhysicalNetwork(name, type) } }
            .filter { it.type != NetworkType.None }
            .distinctBy { it.interfaceName }

    fun start() {
        // NetworkRequest ya excluye las VPN por defecto (NET_CAPABILITY_NOT_VPN).
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, callback)
    }

    fun stop() {
        connectivityManager.unregisterNetworkCallback(callback)
        types.clear()
        interfaceNames.clear()
    }
}

fun NetworkCapabilities.toNetworkType(): NetworkType = when {
    hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.Wifi
    hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.Mobile
    else -> NetworkType.None
}
