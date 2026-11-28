using System;
using System.Windows.Forms;
using System.Drawing;
using System.Threading;
using System.IO;

namespace BuiltInApp
{
    public class MainWindow : Form
    {
        private Label _statusLabel;
        private Button _serverButton;
        private WindowsBleManager _bluetooth;
        private bool _isServerRunning = false;
		private AudioStreamer _audioStreamer; 
		
        public MainWindow()
        {
            // Cast it directly to WindowsBleManager so we can use the server method
            _bluetooth = new WindowsBleManager();

            this.Text = "CatBT Server";
            this.Size = new Size(300, 180);
            this.FormBorderStyle = FormBorderStyle.FixedSingle;
            this.MaximizeBox = false;
            this.StartPosition = FormStartPosition.CenterScreen;

            Panel panel = new Panel();
            panel.Dock = DockStyle.Fill;
            panel.Padding = new Padding(15);

            _statusLabel = new Label();
            _statusLabel.Text = "Server Offline";
            _statusLabel.Font = new Font(_statusLabel.Font.FontFamily, 10, FontStyle.Bold);
            _statusLabel.Location = new Point(15, 20);
            _statusLabel.Size = new Size(250, 25);
            panel.Controls.Add(_statusLabel);

            _serverButton = new Button();
            _serverButton.Text = "Start Server";
            _serverButton.Location = new Point(15, 60);
            _serverButton.Size = new Size(255, 45);
            _serverButton.Click += new EventHandler(BtnServer_Click);
			
			this.Closing += new System.ComponentModel.CancelEventHandler(Window_Closing);
			
            panel.Controls.Add(_serverButton);

            this.Controls.Add(panel);
        }
		private void Window_Closing(object sender, EventArgs e)
        {
			if (_isServerRunning == true) {
				if (_audioStreamer != null) {
					_audioStreamer.StopStreaming();
				}
				_bluetooth.Disconnect();
			}
			System.Windows.Forms.Application.Exit();
			//System.Enviroment.Exit(0):
		}
        private void BtnServer_Click(object sender, EventArgs e)
        {
            if (!_isServerRunning)
            {
                _isServerRunning = true;
                _serverButton.Enabled = false;
                _serverButton.Text = "Waiting for Client...";
                _statusLabel.Text = "Server Started Waiting...";
                _statusLabel.ForeColor = Color.Orange;
                this.Refresh();

                Thread serverThread = new Thread(() =>
                {
                    bool isVerified = _bluetooth.StartServer();

                    this.Invoke((MethodInvoker)delegate
                    {
                        if (isVerified)
						{
							_statusLabel.Text = "Client Connected!";
							_statusLabel.ForeColor = Color.Green;
							_serverButton.Text = "Stop Server";
							_serverButton.BackColor = Color.LightGreen;
							_serverButton.Enabled = true;

							try
							{
								Stream rawPipe = _bluetooth.GetStream();
								if (rawPipe != null)
								{
									_audioStreamer = new AudioStreamer();
									
									_audioStreamer.StartStreaming(rawPipe);
								}
								else
								{
									MessageBox.Show("An Error Accoured", "Stream Error");
									ResetServerUI();
								}
							}
							catch (Exception audioEx)
							{
								MessageBox.Show("Audio Engine initialization failed!\n\nDetails: "+audioEx.Message.ToString()+"\n\nStack: "+audioEx.StackTrace.ToString()+"", "Runtime Crash Caught");
								
								if (_audioStreamer != null) _audioStreamer.StopStreaming();
								_bluetooth.Disconnect();
								ResetServerUI();
							}
						} else {
							MessageBox.Show("sad :(");
						}
                    });
                });

                serverThread.IsBackground = true;
                serverThread.Start();
            }
            else
            {

				if (_audioStreamer != null) {
					_audioStreamer.StopStreaming();
				}
                _bluetooth.Disconnect();
                ResetServerUI();
            }
        }

        private void ResetServerUI()
        {
            _isServerRunning = false;
            _serverButton.Enabled = true;
            _serverButton.Text = "Start Server";
            _serverButton.BackColor = SystemColors.Control;
            _statusLabel.Text = "Server Offline";
            _statusLabel.ForeColor = SystemColors.ControlText;
        }

        [STAThread]
        public static void Main()
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new MainWindow());
        }
    }
}