package com.crystalplayz.ransom

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var durationInput: EditText
    private lateinit var startButton: Button
    private var pendingDuration = 90

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF080B12.toInt()
        window.navigationBarColor = 0xFF080B12.toInt()

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(0xFF080B12.toInt())
        }
        val title = TextView(this).apply {
            text = "RANSOM.exe"
            textSize = 30f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "A user-started Ransom encounter simulation"
            textSize = 14f
            setTextColor(0xFFB8C2D1.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }
        val label = TextView(this).apply {
            text = "Countdown duration (seconds)"
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
        }
        durationInput = EditText(this).apply {
            setText("90")
            textSize = 20f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF9AA6B2.toInt())
            hint = "e.g. 90"
            setPadding(16, 12, 16, 12)
            setBackgroundColor(0xFF202938.toInt())
        }
        startButton = Button(this).apply {
            text = "START RANSOM"
            textSize = 16f
            setOnClickListener { beginEncounter() }
        }
        val note = TextView(this).apply {
            text = "The overlay starts only when you press START. Close this app from Recents to stop it."
            textSize = 12f
            setTextColor(0xFF9AA6B2.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 22, 0, 0)
        }
        page.addView(title, matchWrap())
        page.addView(subtitle, matchWrap())
        page.addView(label, matchWrap())
        page.addView(durationInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 8 })
        page.addView(startButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 20 })
        page.addView(note, matchWrap())
        setContentView(page)

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 20)
        }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun beginEncounter() {
        val seconds = durationInput.text.toString().toIntOrNull()
        if (seconds == null || seconds !in 1..3600) {
            Toast.makeText(this, "Enter a duration from 1 to 3600 seconds.", Toast.LENGTH_LONG).show()
            return
        }
        pendingDuration = seconds
        if (!Settings.canDrawOverlays(this)) {
            val permissionIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            @Suppress("DEPRECATION")
            startActivityForResult(permissionIntent, 10)
            return
        }
        launchEncounter()
    }

    @Deprecated("Deprecated by Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 10 && Settings.canDrawOverlays(this)) launchEncounter()
        else if (requestCode == 10) Toast.makeText(this, "Overlay permission was not granted.", Toast.LENGTH_SHORT).show()
    }

    private fun launchEncounter() {
        val serviceIntent = Intent(this, RansomOverlayService::class.java)
            .putExtra(RansomOverlayService.EXTRA_DURATION, pendingDuration)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)
        startButton.isEnabled = false
        startButton.text = "RANSOM RUNNING"
        durationInput.isEnabled = false
        Toast.makeText(this, "RANSOM encounter started. Close this app from Recents to stop it.", Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        if (isFinishing) stopService(Intent(this, RansomOverlayService::class.java))
        super.onDestroy()
    }
}
