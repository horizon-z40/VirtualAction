package com.virtualaction

import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkUtils {
    fun localIpv4Addresses(): List<String> {
        return try {
            NetworkInterface.getNetworkInterfaces()
                .asSequence()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { networkInterface ->
                    networkInterface.inetAddresses.asSequence()
                        .filterIsInstance<Inet4Address>()
                        .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
                        .map { it.hostAddress ?: "" }
                }
                .filter { it.isNotBlank() }
                .distinct()
                .toList()
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
