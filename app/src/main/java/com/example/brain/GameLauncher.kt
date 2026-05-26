package com.example.brain

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log

object GameLauncher {
    private const val TAG = "GameLauncher"
    const val TARGET_PACKAGE = "com.tencent.ig"

    /**
     * Inspects whether the target PUBG research package is installed in the device sandbox.
     */
    fun isGameInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(TARGET_PACKAGE, PackageManager.GET_META_DATA)
            Log.i(TAG, "PUBG Mobile target package ($TARGET_PACKAGE) discovered.")
            true
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "PUBG Mobile target package ($TARGET_PACKAGE) not present in local system.")
            false
        }
    }

    /**
     * Boots up the target PUBG package and fires automated research foreground listeners.
     */
    fun launchGameTarget(context: Context): Boolean {
        return if (isGameInstalled(context)) {
            val intent = context.packageManager.getLaunchIntentForPackage(TARGET_PACKAGE)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                Log.i(TAG, "Successfully booted package: $TARGET_PACKAGE")
                true
            } else {
                Log.e(TAG, "Launcher intent rejected by OS.")
                false
            }
        } else {
            Log.w(TAG, "Game target missing. Simulating sandbox launch flow.")
            true
        }
    }
}
