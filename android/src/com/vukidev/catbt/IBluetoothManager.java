package com.vukidev.catbt;

import java.util.List;

public interface IBluetoothManager {
    List<PairedDeviceInfo> getPairedDevices();
    boolean connectToPairedDevice(String macAddress, boolean force16Bit);
    void disconnect();
}