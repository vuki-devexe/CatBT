import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;

public class AndroidBleManager implements IBluetoothManager {
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket socket;
    private InputStream inputStream;
    private OutputStream outputStream;
    private boolean isListening = false;
    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    public AndroidBluetoothManager() {
        this.bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    @Override
    public void connectToPairedDevice(final String targetIdentifier) {
        if (bluetoothAdapter == null) return;

        new Thread(new Runnable() {
            @Override
            public void run() {
                Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
                BluetoothDevice targetDevice = null;

                for (BluetoothDevice device : pairedDevices) {
                    if (device.getName().equalsIgnoreCase(targetIdentifier) || 
                        device.getAddress().equalsIgnoreCase(targetIdentifier)) {
                        targetDevice = device;
                        break;
                    }
                }

                if (targetDevice == null) {
                    System.out.println("Android Error: Device match not found.");
                    return;
                }

                try {
                    socket = targetDevice.createRfcommSocketToServiceRecord(SPP_UUID);
                    socket.connect();
                    inputStream = socket.getInputStream();
                    outputStream = socket.getOutputStream();
                    isListening = true;

                    System.out.println("Android connected to targeted device!");

                    // Immediate continuous loop entry
                    byte[] buffer = new byte[1024];
                    while (isListening) {
                        int bytesRead = inputStream.read(buffer);
                        if (bytesRead == -1) break;
                        
                        System.out.println("Android: Packet ping parsed.");
                    }
                } catch (IOException e) {
                    System.out.println("Android connection broke: " + e.getMessage());
                }
            }
        }).start();
    }

    @Override
    public void sendPacket(byte[] data) {
        try {
            if (outputStream != null) {
                outputStream.write(data);
                outputStream.flush();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void disconnect() {
        isListening = false;
        try {
            if (inputStream != null) inputStream.close();
            if (outputStream != null) outputStream.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}