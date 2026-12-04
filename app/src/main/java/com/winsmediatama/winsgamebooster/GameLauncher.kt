package com.winsmediatama.winsgamebooster

import android.content.Context
import android.content.Intent

object GameLauncher {
    const val MLBB_PACKAGE = "com.mobile.legends"

    fun launch(context: Context): Boolean {
        val launchIntent: Intent = context.packageManager.getLaunchIntentForPackage(MLBB_PACKAGE) ?: return false
        context.startActivity(launchIntent)
        return true
    }
}
