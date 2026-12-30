package com.example.picoserialbridge
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.IBinder
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
class SerialBridgeService : Service() {
private var running = false
private var port: UsbSerialPort? = null
private var serverSocket: ServerSocket? = null
override fun onBind(intent: Intent?): IBinder? = null
override fun onCreate() {
super.onCreate()
startForeground(1, buildNotification())
running = true
Thread { bridgeLoop() }.start()
}
private fun buildNotification(): Notification {
val channelId = "pico_bridge"
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
val ch = NotificationChannel(channelId, "Pico Bridge", NotificationManager.IMPORTANCE_LOW)
val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
nm.createNotificationChannel(ch)
}
val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
Notification.Builder(this, channelId)
} else {
Notification.Builder(this)
}
return builder.setContentTitle("Pico Bridge activ").setContentText("Asculta pe 127.0.0.1:8765").build()
}
private fun openPicoPort(): UsbSerialPort? {
val manager = getSystemService(Context.USB_SERVICE) as UsbManager
val dev = manager.deviceList.values.firstOrNull { it.vendorId == 0x2e8a && it.productId == 0x0005 } ?: return null
if (!manager.hasPermission(dev)) return null
val driver = UsbSerialProber.getDefaultProber().probeDevice(dev) ?: return null
val conn = manager.openDevice(dev) ?: return null
val p = driver.ports.firstOrNull() ?: return null
p.open(conn)
p.setParameters(115200, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
return p
}
private fun bridgeLoop() {
try {
serverSocket = ServerSocket(8765, 1, InetAddress.getByName("127.0.0.1"))
while (running) {
val client = serverSocket?.accept() ?: break
Thread {
try {
if (port == null) port = openPicoPort()
val p = port
val reader = BufferedReader(InputStreamReader(client.getInputStream()))
val out = client.getOutputStream()
val rx = ByteArray(256)
while (running) {
val line = reader.readLine() ?: break
if (p == null) {
out.write("ERR_NO_PORT\n".toByteArray())
out.flush()
continue
}
p.write((line + "\n").toByteArray(), 1000)
val n = p.read(rx, 500)
if (n > 0) {
out.write(rx, 0, n)
out.flush()
}
}
client.close()
} catch (_: Exception) {
try { client.close() } catch (_: Exception) {}
}
}.start()
}
} catch (_: Exception) {}
}
override fun onDestroy() {
running = false
try { port?.close() } catch (_: Exception) {}
try { serverSocket?.close() } catch (_: Exception) {}
super.onDestroy()
}
}
