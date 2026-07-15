@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST", "OPT_IN_USAGE")

package com.example.nabawiproject

import android.graphics.Bitmap
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 🟢 FUNGSI LOKAL UNTUK MENGHINDARI BENTROK (AMBIGUITY) DENGAN FILE DUPLIKAT DI PROJECT
private fun buatUriKameraLokal(context: android.content.Context): Pair<android.net.Uri, File> {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.cacheDir
    val file = File.createTempFile("KASBON_${timeStamp}_", ".jpg", storageDir)
    val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    return Pair(uri, file)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanPengajuanKasbon(
    idKaryawan: String, namaKaryawan: String, posisiKaryawan: String, namaTeamTerkunci: String, kembaliKeDashboard: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val coroutineScope = rememberCoroutineScope()

    var hasPendingKasbon by remember { mutableStateOf(false) }
    var isChecking by remember { mutableStateOf(true) }

    LaunchedEffect(idKaryawan) {
        db.collection("kasbon").whereEqualTo("idKaryawan", idKaryawan).whereEqualTo("statusFinal", "Pending")
            .get().addOnSuccessListener { docs -> hasPendingKasbon = !docs.isEmpty; isChecking = false }.addOnFailureListener { isChecking = false }
    }

    var teamName by remember { mutableStateOf(namaTeamTerkunci) }
    var picPemasangan by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var bankAccountNumber by remember { mutableStateOf("") }
    var nominalInput by remember { mutableStateOf("") }
    var inputRtRw by remember { mutableStateOf("") }
    var tipePengajuan by remember { mutableStateOf("Kasbon (DP 50%)") }
    var dropPengajuan by remember { mutableStateOf(false) }
    var tipePekerjaan by remember { mutableStateOf("Aktivasi / IKR") }
    var dropPekerjaan by remember { mutableStateOf(false) }
    var namaPelanggan by remember { mutableStateOf("") }
    var opmInput by remember { mutableStateOf("") }
    var speedtestInput by remember { mutableStateOf("") }
    var panjangKabel by remember { mutableStateOf("") }
    var nomorOdc by remember { mutableStateOf("") }
    var nomorOdp by remember { mutableStateOf("L1") }
    var jenisKabel by remember { mutableStateOf("24 Core") }
    var jarakTarik by remember { mutableStateOf("") }

    val fotoMap = remember { mutableStateMapOf<String, Bitmap>() }
    var currentPhotoKey by remember { mutableStateOf("") }
    var isMemprosesWatermark by remember { mutableStateOf(false) }

    var fileFotoPathTemp by rememberSaveable { mutableStateOf("") }
    var dialogPilihSumberFoto by remember { mutableStateOf(false) } // State untuk pop-up Galeri vs Kamera

    // 🟢 LAUNCHER 1: UNTUK KAMERA LANGSUNG
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sukses ->
        if (sukses && fileFotoPathTemp.isNotEmpty()) {
            val fileAman = File(fileFotoPathTemp)
            isMemprosesWatermark = true

            // 🟢 PERBAIKAN: Memanggil nama fungsi baru
            pasangWatermarkGeotag(
                context = context,
                fileFoto = fileAman,
                namaPegawai = namaKaryawan,
                onSelesai = { bmpDenganWatermark: Bitmap? ->
                    if (bmpDenganWatermark != null) {
                        fotoMap[currentPhotoKey] = bmpDenganWatermark
                    } else {
                        Toast.makeText(context, "Gagal memproses foto", Toast.LENGTH_SHORT).show()
                    }
                    isMemprosesWatermark = false
                }
            )
        }
    }

    // 🟢 LAUNCHER 2: UNTUK PILIH DARI GALERI
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            isMemprosesWatermark = true
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    // Konversi URI Galeri menjadi File sementara agar bisa diberi Watermark
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val tempFile = File.createTempFile("GALERI_", ".jpg", context.cacheDir)
                    val outputStream = tempFile.outputStream()
                    inputStream?.copyTo(outputStream)
                    inputStream?.close()
                    outputStream.close()

                    withContext(Dispatchers.Main) {
                        // 🟢 PERBAIKAN: Memanggil nama fungsi baru
                        pasangWatermarkGeotag(
                            context = context,
                            fileFoto = tempFile,
                            namaPegawai = namaKaryawan,
                            onSelesai = { bmpDenganWatermark: Bitmap? ->
                                if (bmpDenganWatermark != null) {
                                    fotoMap[currentPhotoKey] = bmpDenganWatermark
                                } else {
                                    Toast.makeText(context, "Gagal memproses foto galeri", Toast.LENGTH_SHORT).show()
                                }
                                isMemprosesWatermark = false
                            }
                        )
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        isMemprosesWatermark = false
                        Toast.makeText(context, "Error mengambil gambar dari galeri", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val fotoWajib = when (tipePekerjaan) {
        "Tiang" -> listOf("Aksesoris", "Label Tiang", "Pondasi", "Full Keseluruhan")
        "Aktivasi / IKR" -> listOf("Foto OPM", "Foto Speedtest", "Foto Pelanggan")
        "Terminasi" -> listOf("Port ODC", "ODC Terbuka & Tertutup", "OPM Keluaran ODC", "Output Power ODC", "Output Setelah Terminasi", "Output di ODP")
        "Feeder" -> listOf("Koordinat Start", "Foto Akhir", "Aksesoris", "Slag Hanger")
        else -> emptyList()
    }
    val isSemuaFotoLengkap = fotoWajib.isNotEmpty() && fotoWajib.all { fotoMap.containsKey(it) }

    // 🟢 POP-UP DIALOG PILIHAN FOTO
    if (dialogPilihSumberFoto) {
        AlertDialog(
            onDismissRequest = { dialogPilihSumberFoto = false },
            title = { Text("Sumber Lampiran", fontWeight = FontWeight.Bold) },
            text = { Text("Pilih dari mana Anda ingin mengambil foto untuk lampiran \"$currentPhotoKey\":") },
            confirmButton = {
                Button(
                    onClick = {
                        dialogPilihSumberFoto = false
                        val (uri, file) = buatUriKameraLokal(context)
                        fileFotoPathTemp = file.absolutePath
                        cameraLauncher.launch(uri)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC))
                ) {
                    Text("Kamera", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dialogPilihSumberFoto = false
                        galleryLauncher.launch("image/*") // Membuka galeri
                    }
                ) {
                    Text("Pilih dari Galeri")
                }
            }
        )
    }

    Scaffold(topBar = { TopAppBar(title = { Text("PENGAJUAN KASBON DINAMIS", fontWeight = FontWeight.Black, fontSize = 14.sp) }, navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }) }) { pv ->
        Box(modifier = Modifier.fillMaxSize().padding(pv).imePadding()) {
            if (isChecking) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator() }
            } else if (hasPendingKasbon) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AKSES SEMENTARA DITOLAK\nSelesaikan kasbon PENDING Anda.", textAlign = TextAlign.Center, color = Color.Red)
                    Button(onClick = kembaliKeDashboard, modifier = Modifier.padding(top=16.dp)) { Text("Kembali") }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {

                    Card(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp)), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("1. Identitas & Rekening", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            OutlinedTextField(value = teamName, onValueChange = { teamName = it }, label = { Text("Nama Team") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = picPemasangan, onValueChange = { picPemasangan = it }, label = { Text("PIC Pemasangan") }, modifier = Modifier.fillMaxWidth())
                            Row {
                                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank") }, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                OutlinedTextField(value = bankAccountNumber, onValueChange = { bankAccountNumber = it }, label = { Text("No Rekening") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1.5f))
                            }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp)), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("2. Detail Pekerjaan", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            ExposedDropdownMenuBox(expanded = dropPengajuan, onExpandedChange = { dropPengajuan = !dropPengajuan }) {
                                OutlinedTextField(value = tipePengajuan, onValueChange = {}, readOnly = true, label = { Text("Tipe Pengajuan") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropPengajuan) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                                ExposedDropdownMenu(expanded = dropPengajuan, onDismissRequest = { dropPengajuan = false }) { listOf("Kasbon (DP 50%)", "Pelunasan (Sisa / Full)").forEach { j -> DropdownMenuItem(text = { Text(j) }, onClick = { tipePengajuan = j; dropPengajuan = false }) } }
                            }
                            ExposedDropdownMenuBox(expanded = dropPekerjaan, onExpandedChange = { dropPekerjaan = !dropPekerjaan }) {
                                OutlinedTextField(value = tipePekerjaan, onValueChange = {}, readOnly = true, label = { Text("Tipe Pekerjaan") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropPekerjaan) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                                ExposedDropdownMenu(expanded = dropPekerjaan, onDismissRequest = { dropPekerjaan = false }) { listOf("Aktivasi / IKR", "Tiang", "Terminasi", "Feeder").forEach { j -> DropdownMenuItem(text = { Text(j) }, onClick = { tipePekerjaan = j; fotoMap.clear(); dropPekerjaan = false }) } }
                            }
                            OutlinedTextField(value = inputRtRw, onValueChange = { inputRtRw = it }, label = { Text("Lokasi RT / RW") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = nominalInput, onValueChange = { nominalInput = it }, label = { Text("Nominal Diajukan (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp)), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("3. Rincian Teknis", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            when (tipePekerjaan) {
                                "Aktivasi / IKR" -> { OutlinedTextField(value = namaPelanggan, onValueChange = { namaPelanggan = it }, label = { Text("Nama Pelanggan") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(value = opmInput, onValueChange = { opmInput = it }, label = { Text("Nilai Ukur OPM") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(value = speedtestInput, onValueChange = { speedtestInput = it }, label = { Text("Hasil Speedtest") }, modifier = Modifier.fillMaxWidth()) }
                                "Terminasi" -> { OutlinedTextField(value = panjangKabel, onValueChange = { panjangKabel = it }, label = { Text("Panjang Kabel (Meter)") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(value = nomorOdc, onValueChange = { nomorOdc = it }, label = { Text("Nomor ODC") }, modifier = Modifier.fillMaxWidth()) }
                                "Feeder" -> { OutlinedTextField(value = jarakTarik, onValueChange = { jarakTarik = it }, label = { Text("Jarak Tarik (Meter)") }, modifier = Modifier.fillMaxWidth()) }
                            }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp)), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("4. Lampiran Dokumentasi", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            fotoWajib.forEach { keyFoto ->
                                val isUploaded = fotoMap.containsKey(keyFoto)
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (isUploaded) Color(0xFFECFDF5) else Color(0xFFF1F5F9))
                                        .clickable(enabled = !isUploaded && !isMemprosesWatermark) {
                                            currentPhotoKey = keyFoto
                                            // 🟢 Buka pop-up pilihan foto
                                            dialogPilihSumberFoto = true
                                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(keyFoto, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    if (isUploaded) Icon(Icons.Default.CheckCircle, "OK", tint = Color(0xFF10B981)) else Icon(Icons.Default.CameraAlt, "Foto")
                                }
                            }
                        }
                    }

                    if (isMemprosesWatermark) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    val isSiapKirim = isSemuaFotoLengkap && picPemasangan.isNotEmpty() && inputRtRw.isNotEmpty() && nominalInput.isNotEmpty() && !isMemprosesWatermark

                    Button(
                        enabled = isSiapKirim,
                        onClick = {
                            val mapFotoOffline = fotoMap.toMap()
                            val detailPekerjaanOffline = when (tipePekerjaan) {
                                "Aktivasi / IKR" -> "Pelanggan: $namaPelanggan | OPM: $opmInput | Speed: $speedtestInput"
                                "Terminasi" -> "Pjg Kabel: $panjangKabel m | ODC: $nomorOdc | ODP: $nomorOdp"
                                "Feeder" -> "Jenis Kabel: $jenisKabel | Tarikan: $jarakTarik m"
                                else -> "Pemasangan Tiang Baru"
                            }
                            val idKasbonBaru = "KAS_${System.currentTimeMillis()}"

                            Toast.makeText(context, "Membangun PDF Invoice di latar belakang...", Toast.LENGTH_LONG).show()
                            kembaliKeDashboard()

                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    val fotoArray = JSONArray()
                                    mapFotoOffline.forEach { (namaFoto, bmpAsli) ->
                                        val baos = ByteArrayOutputStream()
                                        bmpAsli.compress(Bitmap.CompressFormat.JPEG, 75, baos)
                                        fotoArray.put(JSONObject().apply { put("nama_foto", namaFoto); put("base64", Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT).replace("\n", "")) })
                                    }

                                    val payloadFirestore = mapOf(
                                        "idKasbon" to idKasbonBaru,
                                        "idKaryawan" to idKaryawan,
                                        "namaKaryawan" to namaKaryawan,
                                        "posisiKaryawan" to posisiKaryawan,
                                        "keterangan" to "[$tipePengajuan] $tipePekerjaan - $picPemasangan",
                                        "detailInfo" to detailPekerjaanOffline,
                                        "kumpulanFoto" to fotoArray.toString(),
                                        "nominal" to (nominalInput.toLongOrNull() ?: 0L),
                                        "statusFinal" to "Pending",
                                        "statusApproval" to "PENDING",
                                        "kategoriModul" to "kasbon",
                                        "waktuSubmit" to System.currentTimeMillis()
                                    )

                                    simpanFirestoreBulanan(db = db, modulUtama = "kasbon", idDokumenUnique = idKasbonBaru, dataPayload = payloadFirestore, onBerhasil = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            try { KirimPayloadKeServer(JSONObject().apply { put("action", "pengajuan_kasbon"); put("data", JSONObject().apply { put("idKasbon", idKasbonBaru); put("idKaryawan", idKaryawan); put("namaKaryawan", namaKaryawan); put("namaTeam", teamName); put("tipePengajuan", tipePengajuan); put("tipePekerjaan", tipePekerjaan); put("picPemasangan", picPemasangan); put("rtRw", inputRtRw); put("nominal", nominalInput); put("bankName", bankName); put("bankAccount", bankAccountNumber); put("detailInfo", detailPekerjaanOffline); put("kumpulanFoto", fotoArray) }) }) { _, _ -> } } catch (_: Exception) {}
                                        }
                                    }, onGagal = { })
                                } catch (_: Exception) { }
                            }
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)), modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) { Text("KIRIM PENGAJUAN", color = Color.White, fontWeight = FontWeight.Bold) }
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }
}