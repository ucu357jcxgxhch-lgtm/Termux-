package com.jarvis.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings

object LocationActions {
    private val main = Handler(Looper.getMainLooper())

    // Get a fresh GPS/network fix instead of relying only on stale last-known coordinates.
    fun tell(ctx: Context, s: JarvisService) {
        val fine = ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            s.say("लोकेशन अनुमति चाहिए। ऐप सेटिंग में Location अनुमति चालू करके फिर बोलिए: मेरी लोकेशन बताओ।", true)
            try { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
            return
        }

        try {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = (if (fine) listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                else listOf(LocationManager.NETWORK_PROVIDER))
                .filter { try { lm.isProviderEnabled(it) } catch (_: Exception) { false } }

            if (providers.isEmpty()) {
                s.say("फोन की Location बंद है। GPS चालू करके फिर बोलिए।", true)
                try { ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                return
            }

            var delivered = false
            var best: Location? = null
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (delivered) return
                    delivered = true
                    try { lm.removeUpdates(this) } catch (_: Exception) {}
                    main.removeCallbacksAndMessages(this)
                    val lat = location.latitude
                    val lon = location.longitude
                    s.say("ताज़ा लोकेशन मिल गई। Google Maps खोल रहा हूँ।", true)
                    try {
                        val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                        s.say("लोकेशन मिली, लेकिन Maps नहीं खुला।", true)
                    }
                }
                @Deprecated("Deprecated by Android")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }

            // A recent cached fix is a quick fallback while the fresh request runs.
            for (provider in providers) {
                val cached = try { lm.getLastKnownLocation(provider) } catch (_: Exception) { null }
                if (cached != null && (best == null || cached.time > best!!.time)) best = cached
            }

            val timeout = Runnable {
                if (delivered) return@Runnable
                delivered = true
                try { lm.removeUpdates(listener) } catch (_: Exception) {}
                val fallback = best
                if (fallback != null && System.currentTimeMillis() - fallback.time < 10 * 60 * 1000L) {
                    val lat = fallback.latitude
                    val lon = fallback.longitude
                    s.say("नई लोकेशन नहीं मिली, हाल की लोकेशन Maps में खोल रहा हूँ।", true)
                    try {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) { s.say("Maps नहीं खुला।", true) }
                } else {
                    s.say("अभी GPS से लोकेशन नहीं मिली। बाहर या खुली जगह पर जाकर Location चालू करके फिर कोशिश करें।", true)
                }
            }
            main.postAtTime(timeout, listener, android.os.SystemClock.uptimeMillis() + 15000L)
            for (provider in providers) {
                try { lm.requestSingleUpdate(provider, listener, Looper.getMainLooper()) } catch (_: Exception) {}
            }
        } catch (_: SecurityException) {
            s.say("लोकेशन अनुमति नहीं मिली। ऐप सेटिंग में अनुमति चालू कीजिए।", true)
        } catch (_: Exception) {
            s.say("लोकेशन पढ़ने में दिक्कत हुई। GPS चालू करके फिर कोशिश कीजिए।", true)
        }
    }
}
