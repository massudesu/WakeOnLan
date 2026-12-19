package com.wakeonlan.app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.wakeonlan.app.R;
import com.wakeonlan.app.model.Device;

import java.util.ArrayList;
import java.util.List;

public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder> {

    public interface OnDeviceListener {
        void onWake(Device device, MaterialButton btnWake, ProgressBar pbWaking);
        void onEdit(Device device);
        void onDelete(Device device);
    }

    private final List<Device> devices = new ArrayList<>();
    private final OnDeviceListener listener;

    public DeviceAdapter(OnDeviceListener listener) {
        this.listener = listener;
    }

    public void setDevices(List<Device> newDevices) {
        devices.clear();
        if (newDevices != null) {
            devices.addAll(newDevices);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DeviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_device, parent, false);
        return new DeviceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceViewHolder holder, int position) {
        Device device = devices.get(position);
        holder.tvName.setText(device.getName());
        holder.tvIpPort.setText(String.format("%s:%d", device.getIpAddress(), device.getPort()));
        holder.tvMac.setText(device.getFormattedMac());
        if (device.getLastWokenAt() > 0) {
            String when = new java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
                    .format(new java.util.Date(device.getLastWokenAt()));
            holder.tvLastWoken.setText("Último sinal: " + when);
            holder.tvLastWoken.setVisibility(View.VISIBLE);
        } else {
            holder.tvLastWoken.setVisibility(View.GONE);
        }

        holder.btnWake.setEnabled(true);
        holder.btnWake.setVisibility(View.VISIBLE);
        holder.pbWaking.setVisibility(View.GONE);

        holder.btnWake.setOnClickListener(v -> {
            if (listener != null) {
                listener.onWake(device, holder.btnWake, holder.pbWaking);
            }
        });

        holder.btnMenu.setOnClickListener(v -> {
            Context context = v.getContext();
            PopupMenu popup = new PopupMenu(context, v);
            popup.getMenu().add(0, 1, 0, R.string.btn_edit);
            popup.getMenu().add(0, 2, 1, R.string.btn_delete);
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    if (listener != null) listener.onEdit(device);
                    return true;
                } else if (item.getItemId() == 2) {
                    if (listener != null) listener.onDelete(device);
                    return true;
                }
                return false;
            });
            popup.show();
        });
    }

    @Override
    public int getItemCount() {
        return devices.size();
    }

    public static class DeviceViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvIpPort, tvMac, tvLastWoken;
        ImageButton btnMenu;
        MaterialButton btnWake;
        ProgressBar pbWaking;

        public DeviceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_device_name);
            tvIpPort = itemView.findViewById(R.id.tv_device_ip_port);
            tvMac = itemView.findViewById(R.id.tv_mac_address);
            tvLastWoken = itemView.findViewById(R.id.tv_last_woken);
            btnMenu = itemView.findViewById(R.id.btn_menu);
            btnWake = itemView.findViewById(R.id.btn_wake);
            pbWaking = itemView.findViewById(R.id.pb_waking);
        }
    }
}
