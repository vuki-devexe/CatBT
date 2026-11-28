using System;
using System.IO;
using InTheHand.Net.Sockets;
using InTheHand.Net.Bluetooth;

public interface IBluetoothManager
{
    // C# side must match the method layout, even if the server ignores the boolean value
    bool ConnectToPairedDevice(string macAddress);
    //System.Collections.Generic.List<PairedDeviceInfo> GetPairedDevices();
    void Disconnect();
    Stream GetStream(); 
}