@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST")

package com.example.nabawiproject

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class NotifikasiService : Service() {

    private val db = FirebaseFirestore.getInstance()
    private val CHANNEL_ID = "NNI_HIGH_IMPORTANCE_CHANNEL"
    private val listeners = mutableListOf<ListenerRegistration>()

    private var waktuMulaiRadar = 0L
    private val handlerAlarm = Handler(Looper.getMainLooper())
    private var tanggalTerakhirNotif = ""

    private val runnableAlarmAbsen = object : Runnable {
        override fun run() {
            val kalender = Calendar.getInstance()
            val jam = kalender.get(Calendar.HOUR_OF_DAY)
            val menit = kalender.get(Calendar.MINUTE)
            val tanggalHariIni = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

            if (jam == 9 && menit == 1 && tanggalTerakhirNotif != tanggalHariIni) {
                tampilkanNotifikasiPonsel(
                    judul = "⏰ PERINGATAN ABSENSI!",
                    pesan = "Waktu menunjukkan pukul 09:01 WIB. Jika Anda belum absen masuk, status hari ini otomatis TERLAMBAT."
                )
                tanggalTerakhirNotif = tanggalHariIni
            }
            handlerAlarm.postDelayed(this, 60000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        waktuMulaiRadar = System.currentTimeMillis()
        buatChannelNotifikasi()

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Sistem NNI Aktif")
            .setContentText("Memantau logistik & radar operasional...")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        startForeground(1, notification)

        val sp = getSharedPreferences("NNI_STORAGE", Context.MODE_PRIVATE)
        val namaSaya = sp.getString("SAVED_NAMA", "") ?: ""
        val divisiSaya = sp.getString("SAVED_POSISI", "") ?: ""

        // 🟢 PERBAIKAN FATAL: Menyamakan format dengan FirestoreHelper (MM_yyyy)
        val partisiBulanIni = SimpleDateFormat("MM_yyyy", Locale.getDefault()).format(Date())

        pantauSubKoleksiBulanan("data_izin_karyawan", partisiBulanIni, "Izin/Sakit")
        pantauSubKoleksiBulanan("reimbursement", partisiBulanIni, "Reimbursement")
        pantauSubKoleksiBulanan("kasbon", partisiBulanIni, "Kasbon")
        pantauSubKoleksiBulanan("cuti", partisiBulanIni, "Cuti")

        pantauRequestGudangLive()
        pantauTiketJaringan(namaSaya, divisiSaya)
        pantauStatusRequestSaya(namaSaya)

        handlerAlarm.postDelayed(runnableAlarmAbsen, 10000)
    }

    // 🟢 PERBAIKAN FATAL: Membaca path yang BENAR (records/arsip_MM_yyyy/namaModul)
    private fun pantauSubKoleksiBulanan(koleksiInduk: String, bulanIni: String, namaMenu: String) {
        val fieldStatus = if (koleksiInduk == "kasbon") "statusFinal" else "statusApproval"
        val variasiStatus = listOf("Pending", "PENDING", "Menunggu PM", "MENUNGGU PM")

        val reg = db.collection("records")
            .document("arsip_$bulanIni")
            .collection(koleksiInduk)
            .whereIn(fieldStatus, variasiStatus)
            .addSnapshotListener { snaps, _ ->
                if (snaps == null) return@addSnapshotListener
                for (dc in snaps.documentChanges) {
                    if (dc.type == DocumentChange.Type.ADDED) {
                        val waktuSubmit = dc.document.getLong("waktuSubmit") ?: 0L
                        if (waktuSubmit > waktuMulaiRadar) {
                            val pemohon = dc.document.getString("namaKaryawan") ?: "Karyawan"
                            tampilkanNotifikasiPonsel("🚨 Approval $namaMenu Baru!", "$pemohon menunggu konfirmasi ACC Anda.")
                        }
                    }
                }
            }
        listeners.add(reg)
    }

    private fun pantauRequestGudangLive() {
        val variasiStatus = listOf("MENUNGGU", "Menunggu", "PENDING", "Pending")
        val reg = db.collection("req_gudang_live")
            .whereIn("status", variasiStatus)
            .addSnapshotListener { snaps, _ ->
                if (snaps == null) return@addSnapshotListener
                for (dc in snaps.documentChanges) {
                    if (dc.type == DocumentChange.Type.ADDED) {
                        val waktu = dc.document.getLong("waktu") ?: 0L
                        if (waktu > waktuMulaiRadar) {
                            val pemohon = dc.document.getString("pemohon") ?: "Teknisi"
                            val barang = dc.document.getString("nama") ?: "Material"
                            tampilkanNotifikasiPonsel("📦 Permintaan Material Baru!", "$pemohon meminta $barang dari gudang.")
                        }
                    }
                }
            }
        listeners.add(reg)
    }

    private fun pantauStatusRequestSaya(namaSaya: String) {
        if (namaSaya.isBlank()) return
        val reg = db.collection("req_gudang_live")
            .whereEqualTo("pemohon", namaSaya)
            .whereEqualTo("status", "DISETUJUI")
            .addSnapshotListener { snaps, _ ->
                if (snaps == null) return@addSnapshotListener
                for (dc in snaps.documentChanges) {
                    if (dc.type == DocumentChange.Type.MODIFIED || dc.type == DocumentChange.Type.ADDED) {
                        val waktu = dc.document.getLong("waktu") ?: 0L
                        if (waktu > waktuMulaiRadar) {
                            val barang = dc.document.getString("nama") ?: "Material"
                            tampilkanNotifikasiPonsel("📦 BARANG GUDANG SIAP!", "Rekues [$barang] Anda telah disetujui IT. Silakan ambil di meja gudang NNI.")
                        }
                    }
                }
            }
        listeners.add(reg)
    }

    private fun pantauTiketJaringan(namaSaya: String, divisiSaya: String) {
        val isAdminAtauIT = divisiSaya.contains("Admin", true) || divisiSaya.contains("IT", true) || divisiSaya.contains("CS", true)

        if (isAdminAtauIT) {
            val regAdmin = db.collection("laporan_jaringan")
                .whereEqualTo("statusFinal", "OPEN")
                .addSnapshotListener { snaps, _ ->
                    if (snaps == null) return@addSnapshotListener
                    for (dc in snaps.documentChanges) {
                        if (dc.type == DocumentChange.Type.ADDED) {
                            val waktuBuat = dc.document.getLong("waktuBuat") ?: 0L
                            if (waktuBuat > waktuMulaiRadar) {
                                val noTiket = dc.document.getString("noTiket") ?: "-"
                                val pelanggan = dc.document.getString("namaPelanggan") ?: "-"
                                val teknisi = dc.document.getString("ikrBertugas") ?: "-"
                                tampilkanNotifikasiPonsel("🚨 TIKET JARINGAN BARU!", "Tiket $noTiket ($pelanggan) diterbitkan. Ditugaskan ke: $teknisi.")
                            }
                        }
                    }
                }
            listeners.add(regAdmin)
        }

        if (namaSaya.isNotBlank()) {
            val regTeknisi = db.collection("laporan_jaringan")
                .whereEqualTo("ikrBertugas", namaSaya)
                .whereEqualTo("statusFinal", "OPEN")
                .addSnapshotListener { snaps, _ ->
                    if (snaps == null) return@addSnapshotListener
                    for (dc in snaps.documentChanges) {
                        if (dc.type == DocumentChange.Type.ADDED) {
                            val waktuBuat = dc.document.getLong("waktuBuat") ?: 0L
                            if (waktuBuat > waktuMulaiRadar) {
                                val noTiket = dc.document.getString("noTiket") ?: "-"
                                val pelanggan = dc.document.getString("namaPelanggan") ?: "-"
                                val sla = dc.document.getString("slaWaktu") ?: "2 Jam"
                                val kendala = dc.document.getString("keteranganKendala") ?: "-"
                                tampilkanNotifikasiPonsel("🛠️ TUGAS TIKET BARU ($sla)!", "Anda ditugaskan ke $pelanggan [$noTiket]. Kendala: $kendala")
                            }
                        }
                    }
                }
            listeners.add(regTeknisi)
        }
    }

    private fun tampilkanNotifikasiPonsel(judul: String, pesan: String) {
        val intentKeAplikasi = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intentKeAplikasi, PendingIntent.FLAG_IMMUTABLE)
        val suaraDefault = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(judul)
            .setContentText(pesan)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(suaraDefault)
            .setVibrate(longArrayOf(0, 400, 200, 400))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(System.currentTimeMillis().toInt(), builder.build())
    }

    private fun buatChannelNotifikasi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(CHANNEL_ID, "NNI Realtime Popup", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Channel notifikasi instan banner melayang NNI"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setSound(ringtoneUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        listeners.forEach { it.remove() }
        handlerAlarm.removeCallbacks(runnableAlarmAbsen)
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
}