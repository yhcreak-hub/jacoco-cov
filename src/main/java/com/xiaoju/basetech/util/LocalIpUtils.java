package com.xiaoju.basetech.util;

import org.springframework.beans.factory.annotation.Value;

import java.net.SocketException;

public class LocalIpUtils {

    @Value(value = "${server.port}")
    private static String port;
    public static String getTomcatBaseUrl() {
        try {
            String localIp = GetIPAddress.getLinuxLocalIp();
            return "http://" + localIp + ":"+port+"/";
        } catch (SocketException e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }

    }

}
