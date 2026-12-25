package com.eggfine.xgo

import android.app.Application
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class XgoApplication : Application(), XposedServiceHelper.OnServiceListener {
    private val currentService = MutableStateFlow<XposedService?>(null)
    internal val service = currentService.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        currentService.value = service
    }

    override fun onServiceDied(service: XposedService) {
        currentService.compareAndSet(service, null)
    }
}
