package com.example.picoserialbridge
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
class MainActivity : AppCompatActivity() {
private val actionUsb = "com.example.picoserialbridge.USB_PERMISSION"
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
val status = TextView(this).apply { text = "Apasa Start pentru Pico Bridge" }
val btn = Button(this).apply { text = "Start Bridge" }
btn.setOnClickListener {
requestPicoPermissionAndStart()
status.text = "Pornit (verifica permisiunea USB)"
}
setContentView(btn)
}
private fun requestPicoPermissionAndStart() {
val manager = getSystemService(Context.USB_SERVICE) as UsbManager
val dev = manager.deviceList.values.firstOrNull { it.vendorId == 0x2e8a && it.productId == 0x0005 }
if (dev != null && !manager.hasPermission(dev)) {
val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
val pi = PendingIntent.getBroadcast(this, 0, Intent(actionUsb), flags)
manager.requestPermission(dev, pi)
}
val svc = Intent(this, SerialBridgeService::class.java)
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
startForegroundService(svc)
} else {
startService(svc)
}
}
}
