package com.cookievault.app

import android.app.Application
import com.cookievault.app.keepalive.KeepAliveWorker

class CookieVaultApp : Application() {
    override fun onCreate() {
        super.onCreate()
        KeepAliveWorker.enqueue(this)
    }
}
