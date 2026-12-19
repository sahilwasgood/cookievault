package com.tunevault.helper

import android.app.Application
import com.tunevault.helper.keepalive.KeepAliveWorker

class TuneVaultApp : Application() {
    override fun onCreate() {
        super.onCreate()
        KeepAliveWorker.enqueue(this)
    }
}
