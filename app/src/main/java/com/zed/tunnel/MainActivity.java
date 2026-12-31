package com.zed.tunnel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int PICK_CONFIG = 1001;
    private static final int VPN_PERMISSION = 1002;
    private TextView status, details;
    private String selectedText = "";
    private ConfigInfo selectedConfig;

    private int green = Color.rgb(57, 255, 126);
    private int bg = Color.rgb(10, 13, 12);
    private int panel = Color.rgb(22, 29, 25);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        LinearLayout page = new LinearLayout(this);
        page.setPadding(24, 36, 24, 28);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);

        TextView logo = new TextView(this);
        logo.setText("ZED TUNNEL");
        logo.setTextColor(green);
        logo.setTextSize(30);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        logo.setGravity(Gravity.CENTER);
        page.addView(logo, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("استورد إعداداتك وأدر ملفات الاتصال");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 26);
        page.addView(subtitle, matchWrap());

        status = new TextView(this);
        status.setText("الحالة: غير متصل");
        status.setTextColor(Color.WHITE);
        status.setTextSize(17);
        status.setPadding(16, 18, 16, 18);
        status.setBackgroundColor(panel);
        page.addView(status, matchWrap());

        Button importButton = makeButton("＋  استيراد Config من الجهاز");
        importButton.setOnClickListener(v -> chooseFile());
        page.addView(importButton, buttonParams());

        Button pasteButton = makeButton("لصق Config من الحافظة");
        pasteButton.setOnClickListener(v -> {
            android.content.ClipboardManager cm =
                (android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence value = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (value != null) inspectConfig(value.toString(), "نص من الحافظة");
            } else showMessage("الحافظة فارغة.");
        });
        page.addView(pasteButton, buttonParams());

        details = new TextView(this);
        details.setText("لم يتم اختيار أي ملف بعد.\n\nالصيغ التي يتعرف عليها الإصدار الأول:\n• OpenVPN (.ovpn)\n• WireGuard (.conf)\n• V2Ray / Xray (vmess://, vless://, trojan://)\n• Shadowsocks (ss://)\n• Hysteria (hysteria://, hysteria2://)\n• SSH URI وبعض ملفات النصوص\n\nملفات .hat المشفرة لا يمكن فكها تلقائيًا حاليًا.");
        details.setTextColor(Color.rgb(220, 230, 224));
        details.setTextSize(14);
        details.setPadding(16, 18, 16, 18);
        details.setBackgroundColor(panel);
        page.addView(details, matchWrap());

        Button engineButton = makeButton("فحص توافق الكونفيج");
        engineButton.setOnClickListener(v -> checkEngine());
        page.addView(engineButton, buttonParams());

        TextView about = new TextView(this);
        about.setText("حول التطبيق\nZED Tunnel 0.1.0\nالمطور: زياد محمد صبحي\n\nتنبيه: الاستيراد والتعرّف على الصيغ يعملان في هذا الإصدار. تشغيل النفق الفعلي يحتاج محرك البروتوكول المناسب وبيانات خادم صالحة.");
        about.setTextColor(Color.LTGRAY);
        about.setTextSize(13);
        about.setPadding(4, 26, 4, 10);
        page.addView(about, matchWrap());

        setContentView(scroll);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }
    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = 12; p.bottomMargin = 4;
        return p;
    }
    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.BLACK);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green));
        return b;
    }

    private void chooseFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, PICK_CONFIG);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_CONFIG && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try (InputStream in = getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder out = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    out.append(line).append('\n');
                    if (out.length() > 1_000_000) throw new IllegalArgumentException("حجم الملف أكبر من 1MB.");
                }
                inspectConfig(out.toString(), uri.getLastPathSegment());
            } catch (Exception e) {
                showMessage("تعذر قراءة الملف: " + e.getMessage());
            }
        }
    }

    private void inspectConfig(String text, String source) {
        selectedText = text == null ? "" : text.trim();
        selectedConfig = ConfigDetector.detect(selectedText, source);
        if (selectedText.isEmpty()) {
            details.setText("الملف فارغ.");
            return;
        }
        details.setText("تم استيراد: " + source + "\n\nالنوع المكتشف: " + selectedConfig.label
            + "\nالمحرك المطلوب: " + selectedConfig.engine
            + "\nحالة الدعم: " + selectedConfig.note
            + "\n\nتم الاحتفاظ بالنص في الذاكرة لهذه الجلسة فقط. لا تشارك ملفاتك التي تحتوي على كلمات مرور أو مفاتيح خاصة.");
        status.setText("الحالة: تم تحميل إعداد — " + selectedConfig.label);
    }

    private void checkEngine() {
        if (selectedConfig == null) {
            showMessage("استورد ملف Config أولًا.");
            return;
        }
        showMessage("تم التعرف على " + selectedConfig.label + ".\n"
            + selectedConfig.note + "\n\nهذا الإصدار لا يبدأ اتصال VPN فعليًا بعد.");
    }

    private void showMessage(String msg) {
        new AlertDialog.Builder(this).setTitle("ZED Tunnel").setMessage(msg)
            .setPositiveButton("حسنًا", null).show();
    }
}
