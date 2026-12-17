package com.h2ocompanion.app.ui

import android.content.Context
import android.content.Intent

/**
 * Starts a settings or browser activity when the device has a handler for it.
 * Heavily customized devices occasionally omit platform settings screens.
 */
fun tryStartActivity(context: Context, intent: Intent): Boolean =
    try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
