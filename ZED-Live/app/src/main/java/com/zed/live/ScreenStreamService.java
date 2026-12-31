package com.zed.live;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;

import java.io.ByteArrayOutputStream;
import java.io.BufferedOutputStream;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

public class ScreenStreamService extends Service {
    private static final String CHANNEL = "zed_live_stream";
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile byte[] latestFrame;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private ServerSocket server;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        createNotificationChannel();
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setContentTitle("ZED Live")
                .setContentText("Screen streaming is active")
                .setSmallIcon(android.R.drawable.presence_video_online)
                .setOngoing(true).build();
        startForeground(41, notification);
        if (intent == null || running.get()) return START_NOT_STICKY;

        int resultCode = intent.getIntExtra("resultCode", 0);
        Intent data;
        if (Build.VERSION.SDK_INT >= 33) data = intent.getParcelableExtra("data", Intent.class);
        else data = intent.getParcelableExtra("data");
        if (data == null) { stopSelf(); return START_NOT_STICKY; }

        try {
            MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            projection = manager.getMediaProjection(resultCode, data);
            int width = getResources().getDisplayMetrics().widthPixels;
            int height = getResources().getDisplayMetrics().heightPixels;
            int density = getResources().getDisplayMetrics().densityDpi;
            reader = ImageReader.newInstance(width, height, ImageFormat.YUV_420_888, 2);
            reader.setOnImageAvailableListener(r -> encodeLatest(r), null);
            display = projection.createVirtualDisplay("ZEDLive", width, height, density,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, null);
            running.set(true);
            new Thread(this::serve, "ZEDLive-HTTP").start();
        } catch (Exception e) {
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void encodeLatest(ImageReader source) {
        Image image = null;
        try {
            image = source.acquireLatestImage();
            if (image == null) return;
            Image.Plane[] planes = image.getPlanes();
            int width = image.getWidth(), height = image.getHeight();
            byte[] nv21 = yuv420ToNv21(planes, width, height);
            YuvImage yuv = new YuvImage(nv21, ImageFormat.NV21, width, height, null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            yuv.compressToJpeg(new Rect(0, 0, width, height), 65, out);
            latestFrame = out.toByteArray();
        } catch (Exception ignored) {
        } finally {
            if (image != null) image.close();
        }
    }

    private byte[] yuv420ToNv21(Image.Plane[] planes, int width, int height) {
        byte[] out = new byte[width * height * 3 / 2];
        int offset = 0;
        ByteBuffer y = planes[0].getBuffer();
        int yRow = planes[0].getRowStride(), yPixel = planes[0].getPixelStride();
        for (int row = 0; row < height; row++) for (int col = 0; col < width; col++)
            out[offset++] = y.get(row * yRow + col * yPixel);
        ByteBuffer u = planes[1].getBuffer(), v = planes[2].getBuffer();
        int uvRow = planes[1].getRowStride(), uvPixel = planes[1].getPixelStride();
        for (int row = 0; row < height / 2; row++) for (int col = 0; col < width / 2; col++) {
            int p = row * uvRow + col * uvPixel;
            out[offset++] = v.get(p);
            out[offset++] = u.get(p);
        }
        return out;
    }

    private void serve() {
        try {
            server = new ServerSocket(8080);
            while (running.get()) {
                Socket client = server.accept();
                new Thread(() -> handle(client), "ZEDLive-Client").start();
            }
        } catch (Exception ignored) { }
    }

    private void handle(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(5000);
            InputStream in = s.getInputStream();
            byte[] request = new byte[2048];
            int n = in.read(request);
            String line = n > 0 ? new String(request, 0, n, java.nio.charset.StandardCharsets.UTF_8) : "";
            BufferedOutputStream out = new BufferedOutputStream(s.getOutputStream());
            if (line.startsWith("GET /stream ")) {
                out.write(("HTTP/1.1 200 OK\r\nContent-Type: multipart/x-mixed-replace; boundary=zedframe\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").getBytes());
                out.flush();
                while (running.get() && !s.isClosed()) {
                    byte[] frame = latestFrame;
                    if (frame != null) {
                        out.write(("--zedframe\r\nContent-Type: image/jpeg\r\nContent-Length: " + frame.length + "\r\n\r\n").getBytes());
                        out.write(frame);
                        out.write("\r\n".getBytes());
                        out.flush();
                    }
                    Thread.sleep(120);
                }
            } else {
                String html = "<!doctype html><html><meta name='viewport' content='width=device-width,initial-scale=1'><title>ZED Live</title><body style='margin:0;background:#080d14;color:#00e6b4;font:16px Arial;text-align:center'><h2>ZED LIVE</h2><img src='/stream' style='width:100%;height:auto;max-height:90vh;object-fit:contain'></body></html>";
                byte[] body = html.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes());
                out.write(body); out.flush();
            }
        } catch (Exception ignored) { }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "ZED Live", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    @Override public void onDestroy() {
        running.set(false);
        try { if (server != null) server.close(); } catch (Exception ignored) {}
        if (display != null) display.release();
        if (reader != null) reader.close();
        if (projection != null) projection.stop();
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
