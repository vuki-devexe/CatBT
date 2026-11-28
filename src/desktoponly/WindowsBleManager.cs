using System;
using System.IO;
using System.Threading;
using InTheHand.Net.Sockets;
using InTheHand.Net.Bluetooth;
using System.Net.Sockets;

public class WindowsBleManager : IBluetoothManager 
{
    private BluetoothListener _listener;
    private BluetoothClient _client;
    private Stream _stream;
    private bool _isListening = false;

    public bool StartServer() 
    {
        try 
        {
            _listener = new BluetoothListener(BluetoothService.SerialPort);
            _listener.Start();
            _client = _listener.AcceptBluetoothClient();            
            _stream = _client.GetStream();
            int incomingByte = _stream.ReadByte();
            
            if (incomingByte == 0x61)
            {
				int v1 = StaticVars.SampleRate;
				int v2 = StaticVars.BitRate;
				
				byte[] var1b = BitConverter.GetBytes(v1);
				byte[] var2b = BitConverter.GetBytes(v2);
				
				byte[] respond = new byte[1 + var1b.Length + var2b.Length];
				respond[0] = 0x70;
				Buffer.BlockCopy(var1b, 0, respond, 1, var1b.Length);
				Buffer.BlockCopy(var2b, 0, respond, 1 + var1b.Length, var2b.Length);
				_stream.Write(respond, 0, respond.Length);
				
	
				using (BinaryWriter writer = new BinaryWriter(_stream,System.Text.Encoding.UTF8, leaveOpen: true)){
					//byte[] buffer = System.Text.Encoding.UTF8.GetBytes("fin");
					writer.Write(StaticVars.SampleRate);
					writer.Write(StaticVars.BitRate);
					
					//writer.Write(buffer, 0, buffer.Length);
					writer.Flush();
				}
                _isListening = true;
                Thread listenThread = new Thread(ListenLoop);
                listenThread.IsBackground = true;
                listenThread.Start();
                
                return true;
				
            }
            
            Console.WriteLine("Handshake verification failed: Unexpected token.");
            Disconnect();
            return false;
        }
        catch (Exception ex) 
        {
            Console.WriteLine("Server error: " + ex.Message);
            Disconnect();
            return false;
        }
    }

    private void ListenLoop() 
    {
        byte[] buffer = new byte[512];
        while (_isListening) 
        {
            try 
            {
				
				int bytesRead = _stream.Read(buffer, 0, buffer.Length);
				if (bytesRead == 0) break;
				
            }
            catch { break; }
        }
    }
	public bool ConnectToPairedDevice(string macAddress)
	{
		return false; 
	}
	public Stream GetStream()
	{
		//System.Windows.Forms.MessageBox.Show(_client.Connected.ToString());
		
		if (_stream != null && _client != null && _client.Connected)
		//if (_stream != null && _client != null) // the not safe route
		{
			return _stream;
		}
		return null;
	}
    public void Disconnect() 
    {
        _isListening = false;
        if (_stream != null) _stream.Close();
        if (_client != null) _client.Close();
        if (_listener != null) _listener.Stop();
    }
}