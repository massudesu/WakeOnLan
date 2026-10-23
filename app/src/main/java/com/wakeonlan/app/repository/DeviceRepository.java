package com.wakeonlan.app.repository;

import android.content.Context;
import android.content.SharedPreferences;

import com.wakeonlan.app.model.Device;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class DeviceRepository {

    private static final String PREFS_NAME = "wake_on_lan_prefs";
    private static final String KEY_DEVICES = "saved_devices";

    private final SharedPreferences prefs;

    public DeviceRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Retorna todos os dispositivos cadastrados salvos no SharedPreferences.
     */
    public List<Device> getDevices() {
        List<Device> list = new ArrayList<>();
        String jsonString = prefs.getString(KEY_DEVICES, null);
        if (jsonString == null || jsonString.isEmpty()) {
            return list;
        }

        try {
            JSONArray jsonArray = new JSONArray(jsonString);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                list.add(Device.fromJson(obj));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return list;
    }

    /**
     * Salva ou atualiza um dispositivo.
     */
    public void saveDevice(Device device) {
        List<Device> current = getDevices();
        int existingIndex = -1;
        for (int i = 0; i < current.size(); i++) {
            if (current.get(i).getId().equals(device.getId())) {
                existingIndex = i;
                break;
            }
        }

        if (existingIndex != -1) {
            current.set(existingIndex, device);
        } else {
            current.add(device);
        }

        saveAll(current);
    }

    /**
     * Remove um dispositivo pelo ID.
     */
    public void deleteDevice(String deviceId) {
        List<Device> current = getDevices();
        List<Device> updated = new ArrayList<>();
        for (Device d : current) {
            if (!d.getId().equals(deviceId)) {
                updated.add(d);
            }
        }
        saveAll(updated);
    }

    private void saveAll(List<Device> list) {
        JSONArray jsonArray = new JSONArray();
        for (Device d : list) {
            jsonArray.put(d.toJson());
        }
        prefs.edit().putString(KEY_DEVICES, jsonArray.toString()).apply();
    }
}
