package com.vukidev.catbt;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.util.Log;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import java.util.UUID;

public class AndroidBteManager implements IBluetoothManager {
    
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket socket;
    private InputStream inputStream;
    private OutputStream outputStream;
    private boolean isListening = false;
	private boolean use16BitAudio = false;

    // Standard Bluetooth Serial Port Profile (SPP) UUID
    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    public AndroidBteManager() {
        this.bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    @Override
    public List<PairedDeviceInfo> getPairedDevices() {
        List<PairedDeviceInfo> deviceList = new ArrayList<PairedDeviceInfo>();
        if (bluetoothAdapter == null) return deviceList;

        // Query the Android phone's paired system registry
        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        
        if (pairedDevices != null) {
            for (BluetoothDevice device : pairedDevices) {
                PairedDeviceInfo info = new PairedDeviceInfo();
                info.setFriendlyName(device.getName());
                info.setMacAddress(device.getAddress()); 
                deviceList.add(info);
            }
        }
        return deviceList;
    }

    @Override
    public boolean connectToPairedDevice(final String macAddress, boolean force16Bit) {
		use16BitAudio = force16Bit;
		
		if (bluetoothAdapter == null) { return false; }
		try {
			BluetoothDevice device = bluetoothAdapter.getRemoteDevice(macAddress);
			socket = device.createRfcommSocketToServiceRecord(SPP_UUID);
			
			Log.d("CatBT", "Calling PC Server...");
			socket.connect(); 

			outputStream = socket.getOutputStream();
			inputStream = socket.getInputStream();

			// Standard link confirmation handshake token
			outputStream.write(0x61);
			outputStream.flush();

			int responseByte = inputStream.read();
			
			if (responseByte == 0x70){
				
				byte[] buffer = new byte[8];
				int bRead = 0;
				Log.e("CatBT", "fuck");
				while (bRead < buffer.length) {
					int res = inputStream.read(buffer, bRead ,buffer.length - bRead);
					if (res == -1) { disconnect(); return false; }
					bRead += res;
				}
				Log.e("CatBT", "you");
				//outputStream.flush();
				
				java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(buffer);
				bb.order(java.nio.ByteOrder.LITTLE_ENDIAN);
				
				int rvar1 = bb.getInt();
				int rvar2 = bb.getInt();
				
				StaticVars.SampleRate = rvar1;
				StaticVars.BitRate = rvar2;
				
				isListening = true;
				Thread t = new Thread(new Runnable() {
					@Override
					public void run() {
						listenLoop();
					}
				});
				t.setDaemon(true);
				t.start();

				return true;
			}
			disconnect();
			return false;

		} catch (IOException e) {
			disconnect();
			return false;
		}
	}

	private void listenLoop() {
		//int sampleRate = 48000; 
		//int channelConfig = AudioFormat.CHANNEL_OUT_STEREO;
		//int audioFormat = AudioFormat.ENCODING_PCM_FLOAT; //DEFAULT IS 32BIT (common for windows 10/11)
		int sampleRate = StaticVars.SampleRate;
		int channelConfig = AudioFormat.CHANNEL_OUT_MONO;
		int audioFormat = AudioFormat.ENCODING_PCM_16BIT;
		
		//if (use16BitAudio == true) {audioFormat = AudioFormat.ENCODING_PCM_16BIT;}

		try {
			int minBufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat);
			AudioTrack audioTrack = new AudioTrack(
				AudioManager.STREAM_MUSIC,
				sampleRate,
				channelConfig,
				audioFormat,
				Math.max(minBufferSize, 512),
				AudioTrack.MODE_STREAM
			);

			audioTrack.play();
			byte[] buffer = new byte[512];

			while (isListening) {
				int bytesRead = inputStream.read(buffer);
				if (bytesRead == -1) break;

				if (bytesRead > 0) {
					int validBytes = bytesRead - (bytesRead % 2);
					
					audioTrack.write(buffer, 0, validBytes);
				}
			}

			audioTrack.stop();
			audioTrack.release();

		} catch (IOException e) {
			Log.e("CatBT", "Stream disconnected: " + e.getMessage());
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