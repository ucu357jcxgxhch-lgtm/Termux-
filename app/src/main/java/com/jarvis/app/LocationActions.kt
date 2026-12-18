package com.jarvis.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings

object LocationActions {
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
            val providers = if (fine) listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER) else listOf(LocationManager.NETWORK_PROVIDER)
            var best: Location? = null
            for (provider in providers) {
                val loc = try { lm.getLastKnownLocation(provider) } catch (_: SecurityException) { null }
                if (loc != null && (best == null || loc.time > best.time)) best = loc
            }
            if (best == null) {
                s.say("ताज़ा लोकेशन नहीं मिली। GPS चालू करके फिर कोशिश कीजिए।", true)
                try { ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                return
            }
            val lat = best.latitude
            val lon = best.longitude
            s.say("लोकेशन मिल गई। नक्शे में खोल रहा हूँ।", true)
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: SecurityException) {
            s.say("लोकेशन अनुमति नहीं मिली। ऐप सेटिंग में अनुमति चालू कीजिए।", true)
        } catch (_: Exception) {
            s.say("लोकेशन पढ़ने में दिक्कत हुई। GPS चालू करके फिर कोशिश कीजिए।", true)
        }
    }
}