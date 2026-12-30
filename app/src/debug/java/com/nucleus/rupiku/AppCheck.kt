package com.nucleus.rupiku

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Token bersama diambil dari `appCheckDebugToken` di local.properties saat build, jadi cukup didaftarkan sekali di konsol
 * Firebase untuk semua HP. Tanpa itu, tiap HP membuat token sendiri yang harus didaftarkan satu per satu.
 */
internal fun Application.installAppCheck() {
    if (BuildConfig.APP_CHECK_DEBUG_TOKEN.isNotEmpty()) {
        // shortcut: nama file dan kunci milik firebase-appcheck-debug 19.x; mulai 20.x ganti dengan resource firebase_app_check_debug_token.
        getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.${FirebaseApp.getInstance().persistenceKey}",
            Context.MODE_PRIVATE,
        ).edit().putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", BuildConfig.APP_CHECK_DEBUG_TOKEN).apply()
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
