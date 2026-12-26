package com.eggfine.xgo

// Keep this contract independent of the app process and of libxposed service classes.
internal object XTarget {
    const val PACKAGE = "com.twitter.android"
    const val APPLICATION = "com.x.android.XApplication"
    const val REFERENCE_BUILD = 312542001L
    const val MAIN_ACTIVITY = "com.x.android.main.MainActivity"
    const val SETTINGS = "diagnostics"
    const val TIME_INITIALIZATION = "time_application_on_create"

    enum class Mode { UNAVAILABLE, REFERENCE, AUTOMATIC }

    fun mode(build: Long?) = when {
        build == null || build <= 0L -> Mode.UNAVAILABLE
        build == REFERENCE_BUILD -> Mode.REFERENCE
        else -> Mode.AUTOMATIC
    }

    fun accepts(packageName: String, process: String?, firstPackage: Boolean, application: String?) =
        firstPackage && packageName == PACKAGE && process == PACKAGE && application == APPLICATION
}
