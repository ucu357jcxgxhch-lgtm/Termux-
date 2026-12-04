package com.jarvis.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract

// नाम बोलकर फोन लगाना (Contacts की अनुमति चाहिए)
object ContactCaller {

    fun call(ctx: Context, spoken: String): String {
        val digits = spoken.filter { it.isDigit() }
        if (digits.length >= 6) return dial(ctx, digits, spoken)

        if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return "पहले सेटिंग में Contacts की अनुमति दीजिए"
        }
        val latin = folderName(spoken)
        val hit = find(ctx, spoken) ?: (if (latin.isNotBlank()) find(ctx, latin.replace('_', ' ')) else null)
            ?: return "$spoken नाम का नंबर नहीं मिला"
        return dial(ctx, hit.second, hit.first)
    }

    private fun find(ctx: Context, name: String): Pair<String, String>? {
        return try {
            ctx.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                arrayOf("%$name%"),
                null
            )?.use { c ->
                if (c.moveToFirst()) Pair(c.getString(0) ?: name, c.getString(1) ?: "") else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun dial(ctx: Context, number: String, label: String): String {
        return try {
            val granted = ctx.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
            val i = Intent(if (granted) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            if (granted) "$label को फोन लगा रहा हूँ" else "$label का नंबर खोल दिया, हरा बटन दबाइए"
        } catch (e: Exception) {
            "फोन नहीं लग पाया"
        }
    }
}
