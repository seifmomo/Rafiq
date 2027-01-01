package com.rafiq.app.data.remote.api

import com.rafiq.app.BuildConfig

/**
 * Backend endpoints come from the build type:
 *  - debug   -> http://10.0.2.2:3000/api/ by default (override with RAFIQ_DEBUG_API_BASE_URL)
 *  - release -> https://api.rafiq.app/api/ by default (override with RAFIQ_RELEASE_API_BASE_URL)
 * Cleartext HTTP is only permitted in debug builds (see src/debug/AndroidManifest.xml).
 */
object ApiConstants {
    val BASE_URL: String = BuildConfig.API_BASE_URL
    const val CONNECT_TIMEOUT = 8L
    // 60s so free hosts that cold-start after idling (e.g. Render free) can
    // still answer the first request instead of failing at 8-20s.
    const val READ_TIMEOUT = 60L
    const val WRITE_TIMEOUT = 15L
}
