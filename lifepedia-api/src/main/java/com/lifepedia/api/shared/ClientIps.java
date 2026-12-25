package com.lifepedia.api.shared;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HexFormat;

/** Chave de IP para limites: IPv4 inteiro e IPv6 agrupado pelo /64 (cada aparelho costuma ter vários endereços na mesma rede). */
public final class ClientIps {

    private static final int IPV6_PREFIX_BYTES = 8;

    private ClientIps() {
    }

    public static String key(String remoteAddr) {
        if (remoteAddr == null || remoteAddr.isBlank()) return "?";
        if (remoteAddr.indexOf(':') < 0) return remoteAddr;
        try {
            byte[] bytes = InetAddress.getByName(remoteAddr).getAddress();
            if (bytes.length != 16) return InetAddress.getByAddress(bytes).getHostAddress();
            return HexFormat.of().formatHex(bytes, 0, IPV6_PREFIX_BYTES) + "::/64";
        } catch (UnknownHostException e) {
            return remoteAddr;
        }
    }
}
