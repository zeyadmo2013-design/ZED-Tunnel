package com.zed.tunnel;

import java.util.Locale;

public final class ConfigDetector {
    private ConfigDetector() {}

    public static ConfigInfo detect(String raw, String sourceName) {
        String s = raw == null ? "" : raw.trim();
        String lower = s.toLowerCase(Locale.ROOT);
        String file = sourceName == null ? "" : sourceName.toLowerCase(Locale.ROOT);

        if (file.endsWith(".hat") || lower.startsWith("hat:")) {
            return new ConfigInfo("HA Tunnel / Hamo ملف .hat", "محرك خاص بالتطبيق الأصلي",
                "ملف HAT غالبًا مشفر أو ذو تنسيق خاص. لا يوجد فك تشفير أو تشغيل متوافق مدمج هنا.");
        }
        if (lower.contains("<openvpn") || lower.contains("client") &&
            (lower.contains("remote ") || lower.contains("dev tun")) || file.endsWith(".ovpn")) {
            return new ConfigInfo("OpenVPN", "OpenVPN 3", "تم التعرف على صيغة OpenVPN. يلزم دمج محرك OpenVPN 3 قبل الاتصال.");
        }
        if (lower.contains("[interface]") && lower.contains("[peer]")) {
            return new ConfigInfo("WireGuard", "WireGuard Tunnel", "تم التعرف على صيغة WireGuard. يلزم دمج مكتبة النفق وإدخال إذن VPN.");
        }
        if (s.startsWith("vmess://") || s.startsWith("vless://") ||
            s.startsWith("trojan://") || s.startsWith("ss://") ||
            s.startsWith("hysteria://") || s.startsWith("hysteria2://")) {
            String proto = s.substring(0, s.indexOf("://")).toUpperCase(Locale.ROOT);
            return new ConfigInfo(proto, "محرك V2Ray/Xray أو المحرك المطابق",
                "تم التعرف على رابط " + proto + ". يلزم دمج المحرك المطابق قبل الاتصال.");
        }
        if (s.startsWith("ssh://") || lower.contains("ssh_host") || lower.contains("ssh host")) {
            return new ConfigInfo("SSH", "SSH Tunnel", "تم التعرف على إعداد SSH مبدئيًا؛ يلزم تحديد نوع النفق وخيارات النقل.");
        }
        if (lower.contains("server=") && (lower.contains("password=") || lower.contains("port="))) {
            return new ConfigInfo("إعداد نصي / قد يكون Hamo", "غير محدد", "تم استيراد نص إعدادات، لكن لا يمكن تأكيد توافقه دون معرفة مخطط الملف.");
        }
        return new ConfigInfo("صيغة غير معروفة", "غير محدد", "تم استيراد الملف كنص، لكن لم يتم التعرف على بروتوكول مدعوم.");
    }
}
