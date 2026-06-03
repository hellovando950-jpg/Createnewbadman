package com.example.sieve

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

class SieveBackgroundService : Service() {

    override fun onCreate() {
        super.onCreate()
        Log.d("SieveBgService", "Sieve background execution pipeline created")
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("SieveBgService", "Sieve background execution pipeline started")
        
        try {
            val notification = createNotification()
            startForeground(9981, notification)
        } catch (e: Exception) {
            Log.e("SieveBgService", "Failed to start foreground service", e)
        }
        
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotification(): Notification {
        val builder = NotificationCompat.Builder(this, "sieve_pipeline_channel")
            .setContentTitle("Sieve Quant Terminal Active")
            .setContentText("HFT parallel tick scanner & autotrade router running in background.")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "sieve_pipeline_channel",
                "Sieve Quant Scanner Channel",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps parallel tick scanning and auto-trade integration alive in background."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }
}
