package com.zed.live
import java.net.Inet4Address
import java.net.NetworkInterface
object LanAddress {
    fun get(): String {
        try {
            val all = NetworkInterface.getNetworkInterfaces()
            while (all.hasMoreElements()) {
                val net = all.nextElement()
                if (!net.isUp || net.isLoopback) continue
                val addresses = net.inetAddresses
                while (addresses.hasMoreElements()) {
                    val a = addresses.nextElement()
                    if (!a.isLoopbackAddress && a is Inet4Address) return a.hostAddress ?: "PHONE-IP"
                }
            }
        } catch (_: Exception) {}
        return "PHONE-IP"
    }
}
