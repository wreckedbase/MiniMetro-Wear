package com.metromini.wear

import android.app.Application
import com.metromini.wear.engine.MetronomeController

class MetroMiniApp : Application() {
    lateinit var controller: MetronomeController
        private set

    override fun onCreate() {
        super.onCreate()
        controller = MetronomeController(this)
    }
}
