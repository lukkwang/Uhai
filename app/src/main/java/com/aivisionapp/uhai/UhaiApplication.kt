package com.aivisionapp.uhai

import android.app.Application
import com.aivisionapp.uhai.data.AppContainer
import com.aivisionapp.uhai.data.DefaultAppContainer

class UhaiApplication : Application()
{
    lateinit var container: AppContainer
    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer()
    }
}