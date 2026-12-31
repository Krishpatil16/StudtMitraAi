package com.example.core

import android.content.Context
import android.content.Intent

/**
 * Legacy App Check hook retained as a no-op now that CampusMind uses Cloudflare D1 & Workers AI
 * without Firebase App Check token dependencies.
 */
@Suppress("UNUSED_PARAMETER")
fun configureAppCheck(context: Context, intent: Intent?) = Unit
