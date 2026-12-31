# ZED Live

Android screen-to-browser live stream prototype.

## Build
The GitHub Actions workflow **Build ZED Live APK** builds a debug APK automatically.

## Use
1. Install the APK on the Android phone.
2. Open ZED Live and tap **START LIVE**.
3. Approve Android's screen-capture permission.
4. Open the displayed `http://PHONE_IP:8080` address in a browser on the same Wi-Fi network.
5. Tap **STOP LIVE** to end capture.

## Important network limitation
This first build serves the stream on the phone's local network. It does not yet provide a public internet relay or remote-access URL. GitHub Pages cannot receive a live video stream; remote viewing requires a separately deployed relay/tunnel service. Android will always ask for screen-capture permission when a new capture session starts.
