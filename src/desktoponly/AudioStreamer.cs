using System;
using System.IO;
using System.Windows.Forms;
using System.Drawing;
using NAudio.Wave;
using NAudio.CoreAudioApi;
using System.Threading;

public class AudioStreamer
{
    private WasapiLoopbackCapture _capture;
    private Stream _bluetoothStream;
	
	private readonly object _lockObject = new object();

    public void StartStreaming(Stream bluetoothStream)
    {
        _bluetoothStream = bluetoothStream;

        try 
        {
            _capture = new WasapiLoopbackCapture();
			
            WaveFormat nativeFormat = _capture.WaveFormat;
            
			StaticVars.SampleRate = nativeFormat.SampleRate;
			StaticVars.BitRate = nativeFormat.BitsPerSample;
            MessageBox.Show("System audio format detected: " + StaticVars.SampleRate + "Hz, " + StaticVars.BitRate + "-bit");
			_capture.DataAvailable += (sender, e) =>
            {
				//if (_bluetoothStream != null || _bluetoothStream.CanWrite)
				//{
				//	return;
				//}
				
				//if(!Monitor.TryEnter(_lockObject))
				//{
				//	return;
				//}
				

                try
                {
                    if (_bluetoothStream != null && _bluetoothStream.CanWrite && e.BytesRecorded > 0)
                    {
                        
						//int samplesPerChannel = e.BytesRecorded / 8; // 4 bytes per sample * 2 channels
						int samplesPerChannel = e.BytesRecorded / 16; // 4 bytes per sample * 2 channels
    
						byte[] lowResBuffer = new byte[(samplesPerChannel / 2) * 2]; 

						int outIndex = 0;
						for (int i = 0; i < samplesPerChannel; i += 2) {
							float sample = BitConverter.ToSingle(e.Buffer, i * 8); 
							sample = Math.Max(-1.0f, Math.Min(1.0f, sample));
							short pcm16 = (short)(sample * 32767.0f);

							lowResBuffer[outIndex++] = (byte)(pcm16 & 0xFF);
							lowResBuffer[outIndex++] = (byte)((pcm16 >> 8) & 0xFF);
						}
						if (bluetoothStream.CanWrite){
							_bluetoothStream.Write(lowResBuffer, 0, lowResBuffer.Length);
							_bluetoothStream.Flush();
						}
                    }
                }
                catch { /* Ignore pipe write drops during active disconnection */ }
            };

            _capture.StartRecording();
        }
        catch (Exception ex)
        {
            throw new InvalidOperationException("WASAPI Hook Failure: " + ex.Message, ex);
        }
    }

    public void StopStreaming()
    {
        if (_capture != null)
        {
            _capture.StopRecording();
            _capture.Dispose();
            _capture = null;
        }
    }
}