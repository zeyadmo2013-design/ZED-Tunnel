# ZED Live

Android screen-to-browser live stream over the same local Wi-Fi network.

## Build
The GitHub Actions workflow **Build ZED Live APK** builds a debug APK.
After a successful run, download the `ZED-Live-debug-apk` artifact.

## Use
1. Install the APK on the Android phone.
2. Connect the phone and viewer device to the same Wi-Fi network.
3. Open ZED Live and tap **ابدأ بث الشاشة**.
4. Approve Android's screen-sharing prompt.
5. Open the displayed `http://PHONE_IP:8080` address in a browser on the other device.
6. Tap **إيقاف البث** in the app to stop.

## Important
- This version is local-network only. No public internet relay is included.
- There is no viewer password. Anyone on the same Wi-Fi network who knows the address can view the screen while streaming.
- Android will show its own screen-capture consent prompt for every new session.
- Protected apps/content may appear black. Keep the app open while streaming.
