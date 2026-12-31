package com.zed.tunnel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.VpnService;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int PICK_CONFIG = 1001, VPN_PERMISSION = 1002;
    private TextView status, details;
    private String selectedText = "";
    private ConfigInfo selectedConfig;
    private final int green = Color.rgb(57, 255, 126), bg = Color.rgb(10, 13, 12), panel = Color.rgb(22, 29, 25);

    @Override public void onCreate(Bundle state) { super.onCreate(state); buildUi(); }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(bg);
        LinearLayout page = new LinearLayout(this); page.setPadding(24, 36, 24, 28); page.setOrientation(LinearLayout.VERTICAL); scroll.addView(page);
        TextView logo = new TextView(this); logo.setText("ZED TUNNEL"); logo.setTextColor(green); logo.setTextSize(30); logo.setTypeface(Typeface.DEFAULT_BOLD); logo.setGravity(Gravity.CENTER); page.addView(logo, matchWrap());
        TextView subtitle = new TextView(this); subtitle.setText("عميل VPN — الإصدار 1.0.0"); subtitle.setTextColor(Color.LTGRAY); subtitle.setTextSize(14); subtitle.setGravity(Gravity.CENTER); subtitle.setPadding(0, 8, 0, 26); page.addView(subtitle, matchWrap());
        status = new TextView(this); status.setText("الحالة: غير متصل"); status.setTextColor(Color.WHITE); status.setTextSize(17); status.setPadding(16, 18, 16, 18); status.setBackgroundColor(panel); page.addView(status, matchWrap());
        Button importButton = makeButton("＋  استيراد ملف إعدادات"); importButton.setOnClickListener(v -> chooseFile()); page.addView(importButton, buttonParams());
        Button pasteButton = makeButton("لصق إعدادات من الحافظة"); pasteButton.setOnClickListener(v -> pasteConfig()); page.addView(pasteButton, buttonParams());
        details = new TextView(this); details.setText("لم يتم اختيار إعداد بعد.\n\nالمحرك الفعلي المدمج حاليًا: WireGuard.\nالصيغ الأخرى يمكن التعرف عليها، لكن لا يتم تشغيلها حتى دمج محركاتها الخاصة.\n\nلا يمكن فك ملفات .hat المشفرة أو الخاصة بتطبيق آخر تلقائيًا."); details.setTextColor(Color.rgb(220, 230, 224)); details.setTextSize(14); details.setPadding(16, 18, 16, 18); details.setBackgroundColor(panel); page.addView(details, matchWrap());
        Button connectButton = makeButton("اتصال"); connectButton.setOnClickListener(v -> requestConnect()); page.addView(connectButton, buttonParams());
        Button disconnectButton = makeButton("قطع الاتصال"); disconnectButton.setOnClickListener(v -> disconnect()); page.addView(disconnectButton, buttonParams());
        Button checkButton = makeButton("فحص الإعداد"); checkButton.setOnClickListener(v -> checkConfig()); page.addView(checkButton, buttonParams());
        TextView about = new TextView(this); about.setText("ZED Tunnel 1.0.0\nالمطور: زياد محمد صبحي\n\nيدعم الاتصال الفعلي بملفات WireGuard القياسية (.conf) باستخدام مكتبة WireGuard الرسمية. ملفات OpenVPN وV2Ray/Xray وShadowsocks وHysteria وSSH وHAT ليست محركات اتصال مفعّلة في هذا الإصدار.\n\nيلزم ملف إعداد صالح وخادم تملك حق استخدامه واتصال إنترنت من مزود الخدمة. لا يوفر التطبيق إنترنت مجانيًا ولا يتجاوز اشتراك مزود الخدمة."); about.setTextColor(Color.LTGRAY); about.setTextSize(13); about.setPadding(4, 26, 4, 10); page.addView(about, matchWrap());
        setContentView(scroll);
    }
    private LinearLayout.LayoutParams matchWrap() { return new LinearLayout.LayoutParams(-1, -2); }
    private LinearLayout.LayoutParams buttonParams() { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = 12; p.bottomMargin = 4; return p; }
    private Button makeButton(String text) { Button b = new Button(this); b.setText(text); b.setTextColor(Color.BLACK); b.setAllCaps(false); b.setTextSize(15); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green)); return b; }
    private void chooseFile() { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*"); startActivityForResult(i, PICK_CONFIG); }
    private void pasteConfig() {
        ClipboardManager cm = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence value = cm.getPrimaryClip().getItemAt(0).coerceToText(this); if (value != null) inspectConfig(value.toString(), "نص من الحافظة");
        } else showMessage("الحافظة فارغة.");
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_PERMISSION) { if (resultCode == RESULT_OK) startWireGuard(); else showMessage("يجب السماح بإذن VPN من أندرويد للاتصال."); return; }
        if (requestCode == PICK_CONFIG && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData(); if (uri == null) return;
            try (InputStream in = getContentResolver().openInputStream(uri); BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder out = new StringBuilder(); String line;
                while ((line = reader.readLine()) != null) { out.append(line).append('\n'); if (out.length() > 1000000) throw new IllegalArgumentException("حجم الملف أكبر من 1MB."); }
                inspectConfig(out.toString(), uri.getLastPathSegment());
            } catch (Exception e) { showMessage("تعذر قراءة الملف: " + e.getMessage()); }
        }
    }
    private void inspectConfig(String text, String source) {
        selectedText = text == null ? "" : text.trim(); selectedConfig = ConfigDetector.detect(selectedText, source);
        if (selectedText.isEmpty()) { details.setText("الملف فارغ."); return; }
        details.setText("الملف: " + source + "\n\nالنوع: " + selectedConfig.label + "\nالمحرك: " + selectedConfig.engine + "\nالحالة: " + selectedConfig.note + "\n\nلا يتم رفع إعداداتك إلى أي خادم بواسطة التطبيق.");
        status.setText("تم تحميل إعداد: " + selectedConfig.label);
    }
    private void checkConfig() {
        if (selectedText.isEmpty()) { showMessage("استورد ملف إعدادات أولًا."); return; }
        if (selectedConfig != null && "WireGuard".equals(selectedConfig.label)) {
            try { com.wireguard.config.Config.parse(new java.io.ByteArrayInputStream(selectedText.getBytes(StandardCharsets.UTF_8))); showMessage("ملف WireGuard سليم من ناحية البنية وجاهز لمحاولة الاتصال."); }
            catch (Exception e) { showMessage("ملف WireGuard غير صالح: " + e.getMessage()); }
        } else if (selectedConfig != null) showMessage(selectedConfig.note + "\n\nهذا البروتوكول غير مفعّل كمحرك اتصال في النسخة الحالية.");
    }
    private void requestConnect() {
        if (selectedText.isEmpty()) { showMessage("استورد ملف WireGuard بصيغة .conf أولًا."); return; }
        selectedConfig = ConfigDetector.detect(selectedText, "");
        if (!"WireGuard".equals(selectedConfig.label)) { showMessage("الاتصال الفعلي متاح حاليًا لملفات WireGuard القياسية فقط."); return; }
        Intent permission = VpnService.prepare(this); if (permission != null) startActivityForResult(permission, VPN_PERMISSION); else startWireGuard();
    }
    private void startWireGuard() {
        status.setText("الحالة: جارٍ الاتصال بـ WireGuard...");
        WireGuardController.connect(this, selectedText, (ok, message) -> runOnUiThread(() -> { status.setText(ok ? "الحالة: متصل عبر WireGuard" : "الحالة: فشل الاتصال"); showMessage(message); }));
    }
    private void disconnect() {
        status.setText("الحالة: جارٍ قطع الاتصال...");
        WireGuardController.disconnect((ok, message) -> runOnUiThread(() -> { status.setText(ok ? "الحالة: غير متصل" : "الحالة: تعذر قطع الاتصال"); showMessage(message); }));
    }
    private void showMessage(String msg) { new AlertDialog.Builder(this).setTitle("ZED Tunnel").setMessage(msg).setPositiveButton("حسنًا", null).show(); }
}
