package com.wakeonlan.app.network;

import android.os.Handler;
import android.os.Looper;

import com.wakeonlan.app.model.Device;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WolSender {

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();

    public interface WolCallback {
        void onSuccess();
        void onError(Exception error);
    }

    /**
     * Valida se a string representa um endereço MAC válido.
     * Formatos aceitos: AA:BB:CC:DD:EE:FF, AA-BB-CC-DD-EE-FF,
     * AABB.CCDD.EEFF (Cisco) e AABBCCDDEEFF (sem separador).
     */
    public static boolean isValidMac(String mac) {
        if (mac == null) return false;
        String value = mac.trim();
        return value.matches("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}")
                || value.matches("(?i)([0-9a-f]{2}-){5}[0-9a-f]{2}")
                || value.matches("(?i)([0-9a-f]{4}\\.){2}[0-9a-f]{4}")
                || value.matches("(?i)[0-9a-f]{12}");
    }

    /**
     * Valida um IPv4 (ex: 192.168.0.255) ou um hostname simples.
     * Campo vazio é aceito e significa broadcast 255.255.255.255.
     */
    public static boolean isValidTarget(String target) {
        if (target == null || target.trim().isEmpty()) return true;
        String value = target.trim();
        if (value.matches("\\d{1,3}(\\.\\d{1,3}){3}")) {
            for (String part : value.split("\\.")) {
                if (Integer.parseInt(part) > 255) return false;
            }
            return true;
        }
        return !value.matches("[0-9.]+") && value.matches("(?i)[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*");
    }

    /** Valida uma porta UDP (1 a 65535). */
    public static boolean isValidPort(int port) {
        return port > 0 && port <= 65535;
    }

    /**
     * Converte o endereço MAC em formato texto para um array de 6 bytes.
     */
    public static byte[] macToBytes(String mac) throws IllegalArgumentException {
        if (!isValidMac(mac)) {
            throw new IllegalArgumentException("Endereço MAC inválido: " + mac);
        }
        StringBuilder clean = new StringBuilder();
        for (char c : mac.toCharArray()) {
            if (Character.digit(c, 16) != -1) {
                clean.append(c);
            }
        }

        byte[] bytes = new byte[6];
        for (int i = 0; i < 6; i++) {
            String hex = clean.substring(i * 2, i * 2 + 2);
            bytes[i] = (byte) Integer.parseInt(hex, 16);
        }
        return bytes;
    }

    /**
     * Cria o pacote de 102 bytes padrão do Magic Packet:
     * - 6 bytes com 0xFF
     * - 16 repetições consecutivas do endereço MAC (16 * 6 = 96 bytes)
     */
    public static byte[] createMagicPacket(byte[] macBytes) {
        if (macBytes == null || macBytes.length != 6) {
            throw new IllegalArgumentException("O MAC deve ter exatamente 6 bytes");
        }

        byte[] packet = new byte[6 + 16 * 6];

        // 6 primeiros bytes com 0xFF
        for (int i = 0; i < 6; i++) {
            packet[i] = (byte) 0xFF;
        }

        // 16 repetições do MAC
        for (int i = 0; i < 16; i++) {
            System.arraycopy(macBytes, 0, packet, 6 + i * 6, 6);
        }

        return packet;
    }

    /**
     * Envia o pacote mágico via UDP Broadcast de forma assíncrona.
     * Envia 3 pacotes em rajada com 50ms de intervalo para evitar perda no Wi-Fi.
     */
    public static void sendMagicPacketAsync(Device device, WolCallback callback) {
        Handler mainHandler = null;
        try {
            if (Looper.myLooper() != null || Looper.getMainLooper() != null) {
                mainHandler = new Handler(Looper.getMainLooper());
            }
        } catch (Throwable ignored) {}

        final Handler handler = mainHandler;
        EXECUTOR.execute(() -> {
            DatagramSocket socket = null;
            try {
                if (!isValidMac(device.getMacAddress())) {
                    throw new IllegalArgumentException("Endereço MAC inválido: " + device.getMacAddress());
                }

                byte[] macBytes = macToBytes(device.getMacAddress());
                byte[] packetBytes = createMagicPacket(macBytes);

                String targetIp = device.getIpAddress();
                if (targetIp == null || targetIp.trim().isEmpty()) {
                    targetIp = "255.255.255.255";
                }

                InetAddress targetAddress = InetAddress.getByName(targetIp.trim());
                int port = (device.getPort() > 0 && device.getPort() <= 65535) ? device.getPort() : 9;

                socket = new DatagramSocket();
                socket.setBroadcast(true);

                DatagramPacket datagramPacket = new DatagramPacket(
                        packetBytes, packetBytes.length, targetAddress, port
                );

                // Envia 3 pacotes espaçados por 50ms
                for (int i = 0; i < 3; i++) {
                    socket.send(datagramPacket);
                    if (i < 2) {
                        Thread.sleep(50);
                    }
                }

                if (callback != null) {
                    if (handler != null) {
                        handler.post(callback::onSuccess);
                    } else {
                        callback.onSuccess();
                    }
                }
            } catch (Exception e) {
                if (callback != null) {
                    if (handler != null) {
                        handler.post(() -> callback.onError(e));
                    } else {
                        callback.onError(e);
                    }
                }
            } finally {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            }
        });
    }
}
