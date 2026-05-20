package com.virtualaction

import android.app.Application

class VirtualActionApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TokenStore.ensureToken(this)
        TapHttpServer.start(this)
    }
}
