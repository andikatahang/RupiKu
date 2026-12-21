package com.nucleus.rupiku

import android.app.Application

class RupiKuApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
