package com.zed.live

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.graphics.Color
import android.view.Gravity
import android.os.Build

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val captureRequest = 4102
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28); setBackgroundColor(Color.rgb(10, 14, 22))
        }
        val title = TextView(this).apply { text = "ZED LIVE"; textSize = 30f; setTextColor(Color.rgb(0, 220, 180)); gravity = Gravity.CENTER }
        status = TextView(this).apply { text = "جاهز للبث داخل شبكة Wi-Fi المحلية"; textSize = 16f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, 28, 0, 28) }
        val start = Button(this).apply {
            text = "ابدأ بث الشاشة"
            setOnClickListener { val m = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager; startActivityForResult(m.createScreenCaptureIntent(), captureRequest) }
        }
        val stop = Button(this).apply {
            text = "إيقاف البث"
            setOnClickListener { stopService(Intent(this@MainActivity, ScreenStreamService::class.java)); status.text = "تم إيقاف البث" }
        }
        root.addView(title); root.addView(status); root.addView(start); root.addView(stop); setContentView(root)
    }
    @Deprecated("Legacy result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, ScreenStreamService::class.java).apply { putExtra("resultCode", resultCode); putExtra("data", data) }
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
            val ip = LanAddress.get()
            status.text = "البث يعمل\\nافتح من جهاز على نفس Wi-Fi:\\nhttp://$ip:8080"
            Toast.makeText(this, "وافق على مشاركة الشاشة للبدء", Toast.LENGTH_LONG).show()
        }
    }
}
