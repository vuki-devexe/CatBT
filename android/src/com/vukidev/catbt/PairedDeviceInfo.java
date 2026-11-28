package com.vukidev.catbt;

public class PairedDeviceInfo {
    private String friendlyName;
    private String macAddress;

    public String getFriendlyName() { return friendlyName; }
    public void setFriendlyName(String name) { this.friendlyName = name; }

    public String getMacAddress() { return macAddress; }
    public void setMacAddress(String address) { this.macAddress = address; }
}