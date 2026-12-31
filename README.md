# ZED Tunnel 1.0.0

عميل Android باسم ZED Tunnel بواجهة عربية داكنة.

## الاتصال الفعلي في هذا الإصدار
- WireGuard القياسي عبر مكتبة WireGuard Tunnel الرسمية (wireguard-go userspace backend)، دون الحاجة إلى root.
- استيراد ملف WireGuard بصيغة .conf أو لصق محتواه.
- فحص بنية الملف قبل محاولة الاتصال.
- طلب إذن VPN من Android والاتصال/قطع الاتصال من داخل التطبيق.

## صيغ يتم التعرف عليها فقط وليست محركات اتصال مفعلة
OpenVPN وVMess وVLESS وTrojan وShadowsocks وHysteria وSSH. التعرف على الصيغة لا يعني إمكانية تشغيلها؛ يلزم دمج واختبار المحرك المستقل لكل بروتوكول.

ملفات Hamo Tunnel Plus / HA Tunnel Plus بصيغة .hat قد تكون مشفرة أو خاصة بالتطبيق الأصلي؛ لا يوجد فك تشفير أو توافق مضمون معها.

## البناء
يتم البناء تلقائيًا عبر GitHub Actions عند كل push إلى main. نزّل APK من Actions ثم آخر تشغيل ناجح ثم Artifacts.

## الخصوصية والأمان
- لا يرفع التطبيق ملفات الإعداد إلى خادم.
- ملفات WireGuard تحتوي على مفاتيح خاصة؛ لا تشاركها ولا ترفعها إلى المستودع.
- استخدم إعدادات وخوادم تملك حق استخدامها.
- التطبيق لا يوفر إنترنت مجانيًا ولا يتجاوز باقات مزود الخدمة.

## المصدر والترخيص
يعتمد محرك WireGuard على مكتبة WireGuard Tunnel الرسمية المرخصة Apache-2.0. راجع https://www.wireguard.com/ وhttps://github.com/WireGuard/wireguard-android.
