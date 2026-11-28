using System;
using InTheHand.Net.Sockets;
using InTheHand.Net.Bluetooth;

public class PairedDeviceInfo
{
    public string FriendlyName { get; set; }
    public string MacAddress { get; set; }

    // This overrides what the ComboBox displays to the user
    public override string ToString()
    {
        return FriendlyName; 
    }
}