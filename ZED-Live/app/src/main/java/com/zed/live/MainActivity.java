package com.zed.live;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.Collections;

public class MainActivity extends Activity {
    private static final int CAPTURE_REQUEST = 731;
    private TextView status;
    private TextView address;
    private Button startButton;
    private Button stopButton;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(0);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 48, 28, 28);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.rgb(10, 13, 20));

        TextView title = new TextView(this);
        title.setText("ZED LIVE");
        title.setTextColor(Color.rgb(0, 230, 180));
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 20, 0, 36);
        root.addView(title);

        status = new TextView(this);
        status.setText("READY — اضغط بدء البث واسمح بمشاركة الشاشة");
        status.setTextColor(Color.WHITE);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 12, 0, 24);
        root.addView(status);

        address = new TextView(this);
        address.setText("سيظهر رابط المشاهدة هنا بعد بدء البث");
        address.setTextColor(Color.rgb(0, 230, 180));
        address.setTextSize(15);
        address.setGravity(Gravity.CENTER);
        address.setPadding(0, 8, 0, 28);
        root.addView(address);

        startButton = new Button(this);
        startButton.setText("START LIVE");
        root.addView(startButton, new LinearLayout.LayoutParams(-1, -2));
        stopButton = new Button(this);
        stopButton.setText("STOP LIVE");
        root.addView(stopButton, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText("البث الحالي يعمل على نفس شبكة Wi‑Fi. رابط المشاهدة العام عبر الإنترنت يحتاج إلى خادم وسيط آمن.");
        note.setTextColor(Color.LTGRAY);
        note.setTextSize(12);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, 28, 0, 0);
        root.addView(note);
        setContentView(root);

        startButton.setOnClickListener(v -> {
            MediaProjectionManager manager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            startActivityForResult(manager.createScreenCaptureIntent(), CAPTURE_REQUEST);
        });
        stopButton.setOnClickListener(v -> {
            stopService(new Intent(this, ScreenStreamService.class));
            status.setText("STOPPED");
            address.setText("البث متوقف");
        });
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CAPTURE_REQUEST && resultCode == RESULT_OK && data != null) {
            Intent service = new Intent(this, ScreenStreamService.class);
            service.putExtra("resultCode", resultCode);
            service.putExtra("data", data);
            startForegroundService(service);
            String ip = localIp();
            status.setText("LIVE — الشاشة قيد البث");
            address.setText(ip == null ? "تعذر تحديد عنوان الشبكة" : "http://" + ip + ":8080");
        } else {
            status.setText("لم يتم منح إذن مشاركة الشاشة");
        }
    }

    private String localIp() {
        try {
            for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (java.net.InetAddress addr : Collections.list(network.getInetAddresses())) {
                    if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) return addr.getHostAddress();
                }
            }
        } catch (Exception ignored) {}
        return null;
    }
}
