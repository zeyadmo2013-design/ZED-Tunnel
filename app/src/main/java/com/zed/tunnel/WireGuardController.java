package com.zed.tunnel;

import android.content.Context;
import com.wireguard.android.backend.GoBackend;
import com.wireguard.android.backend.Tunnel;
import com.wireguard.config.Config;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class WireGuardController {
    public interface Callback { void onComplete(boolean success, String message); }
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static GoBackend backend;
    private static final Tunnel TUNNEL = new Tunnel() {
        @Override public String getName() { return "ZED-Tunnel"; }
        @Override public void onStateChange(State newState) { }
    };
    private WireGuardController() { }
    public static void connect(Context context, String rawConfig, Callback callback) {
        EXECUTOR.execute(() -> {
            try {
                Config config = Config.parse(new ByteArrayInputStream(rawConfig.getBytes(StandardCharsets.UTF_8)));
                if (config.getPeers().isEmpty()) { callback.onComplete(false, "ملف WireGuard لا يحتوي على Peer."); return; }
                if (backend == null) backend = new GoBackend(context.getApplicationContext());
                Tunnel.State state = backend.setState(TUNNEL, Tunnel.State.UP, config);
                callback.onComplete(state == Tunnel.State.UP, state == Tunnel.State.UP ? "تم إنشاء نفق WireGuard." : "تعذر تشغيل نفق WireGuard.");
            } catch (Exception e) {
                String message = e.getMessage();
                callback.onComplete(false, message == null ? e.getClass().getSimpleName() : message);
            }
        });
    }
    public static void disconnect(Callback callback) {
        EXECUTOR.execute(() -> {
            try {
                if (backend == null) { callback.onComplete(true, "لا يوجد اتصال نشط."); return; }
                backend.setState(TUNNEL, Tunnel.State.DOWN, null);
                callback.onComplete(true, "تم فصل اتصال WireGuard.");
            } catch (Exception e) {
                String message = e.getMessage();
                callback.onComplete(false, message == null ? e.getClass().getSimpleName() : message);
            }
        });
    }
}
