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
     * Valida se a string representa um endereço MAC válido (12 dígitos hexadecimais).
     */
    public static boolean isValidMac(String mac) {
        if (mac == null) return false;
        StringBuilder clean = new StringBuilder();
        for (char c : mac.toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                clean.append(c);
            }
        }
        if (clean.length() != 12) return false;
        for (int i = 0; i < clean.length(); i++) {
            char c = clean.charAt(i);
            boolean isHex = (c >= '0' && c <= '9') ||
                            (c >= 'a' && c <= 'f') ||
                            (c >= 'A' && c <= 'F');
            if (!isHex) return false;
        }
        return true;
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
            if (Character.isLetterOrDigit(c)) {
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
