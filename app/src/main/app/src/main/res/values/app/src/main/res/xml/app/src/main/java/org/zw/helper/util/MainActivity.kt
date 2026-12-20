package org.zw.helper.util

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout

class MainActivity : Activity() {
    private val REQ = 100
    private lateinit var mpm: MediaProjectionManager

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        mpm = getSystemService(MediaProjectionManager::class.java)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(Button(this).apply {
            text = "1. Enable helper"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "2. Start"
            setOnClickListener { startActivityForResult(mpm.createScreenCaptureIntent(), REQ) }
        })
        root.addView(Button(this).apply {
            text = "3. Stop"
            setOnClickListener {
                stopService(Intent(this, ScreenCaptureService::class.java))
            }
        })
        setContentView(root)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == REQ && res == RESULT_OK && data != null) {
            startForegroundService(Intent(this, ScreenCaptureService::class.java).apply {
                putExtra("resultCode", res)
                putExtra("data", data)
            })
        }
    }
}
