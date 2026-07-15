@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST", "OPT_IN_USAGE")

package com.example.nabawiproject

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 🟢 FUNGSI LOKAL AGAR KEBAL ERROR AMBIGU KAMERA
private fun buatUriKameraLokal(context: android.content.Context): Pair<android.net.Uri, File> {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.cacheDir
    val file = File.createTempFile("CUTI_${timeStamp}_", ".jpg", storageDir)
    val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    return Pair(uri, file)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanFormIzinSakit(namaKaryawanTerlogin: String, kembaliKeDashboard: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val coroutineScope = rememberCoroutineScope()

    var jenisIzinTerpilih by remember { mutableStateOf("Sakit") }
    var durasiHari by remember { mutableStateOf("") }
    var keterangan by remember { mutableStateOf("") }
    var base64SuratDokter by remember { mutableStateOf<String?>(null) }
    var isMemproses by remember { mutableStateOf(false) }

    var fileFotoPathTemp by rememberSaveable { mutableStateOf("") }

    BackHandler { kembaliKeDashboard() }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sukses ->
        if (sukses && fileFotoPathTemp.isNotEmpty()) {
            val fileAman = File(fileFotoPathTemp)
            isMemproses = true

            // 🟢 FIX: Menggunakan nama fungsi baru
            pasangWatermarkGeotag(
                context = context,
                fileFoto = fileAman,
                namaPegawai = namaKaryawanTerlogin,
                onSelesai = { bmpHD: Bitmap? ->
                    if (bmpHD != null) {
                        coroutineScope.launch(Dispatchers.IO) {
                            val baos = ByteArrayOutputStream()
                            bmpHD.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                            val base64Str = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT).replace("\n", "")
                            withContext(Dispatchers.Main) {
                                base64SuratDokter = base64Str
                                isMemproses = false
                            }
                        }
                    } else {
                        Toast.makeText(context, "Gagal memproses foto", Toast.LENGTH_SHORT).show()
                        isMemproses = false
                    }
                }
            )
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("PENGAJUAN IZIN & SAKIT", fontWeight = FontWeight.Bold, fontSize = 14.sp) }, navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }) }) { pv ->
        Column(modifier = Modifier.fillMaxSize().padding(pv).padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val daftarOpsiIzin = listOf("Sakit", "Izin Darurat")
            Card(modifier = Modifier.fillMaxWidth().border(1.dp, Color.LightGray, RoundedCornerShape(12.dp)), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Pilih Kategori:", fontWeight = FontWeight.Bold)
                    daftarOpsiIzin.forEach { opsi ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = jenisIzinTerpilih == opsi, onClick = { jenisIzinTerpilih = opsi; keterangan = "" })
                            Text(opsi)
                        }
                    }
                }
            }

            OutlinedTextField(value = durasiHari, onValueChange = { durasiHari = it }, label = { Text("Durasi (Contoh: 2 Hari)") }, modifier = Modifier.fillMaxWidth())
            if (jenisIzinTerpilih == "Izin Darurat") OutlinedTextField(value = keterangan, onValueChange = { keterangan = it }, label = { Text("Keterangan Detail") }, modifier = Modifier.fillMaxWidth())

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().border(1.dp, Color.Gray, RoundedCornerShape(12.dp))) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if(base64SuratDokter != null) "✅ DOKUMEN HD TERKUNCI" else "❌ BELUM ADA DOKUMEN", fontWeight = FontWeight.Bold, color = if(base64SuratDokter != null) Color(0xFF16A34A) else Color.Red)
                    IconButton(onClick = {
                        val (uri, file) = buatUriKameraLokal(context) // 🟢 FIX: Memanggil fungsi lokal
                        fileFotoPathTemp = file.absolutePath
                        cameraLauncher.launch(uri)
                    }) { Icon(Icons.Default.CameraAlt, null, tint = Color(0xFF0052CC)) }
                }
            }

            if (isMemproses) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            val bisaKirim = durasiHari.isNotEmpty() && base64SuratDokter != null && !isMemproses
            Button(
                enabled = bisaKirim,
                onClick = {
                    val sp = context.getSharedPreferences("NNI_STORAGE", Context.MODE_PRIVATE)
                    val idTerlogin = sp.getString("SAVED_ID", "-") ?: "-"

                    val docId = "Izin_${System.currentTimeMillis()}"
                    val b64Snap = base64SuratDokter ?: ""

                    val payloadFirestore = mapOf(
                        "idDokumen" to docId,
                        "idKaryawan" to idTerlogin,
                        "namaKaryawan" to namaKaryawanTerlogin,
                        "jenisPengajuan" to jenisIzinTerpilih,
                        "keterangan" to keterangan,
                        "detailInfo" to "$jenisIzinTerpilih ($durasiHari)",
                        "fotoBase64" to b64Snap,
                        "statusApproval" to "PENDING",
                        "statusFinal" to "Pending",
                        "kategoriModul" to "data_izin_karyawan",
                        "waktuSubmit" to System.currentTimeMillis()
                    )

                    Toast.makeText(context, "Izin Terkirim di Latar Belakang!", Toast.LENGTH_LONG).show()
                    kembaliKeDashboard()

                    coroutineScope.launch(Dispatchers.IO) {
                        simpanFirestoreBulanan(db = db, modulUtama = "data_izin_karyawan", idDokumenUnique = docId, dataPayload = payloadFirestore, onBerhasil = {
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    KirimPayloadKeServer(JSONObject().apply {
                                        put("action", "IZIN");
                                        put("data", JSONObject().apply {
                                            put("namaKaryawan", namaKaryawanTerlogin);
                                            put("jenisIzin", "$jenisIzinTerpilih ($durasiHari)");
                                            put("keterangan", keterangan);
                                            put("fotoBase64", b64Snap)
                                        })
                                    }) { _: Boolean, _: String -> }
                                } catch (_: Exception) {}
                            }
                        }, onGagal = { })
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)), modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("KIRIM PENGAJUAN", color = Color.White, fontWeight = FontWeight.Bold) }
        }
    }
}