package com.wakeonlan.app.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class Device {

    private String id;
    private String name;
    private String macAddress;
    private String ipAddress;
    private int port;
    private long lastWokenAt;

    public Device(String id, String name, String macAddress, String ipAddress, int port) {
        this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
        this.name = name;
        this.macAddress = macAddress;
        this.ipAddress = (ipAddress == null || ipAddress.trim().isEmpty()) ? "255.255.255.255" : ipAddress.trim();
        this.port = (port > 0 && port <= 65535) ? port : 9;
    }

    public Device(String name, String macAddress, String ipAddress, int port) {
        this(UUID.randomUUID().toString(), name, macAddress, ipAddress, port);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public void setMacAddress(String macAddress) {
        this.macAddress = macAddress;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = (port > 0 && port <= 65535) ? port : 9;
    }

    public long getLastWokenAt() {
        return lastWokenAt;
    }

    public void setLastWokenAt(long lastWokenAt) {
        this.lastWokenAt = lastWokenAt;
    }

    /**
     * Retorna o endereço MAC formatado como XX:XX:XX:XX:XX:XX
     */
    public String getFormattedMac() {
        if (macAddress == null) return "";
        StringBuilder clean = new StringBuilder();
        for (char c : macAddress.toCharArray()) {
            if (Character.digit(c, 16) != -1) {
                clean.append(Character.toUpperCase(c));
            }
        }
        if (clean.length() == 12) {
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < 12; i += 2) {
                if (i > 0) formatted.append(":");
                formatted.append(clean.substring(i, i + 2));
            }
            return formatted.toString();
        }
        return macAddress;
    }

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        try {
            json.put("id", id);
            json.put("name", name);
            json.put("macAddress", macAddress);
            json.put("ipAddress", ipAddress);
            json.put("port", port);
            json.put("lastWokenAt", lastWokenAt);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return json;
    }

    public static Device fromJson(JSONObject json) {
        String id = json.optString("id", UUID.randomUUID().toString());
        String name = json.optString("name", "");
        String mac = json.optString("macAddress", "");
        String ip = json.optString("ipAddress", "255.255.255.255");
        int port = json.optInt("port", 9);
        Device device = new Device(id, name, mac, ip, port);
        device.setLastWokenAt(json.optLong("lastWokenAt", 0));
        return device;
    }
}
