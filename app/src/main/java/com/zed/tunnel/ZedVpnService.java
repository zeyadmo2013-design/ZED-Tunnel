package com.zed.tunnel;

import android.net.VpnService;
import android.content.Intent;

/**
 * VPN service declaration only. A protocol engine must establish the TUN interface
 * and route packets before this service can provide a working tunnel.
 */
public class ZedVpnService extends VpnService {
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        stopSelf(startId);
        return START_NOT_STICKY;
    }
}
