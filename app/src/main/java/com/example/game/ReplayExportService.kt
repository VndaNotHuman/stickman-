package com.example.game

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Foreground service keeping replay MP4 export alive even if the user navigates away,
 * returns to the main menu, or starts another match.
 *
 * Uses foregroundServiceType="dataSync" for Android 14+ policy compliance.
 */
class ReplayExportService : Service() {

    private var notifManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                ReplayExportManager.cancelExport(this, fromService = true)
                stopForegroundCompat(removeNotification = true)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val replay = ReplayExportManager.peekPendingReplay()
                if (replay == null) {
                    stopForegroundCompat(removeNotification = true)
                    stopSelf()
                    return START_NOT_STICKY
                }
                val initialFile = ReplayVideoExporter.buildFileName(replay)
                val estBytes = ReplayVideoExporter.estimateInitialBytes(replay)
                val initialNotif = buildProgressNotification(
                    title = "Mengexport video... 0%",
                    text = "${ReplaySizeFormat.formatMb(0L)} dari sekitar ${ReplaySizeFormat.formatMb(estBytes)} • $initialFile",
                    percent = 0
                )
                startForegroundSafe(initialNotif)

                ReplayExportManager.runExportJob(
                    appContext = applicationContext,
                    replay = replay,
                    onNotifyProgress = { prog ->
                        val text = "${ReplaySizeFormat.formatMb(prog.currentBytes)} dari sekitar ${ReplaySizeFormat.formatMb(prog.estimatedTotalBytes)} • ${prog.fileName}"
                        notifySafe(
                            NOTIF_ID_PROGRESS,
                            buildProgressNotification(
                                title = "Mengexport video... ${prog.percent}%",
                                text = text,
                                percent = prog.percent
                            )
                        )
                    },
                    onNotifyDone = { finalState ->
                        when (finalState) {
                            is ReplayExportUiState.Success -> {
                                stopForegroundCompat(removeNotification = true)
                                notifySafe(NOTIF_ID_RESULT, buildSuccessNotification(finalState))
                            }
                            is ReplayExportUiState.Error -> {
                                stopForegroundCompat(removeNotification = true)
                                notifySafe(NOTIF_ID_RESULT, buildErrorNotification(finalState.message))
                            }
                            is ReplayExportUiState.Cancelled -> {
                                stopForegroundCompat(removeNotification = true)
                                runCatching { notifManager?.cancel(NOTIF_ID_PROGRESS) }
                            }
                            else -> stopForegroundCompat(removeNotification = true)
                        }
                        stopSelf()
                    }
                )
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafe(notification: Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIF_ID_PROGRESS,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIF_ID_PROGRESS, notification)
            }
        }
    }

    private fun stopForegroundCompat(removeNotification: Boolean) {
        runCatching {
            val mode = if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH
            stopForeground(mode)
        }
    }

    private fun notifySafe(id: Int, notification: Notification) {
        runCatching {
            notifManager?.notify(id, notification)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = notifManager ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Export Video Replay",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Progres dan hasil download video MP4 replay"
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(ch)
            }
        }
    }

    private fun buildProgressNotification(title: String, text: String, percent: Int): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = Intent(this, ReplayExportService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPi = PendingIntent.getService(
            this,
            101,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setProgress(100, percent.coerceIn(0, 100), percent == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPi)
            .addAction(0, "Batal", cancelPi)
            .build()
    }

    private fun buildSuccessNotification(state: ReplayExportUiState.Success): Notification {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(state.uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openPi = PendingIntent.getActivity(
            this,
            102,
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val sizeText = ReplaySizeFormat.formatMb(state.sizeBytes)
        val body = "$sizeText • ${state.fileName} — Ketuk untuk membuka video"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Video berhasil didownload ($sizeText)")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
    }

    private fun buildErrorNotification(reason: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Gagal download MP4")
            .setContentText(reason)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
            .setAutoCancel(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "replay_export_channel"
        const val ACTION_START = "com.example.action.REPLAY_EXPORT_START"
        const val ACTION_CANCEL = "com.example.action.REPLAY_EXPORT_CANCEL"
        private const val NOTIF_ID_PROGRESS = 4401
        private const val NOTIF_ID_RESULT = 4402

        fun start(context: Context) {
            val intent = Intent(context, ReplayExportService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancel(context: Context) {
            val intent = Intent(context, ReplayExportService::class.java).apply {
                action = ACTION_CANCEL
            }
            runCatching { context.startService(intent) }
        }
    }
}
