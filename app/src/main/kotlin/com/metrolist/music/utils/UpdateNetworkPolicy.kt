package com.metrolist.music.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.TelephonyManager
import androidx.datastore.preferences.core.edit
import com.metrolist.music.constants.UpdateHomeCountryIsoKey

object UpdateNetworkPolicy {
    suspend fun currentStatus(context: Context): UpdateNetworkStatus {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return UpdateNetworkStatus.NO_CONNECTION
        val capabilities = manager.getNetworkCapabilities(network) ?: return UpdateNetworkStatus.NO_CONNECTION
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
            !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        ) {
            return UpdateNetworkStatus.NO_CONNECTION
        }

        val isMetered = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val telephony = context.getSystemService(TelephonyManager::class.java)
        val simCountry = telephony?.let { runCatching { normalizeUpdateCountryCode(it.simCountryIso) }.getOrNull() }
        val networkCountry = telephony?.let { runCatching { normalizeUpdateCountryCode(it.networkCountryIso) }.getOrNull() }
        val savedHomeCountry = context.dataStore.get(UpdateHomeCountryIsoKey, "")
            .takeIf(String::isNotBlank)
            ?.let(::normalizeUpdateCountryCode)
        val localeCountry = normalizeUpdateCountryCode(java.util.Locale.getDefault().country)
        val homeCountry = savedHomeCountry ?: simCountry ?: localeCountry

        if (savedHomeCountry == null && homeCountry != null) {
            context.dataStore.edit { preferences ->
                if (preferences[UpdateHomeCountryIsoKey].isNullOrBlank()) {
                    preferences[UpdateHomeCountryIsoKey] = homeCountry
                }
            }
        }

        val networkIsCellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        if (!isMetered) return UpdateNetworkStatus.AUTOMATIC
        val carrierReportsRoaming =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && networkIsCellular) {
                !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)
            } else if (networkIsCellular) {
                telephony?.let { runCatching { it.isNetworkRoaming }.getOrDefault(false) } ?: false
            } else {
                false
            }
        return classifyUpdateNetworkStatus(
            networkValidated = true,
            isMetered = isMetered,
            networkIsCellular = networkIsCellular,
            carrierReportsRoaming = carrierReportsRoaming,
            homeCountry = homeCountry,
            networkCountry = networkCountry,
        )
    }
}
