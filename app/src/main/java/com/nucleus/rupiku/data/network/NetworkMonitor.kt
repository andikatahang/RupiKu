package com.nucleus.rupiku.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** True selama jaringan bawaan benar-benar tersambung ke internet, bukan sekadar terhubung ke Wi-Fi. */
fun observeOnline(context: Context): Flow<Boolean> = callbackFlow {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(capabilities.isOnline())
        }

        override fun onLost(network: Network) {
            trySend(false)
        }
    }
    // Tanpa jaringan sama sekali callback tidak pernah dipanggil, jadi keadaan awal dikirim sendiri.
    trySend(manager.getNetworkCapabilities(manager.activeNetwork)?.isOnline() == true)
    manager.registerDefaultNetworkCallback(callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()

private fun NetworkCapabilities.isOnline(): Boolean = hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
