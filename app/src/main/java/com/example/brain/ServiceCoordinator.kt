package com.example.brain

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log

class ServiceCoordinator(private val context: Context, private val onServiceBind: (CoreController) -> Unit) {
    companion object {
        private const val TAG = "ServiceCoordinator"
    }

    private var boundService: CoreController? = null
    private var isBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as CoreController.LocalBinder
            boundService = binder.getService()
            isBound = true
            onServiceBind(binder.getService())
            Log.i(TAG, "Service binding verified.")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            boundService = null
            isBound = false
            Log.i(TAG, "Service unbound from connection.")
        }
    }

    fun startAndBindService() {
        val intent = Intent(context, CoreController::class.java)
        try {
            context.startService(intent)
            context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            Log.d(TAG, "Foreground service boot command complete.")
        } catch (e: Exception) {
            Log.e(TAG, "Service boot failure: ${e.message}")
        }
    }

    fun unbindService() {
        if (isBound) {
            context.unbindService(connection)
            isBound = false
            Log.v(TAG, "Unbind sequence executed.")
        }
    }
}
