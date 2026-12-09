package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

const val CONTACT_ADMIN_URL = "https://t.me/qzapp128"

fun openContactAdmin(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_ADMIN_URL)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "Unable to open Telegram link ($CONTACT_ADMIN_URL)",
            Toast.LENGTH_SHORT
        ).show()
    }
}
