package com.vukidev.catbt;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.CheckBox;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private Spinner deviceSpinner;
    private Button connectButton;
    private AndroidBteManager btManager;
    private List<PairedDeviceInfo> pairedList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        deviceSpinner = (Spinner) findViewById(R.id.device_spinner);
        connectButton = (Button) findViewById(R.id.connect_button);
        btManager = new AndroidBteManager();

        connectButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
				CheckBox chk16Bit = (CheckBox) findViewById(R.id.chk_force_16bit);
				boolean force16 = chk16Bit.isChecked();
                handleConnectionAttempt(force16);
            }
        });

        // Try to handle runtime permissions using reflection
        if (!handleRuntimePermissionsSafely()) {
            // If we don't need permissions (older phone) or they are already granted, load immediately
            loadPairedDevices();
        }
    }

    /**
     * Uses reflection to call modern permission APIs so API 21 javac doesn't crash.
     * @return true if we are actively waiting for the user to respond to a popup prompt.
     */
    private boolean handleRuntimePermissionsSafely() {
        try {
            // 1. Check if the checkSelfPermission method exists on this phone
            Method checkMethod = Activity.class.getMethod("checkSelfPermission", String.class);
            
            // 2. Run: checkSelfPermission("android.permission.BLUETOOTH_CONNECT")
            // PackageManager.PERMISSION_GRANTED is always 0
            int hasPermission = (Integer) checkMethod.invoke(this, "android.permission.BLUETOOTH_CONNECT");
            
            if (hasPermission != 0) {
                // 3. If we don't have permission, look up requestPermissions(String[], int)
                Method requestMethod = Activity.class.getMethod("requestPermissions", String[].class, int.class);
                
                // 4. Fire the popup!
                Toast.makeText(this, "Requesting Bluetooth Access...", Toast.LENGTH_SHORT).show();
                requestMethod.invoke(this, new String[]{"android.permission.BLUETOOTH_CONNECT"}, 101);
                return true; // Actively prompting, don't load layout yet
            }
        } catch (Exception e) {
            // Method doesn't exist (the phone is running an old Android version), skip check safely
        }
        return false;
    }

    // Modern Android phones call this automatically after the user clicks "Allow" or "Deny"
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == 0) {
                // User clicked ALLOW!
                loadPairedDevices();
            } else {
                // User clicked DENY
                Toast.makeText(this, "Permission denied. Cannot scan devices.", Toast.LENGTH_LONG).show();
                connectButton.setEnabled(false);
                connectButton.setText("No Permission");
            }
        }
    }

    private void loadPairedDevices() {
        try {
            pairedList = btManager.getPairedDevices();
            List<String> displayNames = new ArrayList<String>();

            if (pairedList != null) {
                for (PairedDeviceInfo info : pairedList) {
                    displayNames.add(info.getFriendlyName());
                }
            }

            if (displayNames.isEmpty()) {
                displayNames.add("No paired devices found.");
                connectButton.setEnabled(false);
            } else {
                connectButton.setEnabled(true);
                connectButton.setText("Connect");
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                    android.R.layout.simple_spinner_item, displayNames);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            deviceSpinner.setAdapter(adapter);
        } catch (SecurityException e) {
            Toast.makeText(this, "Security Error: Missing Bluetooth Permissions!", Toast.LENGTH_LONG).show();
            connectButton.setEnabled(false);
        }
    }

    private void handleConnectionAttempt(boolean force16Bit) {
        if (pairedList == null || pairedList.isEmpty()) return;
        
        int selectedIndex = deviceSpinner.getSelectedItemPosition();
        if (selectedIndex < 0 || selectedIndex >= pairedList.size()) return;

        final String targetMac = pairedList.get(selectedIndex).getMacAddress();

        connectButton.setEnabled(false);
        connectButton.setText("Verifying...");
		final boolean f16bit = force16Bit;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean isVerified = btManager.connectToPairedDevice(targetMac,f16bit);

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isVerified) {
                            connectButton.setText("Verified & Connected!");
                            connectButton.setBackgroundColor(0xFF4CAF50);
                            Toast.makeText(MainActivity.this, "Handshake Success!"+StaticVars.SampleRate+"Hz "+StaticVars.BitRate+"Bit", Toast.LENGTH_SHORT).show();
                        } else {
                            connectButton.setEnabled(true);
                            connectButton.setText("Connect");
                            connectButton.setBackgroundColor(0xFF2196F3);
                            Toast.makeText(MainActivity.this, "Target application did not acknowledge ping.", Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (btManager != null) {
            btManager.disconnect();
        }
    }
}