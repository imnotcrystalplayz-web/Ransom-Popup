package com.crystalplayz.ransom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import kotlin.random.Random

class RansomOverlayService : Service() {
    companion object {
        const val EXTRA_DURATION = "duration_seconds"
        private const val CHANNEL_ID = "ransom_encounter"
        private const val NOTIFICATION_ID = 1001
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private var overlay: FrameLayout? = null
    private var player: MediaPlayer? = null
    private var countdownEndsAt = 0L
    private var ending = false
    private var destroyed = false
    private var durationSeconds = 90

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("RANSOM.exe is running")
            .setContentText("Your visual encounter is active. Close the app from Recents to stop it.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        durationSeconds = (intent?.getIntExtra(EXTRA_DURATION, 90) ?: 90).coerceIn(1, 3600)
        startEncounter()
        return START_NOT_STICKY
    }

    private fun startEncounter() {
        if (overlay != null) return
        val root = FrameLayout(this)
        overlay = root
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        windowManager.addView(root, params)

        showImage("ransom_appear.png", 0.62f)
        playAudio("R4NS0M_CAUGHT_YOU.mp3") { }
        handler.postDelayed({
            if (destroyed || ending) return@postDelayed
            showImage("ransom_stop_sign.png", 0.48f)
            handler.postDelayed({
                if (destroyed || ending) return@postDelayed
                startMainRansom()
            }, 650L)
        }, 500L)
    }

    private fun startMainRansom() {
        if (destroyed || ending) return
        showImage("ransom_caught_you.png", 0.88f)
        addEncryptionNotice()
        countdownEndsAt = System.currentTimeMillis() + durationSeconds * 1000L
        updateCountdown()
        scheduleRandomPopup()
        playAudio("R4NS0M.mp3") { finishEncounter() }
    }

    private fun updateCountdown() {
        if (destroyed || ending) return
        val remaining = ((countdownEndsAt - System.currentTimeMillis()).coerceAtLeast(0L) + 999L) / 1000L
        overlay?.findViewWithTag<TextView>("ransom_timer")?.text = "TIME LEFT: $remaining"
        if (remaining <= 0L) finishEncounter()
        else handler.postDelayed({ updateCountdown() }, 250L)
    }

    private fun scheduleRandomPopup() {
        if (destroyed || ending) return
        handler.postDelayed({
            if (destroyed || ending) return@postDelayed
            addRandomPopup()
            scheduleRandomPopup()
        }, Random.nextLong(650L, 1501L))
    }

    private fun addRandomPopup() {
        val root = overlay ?: return
        val names = listOf("popup_1.png", "popup_2.png", "popup_3.png", "popup_4.png", "popup_5.png")
        val image = makeImage(names.random()).apply {
            val width = (resources.displayMetrics.widthPixels * 0.42f).toInt()
            val height = (width * 0.72f).toInt()
            layoutParams = FrameLayout.LayoutParams(width, height)
            x = Random.nextInt(0, (resources.displayMetrics.widthPixels - width).coerceAtLeast(1)).toFloat()
            y = Random.nextInt(80, (resources.displayMetrics.heightPixels - height - 100).coerceAtLeast(81)).toFloat()
        }
        root.addView(image)
        handler.postDelayed({ root.removeView(image) }, 2600L)
    }

    private fun addEncryptionNotice() {
        val root = overlay ?: return
        val image = makeImage("encryption_popup.png")
        val width = (resources.displayMetrics.widthPixels * 0.46f).toInt()
        val height = (width * 0.72f).toInt()
        image.layoutParams = FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.END).apply {
            topMargin = 16
            rightMargin = 10
        }
        root.addView(image)
        val timer = TextView(this).apply {
            tag = "ransom_timer"
            text = "TIME LEFT: $durationSeconds"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setShadowLayer(5f, 1f, 1f, 0xFF000000.toInt())
            setPadding(12, 8, 12, 8)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply { bottomMargin = 22 }
        }
        root.addView(timer)
    }

    private fun showImage(file: String, widthFraction: Float) {
        val root = overlay ?: return
        root.removeAllViews()
        val image = makeImage(file).apply {
            layoutParams = FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * widthFraction).toInt(),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
            adjustViewBounds = true
        }
        root.addView(image)
    }

    private fun makeImage(file: String): ImageView {
        val bitmap = assets.open("images/$file").use { BitmapFactory.decodeStream(it) }
        return ImageView(this).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = file.substringBeforeLast('.').replace('_', ' ')
        }
    }

    private fun playAudio(file: String, onComplete: () -> Unit) {
        releasePlayer()
        try {
            val afd = assets.openFd("audio/$file")
            player = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener {
                    releasePlayer()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    onComplete()
                    true
                }
                prepare()
                start()
            }
        } catch (_: Exception) {
            onComplete()
        }
    }

    private fun finishEncounter() {
        if (destroyed || ending) return
        ending = true
        handler.removeCallbacksAndMessages(null)
        releasePlayer()
        showImage("ransom_caught_you.png", 0.88f)
        playAudio("ransom_TIMES_UP.mp3") {
            if (!destroyed) showImage("success_screen.png", 0.92f)
        }
    }

    private fun releasePlayer() {
        try { player?.stop() } catch (_: Exception) { }
        try { player?.release() } catch (_: Exception) { }
        player = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "RANSOM encounter", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        destroyed = true
        handler.removeCallbacksAndMessages(null)
        releasePlayer()
        overlay?.let { view ->
            try { windowManager.removeView(view) } catch (_: Exception) { }
        }
        overlay = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
