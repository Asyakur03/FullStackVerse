@file:Suppress("DEPRECATION", "SpellCheckingInspection")

package com.example.nabawiproject

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocationForegroundService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val db = FirebaseFirestore.getInstance()
    private var idKaryawan: String = "-"
    private var namaKaryawan: String = "-"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // 🟢 FIX 1: Gunakan applicationContext agar tidak error "Activity was expected"
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(applicationContext)
        buatNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 🟢 FIX 2: Gunakan applicationContext untuk getSharedPreferences
        val sp = applicationContext.getSharedPreferences("NNI_STORAGE", Context.MODE_PRIVATE)
        idKaryawan = sp.getString("SAVED_ID", "-") ?: "-"
        namaKaryawan = sp.getString("SAVED_NAME", "-") ?: "-"

        startForeground(1001, buatNotifikasi("Sistem GPS NNI Aktif", "Sedang memantau pergerakan posisi Anda di lapangan."))
        mulaiPelacakanLokasiAgresif()

        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun mulaiPelacakanLokasiAgresif() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L).apply {
            setMinUpdateIntervalMillis(3000L)
            setMinUpdateDistanceMeters(1f)
        }.build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                val lokasiTerakhir = locationResult.lastLocation ?: return

                val tglHariIni = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                val jamSekarang = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

                val payloadKoordinat = mapOf(
                    "idKaryawan" to idKaryawan,
                    "namaKaryawan" to namaKaryawan,
                    "latitude" to lokasiTerakhir.latitude,
                    "longitude" to lokasiTerakhir.longitude,
                    "tanggal" to tglHariIni,
                    "jamUpdate" to jamSekarang,
                    "waktuEpoch" to System.currentTimeMillis()
                )

                db.collection("lokasi_live").document(idKaryawan).set(payloadKoordinat)
                    .addOnFailureListener { e -> Log.e("GPS_NNI", "Gagal update: ${e.message}") }
            }
        }

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    private fun buatNotifikasi(judul: String, isi: String): Notification {
        // 🟢 FIX 3: Gunakan applicationContext pada NotificationBuilder
        return NotificationCompat.Builder(applicationContext, "CHANNEL_GPS_NNI")
            .setContentTitle(judul)
            .setContentText(isi)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun buatNotificationChannel() {
        // 🟢 FIX 4: Hapus pengecekan versi SDK (karena sudah pasti >= 26) dan perbaiki getSystemService
        val channel = NotificationChannel(
            "CHANNEL_GPS_NNI",
            "Pelacak Lokasi Real-Time NNI",
            NotificationManager.IMPORTANCE_LOW
        )

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        if (::locationCallback.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        super.onDestroy()
    }
}