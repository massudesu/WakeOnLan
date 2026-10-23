package com.wakeonlan.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.wakeonlan.app.adapter.DeviceAdapter;
import com.wakeonlan.app.model.Device;
import com.wakeonlan.app.network.WolSender;
import com.wakeonlan.app.repository.DeviceRepository;

import java.util.List;

public class MainActivity extends AppCompatActivity implements DeviceAdapter.OnDeviceListener {

    private DeviceRepository repository;
    private DeviceAdapter adapter;
    private RecyclerView rvDevices;
    private View emptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new DeviceRepository(this);

        rvDevices = findViewById(R.id.rv_devices);
        emptyState = findViewById(R.id.ll_empty_state);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add_device);
        View btnEmptyAdd = findViewById(R.id.btn_empty_add);

        adapter = new DeviceAdapter(this);
        rvDevices.setLayoutManager(new LinearLayoutManager(this));
        rvDevices.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> showAddEditDialog(null));
        btnEmptyAdd.setOnClickListener(v -> showAddEditDialog(null));

        loadDevices();
    }

    private void loadDevices() {
        List<Device> list = repository.getDevices();
        adapter.setDevices(list);

        if (list.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rvDevices.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            rvDevices.setVisibility(View.VISIBLE);
        }
    }

    private void showAddEditDialog(Device existingDevice) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_device, null);

        TextInputLayout tilName = dialogView.findViewById(R.id.til_name);
        TextInputLayout tilMac = dialogView.findViewById(R.id.til_mac);
        TextInputLayout tilIp = dialogView.findViewById(R.id.til_ip);
        TextInputLayout tilPort = dialogView.findViewById(R.id.til_port);

        TextInputEditText etName = dialogView.findViewById(R.id.et_name);
        TextInputEditText etMac = dialogView.findViewById(R.id.et_mac);
        TextInputEditText etIp = dialogView.findViewById(R.id.et_ip);
        TextInputEditText etPort = dialogView.findViewById(R.id.et_port);

        if (existingDevice != null) {
            etName.setText(existingDevice.getName());
            etMac.setText(existingDevice.getFormattedMac());
            etIp.setText(existingDevice.getIpAddress());
            etPort.setText(String.valueOf(existingDevice.getPort()));
        }

        // Validação dinâmica do MAC durante a digitação
        etMac.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && s.length() > 0) {
                    if (WolSender.isValidMac(s.toString())) {
                        tilMac.setError(null);
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        int titleRes = (existingDevice == null) ? R.string.title_add_device : R.string.title_edit_device;

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(titleRes)
                .setView(dialogView)
                .setPositiveButton(R.string.btn_save, null)
                .setNegativeButton(R.string.btn_cancel, (d, which) -> d.dismiss())
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = etName.getText() != null ? etName.getText().toString().trim() : "";
                String mac = etMac.getText() != null ? etMac.getText().toString().trim() : "";
                String ip = etIp.getText() != null ? etIp.getText().toString().trim() : "255.255.255.255";
                String portStr = etPort.getText() != null ? etPort.getText().toString().trim() : "9";

                boolean valid = true;

                if (name.isEmpty()) {
                    tilName.setError("Informe o nome do dispositivo");
                    valid = false;
                } else {
                    tilName.setError(null);
                }

                if (!WolSender.isValidMac(mac)) {
                    tilMac.setError("Endereço MAC inválido (12 hex)");
                    valid = false;
                } else {
                    tilMac.setError(null);
                }

                if (valid) {
                    int port = 9;
                    try {
                        port = Integer.parseInt(portStr);
                    } catch (NumberFormatException ignored) {}

                    Device deviceToSave;
                    if (existingDevice != null) {
                        existingDevice.setName(name);
                        existingDevice.setMacAddress(mac);
                        existingDevice.setIpAddress(ip.isEmpty() ? "255.255.255.255" : ip);
                        existingDevice.setPort(port);
                        deviceToSave = existingDevice;
                    } else {
                        deviceToSave = new Device(name, mac, ip, port);
                    }

                    repository.saveDevice(deviceToSave);
                    loadDevices();
                    dialog.dismiss();

                    Snackbar.make(findViewById(android.R.id.content),
                            "Dispositivo \"" + name + "\" salvo!",
                            Snackbar.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private void showDeleteConfirmDialog(Device device) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.btn_delete)
                .setMessage("Tem certeza que deseja remover \"" + device.getName() + "\"?")
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    repository.deleteDevice(device.getId());
                    loadDevices();
                    Snackbar.make(findViewById(android.R.id.content),
                            "\"" + device.getName() + "\" removido.",
                            Snackbar.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    @Override
    public void onWake(Device device, MaterialButton btnWake, ProgressBar pbWaking) {
        btnWake.setEnabled(false);
        btnWake.setText(R.string.wake_sending);
        pbWaking.setVisibility(View.VISIBLE);

        WolSender.sendMagicPacketAsync(device, new WolSender.WolCallback() {
            @Override
            public void onSuccess() {
                btnWake.setEnabled(true);
                btnWake.setText(R.string.btn_wake);
                pbWaking.setVisibility(View.GONE);

                Snackbar.make(findViewById(android.R.id.content),
                        "⚡ Pacote mágico enviado para \"" + device.getName() + "\"!",
                        Snackbar.LENGTH_LONG).show();
            }

            @Override
            public void onError(Exception error) {
                btnWake.setEnabled(true);
                btnWake.setText(R.string.btn_wake);
                pbWaking.setVisibility(View.GONE);

                Snackbar.make(findViewById(android.R.id.content),
                        "Erro ao enviar sinal: " + error.getMessage(),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onEdit(Device device) {
        showAddEditDialog(device);
    }

    @Override
    public void onDelete(Device device) {
        showDeleteConfirmDialog(device);
    }
}
