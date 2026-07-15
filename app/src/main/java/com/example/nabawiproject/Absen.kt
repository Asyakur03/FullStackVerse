@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UnusedMaterial3ScaffoldPaddingParameter")

package com.example.nabawiproject

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.location.Location
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// 🟢 FUNGSI LOKAL UNTUK MENGHINDARI BENTROK (AMBIGUITY) DENGAN FILE DUPLIKAT DI PROJECT
private fun buatUriKameraLokal(context: android.content.Context): Pair<android.net.Uri, File> {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.cacheDir
    val file = File.createTempFile("ABSEN_${timeStamp}_", ".jpg", storageDir)
    val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    return Pair(uri, file)
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanAbsenCloudBypass(
    idKaryawanTerlogin: String, namaKaryawanTerlogin: String, tipeAbsen: String,
    onAbsenSuksesComplete: () -> Unit, kembaliKeDashboard: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val fusedLocClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val coroutineScope = rememberCoroutineScope()

    var bitmapFoto by remember { mutableStateOf<Bitmap?>(null) }
    var isMemprosesWatermark by remember { mutableStateOf(false) }
    var terdeteksiFakeGps by remember { mutableStateOf(false) }
    var dialogTerlambatMuncul by remember { mutableStateOf(false) }
    var statusKedisiplinan by remember { mutableStateOf("Tepat Waktu") }
    var fileFotoPathTemp by rememberSaveable { mutableStateOf("") }

    val tglHariIni = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()) }
    val jamSekarang = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()) }
    val kodeTanggalId = remember { SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date()) }

    LaunchedEffect(Unit) {
        fusedLocClient.lastLocation.addOnSuccessListener { loc: Location? ->
            if (loc != null) terdeteksiFakeGps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) loc.isMock else loc.isFromMockProvider
        }
        val cal = Calendar.getInstance()
        val totalMenitSekarang = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (tipeAbsen == "MASUK") {
            if (totalMenitSekarang > 9 * 60) { statusKedisiplinan = "TERLAMBAT"; dialogTerlambatMuncul = true } else statusKedisiplinan = "TEPAT WAKTU"
        } else statusKedisiplinan = "PULANG NORMAL"
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sukses ->
        if (sukses && fileFotoPathTemp.isNotEmpty()) {
            val fileAman = File(fileFotoPathTemp)
            isMemprosesWatermark = true

            // 🟢 PERBAIKAN: Memanggil nama fungsi baru "pasangWatermarkGeotag"
            pasangWatermarkGeotag(
                context = context,
                fileFoto = fileAman,
                namaPegawai = namaKaryawanTerlogin,
                onSelesai = { bmpDenganWatermark: Bitmap? ->
                    if (bmpDenganWatermark != null) {
                        bitmapFoto = bmpDenganWatermark
                    } else {
                        Toast.makeText(context, "Gagal memproses foto", Toast.LENGTH_SHORT).show()
                    }
                    isMemprosesWatermark = false
                }
            )
        }
    }

    BackHandler { kembaliKeDashboard() }

    if (terdeteksiFakeGps) {
        AlertDialog(onDismissRequest = { }, confirmButton = { Button(onClick = kembaliKeDashboard, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))) { Text("Keluar & Matikan Fake GPS") } }, title = { Text("FAKE GPS TERDETEKSI", color = Color.Red) }, text = { Text("Akses ditutup.") })
    }

    Scaffold(topBar = { TopAppBar(title = { Text("PORTAL ABSENSI DIGITAL", fontWeight = FontWeight.Black, fontSize = 14.sp) }, navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0052CC), titleContentColor = Color.White)) }) { pv ->
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC)).padding(pv).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(4.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Pegawai: $namaKaryawanTerlogin\nStatus: $statusKedisiplinan", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                }
            }

            if (isMemprosesWatermark) {
                CircularProgressIndicator(color = Color(0xFF0052CC), strokeWidth = 3.dp)
                Text("Membakar Watermark HD...", color = Color.Gray, fontSize = 12.sp)
            } else if (bitmapFoto == null) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Button(
                            enabled = !terdeteksiFakeGps,
                            onClick = {
                                val (uri, file) = buatUriKameraLokal(context) // 🟢 PERBAIKAN: Pakai fungsi lokal
                                fileFotoPathTemp = file.absolutePath
                                cameraLauncher.launch(uri)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)), modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text("AKTIFKAN KAMERA HD", fontWeight = FontWeight.Bold) }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(24.dp)).border(3.dp, Color(0xFF10B981), RoundedCornerShape(24.dp))) {
                    Image(bitmap = bitmapFoto!!.asImageBitmap(), contentDescription = "Preview", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { val (uri, file) = buatUriKameraLokal(context); fileFotoPathTemp = file.absolutePath; cameraLauncher.launch(uri) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.1f)), modifier = Modifier.weight(1f).height(52.dp)) { Text("Ulang", color = Color(0xFFDC2626)) }

                    Button(
                        onClick = {
                            val bmpSnap = bitmapFoto!!
                            Toast.makeText(context, "Absen $tipeAbsen Terekam Kilat!", Toast.LENGTH_SHORT).show()
                            onAbsenSuksesComplete()

                            coroutineScope.launch(Dispatchers.IO) {
                                val baos = ByteArrayOutputStream(); bmpSnap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                                val base64String = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT).replace("\n", "")
                                val idAbsenHarian = "ABS_${idKaryawanTerlogin}_$kodeTanggalId"
                                val docRef = db.collection("rekap_absen").document(idAbsenHarian)

                                val payloadFirestore = if (tipeAbsen == "MASUK") {
                                    hashMapOf("idAbsen" to idAbsenHarian, "idKaryawan" to idKaryawanTerlogin, "namaKaryawan" to namaKaryawanTerlogin, "tanggal" to tglHariIni, "jamMasuk" to jamSekarang, "statusMasuk" to statusKedisiplinan, "fotoMasuk" to base64String, "jamPulang" to "-", "statusPulang" to "BELUM ABSEN", "waktuSubmit" to System.currentTimeMillis())
                                } else {
                                    hashMapOf("jamPulang" to jamSekarang, "statusPulang" to "SELESAI BEKERJA", "fotoPulang" to base64String)
                                }

                                if (tipeAbsen == "MASUK") docRef.set(payloadFirestore) else docRef.update(payloadFirestore as Map<String, Any>)

                                try {
                                    val payloadGAS = JSONObject().apply {
                                        put("action", "ABSENSI_NNI")
                                        put("sub_modul", tipeAbsen)
                                        put("data", JSONObject().apply {
                                            put("idAbsen", idAbsenHarian)
                                            put("idKaryawan", idKaryawanTerlogin)
                                            put("namaKaryawan", namaKaryawanTerlogin)
                                            put("statusKedisiplinan", statusKedisiplinan)
                                            put("tanggal", tglHariIni)
                                            put("jam", jamSekarang)
                                            put("foto_base64", base64String)
                                        })
                                    }
                                    KirimPayloadKeServer(payloadGAS) { _: Boolean, _: String -> }
                                } catch (_: Exception) {}
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), modifier = Modifier.weight(1.4f).height(52.dp)
                    ) { Text("SUBMIT ABSEN", color = Color.White, fontWeight = FontWeight.Black) }
                }
            }
        }
    }
}