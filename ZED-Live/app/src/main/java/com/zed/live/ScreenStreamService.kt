package com.zed.live

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import fi.iki.elonen.NanoHTTPD
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicReference

class ScreenStreamService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var server: StreamServer? = null
    private val latest = AtomicReference<ByteArray?>(null)
    private val channelId = "zed_live_stream"

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notification = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            .setContentTitle("ZED Live").setContentText("بث الشاشة يعمل على الشبكة المحلية")
            .setSmallIcon(android.R.drawable.presence_video_online).setOngoing(true).build()
        else Notification.Builder(this).setContentTitle("ZED Live")
            .setContentText("بث الشاشة يعمل على الشبكة المحلية").setSmallIcon(android.R.drawable.presence_video_online).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(7, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) else startForeground(7, notification)

        @Suppress("DEPRECATION")
        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra("data", Intent::class.java) else intent?.getParcelableExtra<Intent>("data")
        if (data == null) { stopSelf(); return START_NOT_STICKY }
        val code = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val p = manager.getMediaProjection(code, data) ?: run { stopSelf(); return START_NOT_STICKY }
        projection = p
        p.registerCallback(object : MediaProjection.Callback() { override fun onStop() { stopSelf() } }, Handler(mainLooper))

        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.coerceAtMost(1280)
        val height = (metrics.heightPixels * width / metrics.widthPixels).coerceAtMost(720)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane = image.planes[0]; val buffer = plane.buffer
                val pixelStride = plane.pixelStride; val rowPadding = plane.rowStride - pixelStride * width
                val padded = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888)
                padded.copyPixelsFromBuffer(buffer)
                val bitmap = Bitmap.createBitmap(padded, 0, 0, width, height)
                val out = ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.JPEG, 65, out)
                latest.set(out.toByteArray()); padded.recycle(); bitmap.recycle()
            } catch (_: Exception) {
            } finally { image.close() }
        }, Handler(mainLooper))
        display = p.createVirtualDisplay("ZEDLive", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null)
        server = StreamServer(latest).apply { start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
        return START_NOT_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "ZED Live", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    override fun onDestroy() { server?.stop(); display?.release(); reader?.close(); projection?.stop(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    private class StreamServer(private val frame: AtomicReference<ByteArray?>) : NanoHTTPD(8080) {
        override fun serve(session: IHTTPSession): Response {
            if (session.uri == "/stream") {
                val boundary = "zedframe"
                val stream = object : java.io.InputStream() {
                    private var bytes = ByteArray(0); private var pos = 0
                    override fun read(): Int {
                        while (pos >= bytes.size) {
                            var jpeg = frame.get()
                            while (jpeg == null) { Thread.sleep(100); jpeg = frame.get() }
                            bytes = ("--$boundary\\r\\nContent-Type: image/jpeg\\r\\nContent-Length: ${jpeg.size}\\r\\n\\r\\n").toByteArray() + jpeg + "\\r\\n".toByteArray()
                            pos = 0
                        }
                        return bytes[pos++].toInt() and 255
                    }
                }
                return newChunkedResponse(Response.Status.OK, "multipart/x-mixed-replace; boundary=$boundary", stream)
            }
            val html = """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>ZED Live</title><style>body{margin:0;background:#090e18;color:#00ddb5;font:16px Arial;text-align:center}h2{padding:12px}img{width:100%;height:auto;max-height:88vh;object-fit:contain}</style></head><body><h2>ZED LIVE</h2><img src="/stream"></body></html>"""
            return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        }
    }
}
