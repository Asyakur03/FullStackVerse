@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST", "OPT_IN_USAGE")

package com.example.nabawiproject

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanFormReimbursement(
    idKaryawan: String, namaKaryawan: String, posisiKaryawan: String, kembaliKeDashboard: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    var kategoriTerpilih by remember { mutableStateOf("Bensin Kendaraan") }
    var dropKategori by remember { mutableStateOf(false) }
    var nominalInput by remember { mutableStateOf("") }
    var deskripsiInput by remember { mutableStateOf("") }

    var base64Nota by remember { mutableStateOf<String?>(null) }
    var isMemproses by remember { mutableStateOf(false) }

    // 🟢 AMAN: Disimpan dalam String agar tidak hilang dibunuh sistem Vivo/Xiaomi
    var fileFotoPathTemp by rememberSaveable { mutableStateOf("") }

    BackHandler { kembaliKeDashboard() }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sukses ->
        if (sukses && fileFotoPathTemp.isNotEmpty()) {
            val fileAman = File(fileFotoPathTemp)
            isMemproses = true
            prosesKameraDenganWatermark(context, fileAman, namaKaryawan) { bmpHD ->
                if (bmpHD != null) {
                    // 🟢 FIX: Menggunakan CoroutineScope pengganti GlobalScope
                    CoroutineScope(Dispatchers.IO).launch {
                        val baos = ByteArrayOutputStream()
                        bmpHD.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                        val encoded = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT).replace("\n", "")
                        withContext(Dispatchers.Main) {
                            base64Nota = encoded
                            isMemproses = false
                        }
                    }
                } else {
                    Toast.makeText(context, "Gagal memproses foto", Toast.LENGTH_SHORT).show()
                    isMemproses = false
                }
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("KLAIM REIMBURSEMENT", fontWeight = FontWeight.Black, fontSize = 14.sp) }, navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF8FAFC))) }, containerColor = Color(0xFFF8FAFC)) { pv ->
        Column(modifier = Modifier.fillMaxSize().padding(pv).padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Detail Pengeluaran", fontWeight = FontWeight.Bold, color = Color(0xFF0052CC))

                    ExposedDropdownMenuBox(expanded = dropKategori, onExpandedChange = { dropKategori = !dropKategori }) {
                        OutlinedTextField(value = kategoriTerpilih, onValueChange = {}, readOnly = true, label = { Text("Kategori Klaim") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropKategori) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                        ExposedDropdownMenu(expanded = dropKategori, onDismissRequest = { dropKategori = false }) { listOf("Bensin Kendaraan", "Tol / Parkir", "Pembelian Material Darurat", "Lain-lain").forEach { j -> DropdownMenuItem(text = { Text(j) }, onClick = { kategoriTerpilih = j; dropKategori = false }) } }
                    }

                    OutlinedTextField(value = nominalInput, onValueChange = { nominalInput = it }, label = { Text("Total Nominal (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = deskripsiInput, onValueChange = { deskripsiInput = it }, label = { Text("Tujuan Pengeluaran / Lokasi") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Bukti Nota / Struk", fontWeight = FontWeight.Bold)
                        Text(if(base64Nota != null) "✅ Terkunci (HD)" else "❌ Belum Dilampirkan", fontSize = 12.sp, color = if(base64Nota != null) Color(0xFF16A34A) else Color.Red)
                    }
                    IconButton(onClick = {
                        val (uri, file) = buatUriKameraAman(context)
                        fileFotoPathTemp = file.absolutePath
                        cameraLauncher.launch(uri)
                    }) { Icon(Icons.Default.CameraAlt, null, tint = Color(0xFF0052CC)) }
                }
            }

            if (isMemproses) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFFF59E0B))

            val bisaKirim = nominalInput.isNotEmpty() && deskripsiInput.isNotEmpty() && base64Nota != null && !isMemproses

            Button(
                enabled = bisaKirim,
                onClick = {
                    val docId = "RMB_${System.currentTimeMillis()}"
                    val b64Snap = base64Nota
                    val payload = mapOf("idDokumen" to docId, "idKaryawan" to idKaryawan, "namaKaryawan" to namaKaryawan, "kategori" to kategoriTerpilih, "nominal" to (nominalInput.toLongOrNull() ?: 0L), "deskripsi" to deskripsiInput, "fotoBase64" to (b64Snap ?: ""), "statusApproval" to "PENDING", "statusFinal" to "Pending", "kategoriModul" to "reimbursement", "waktuSubmit" to System.currentTimeMillis())

                    Toast.makeText(context, "Reimburse Terkirim di Latar Belakang!", Toast.LENGTH_LONG).show()
                    kembaliKeDashboard()

                    CoroutineScope(Dispatchers.IO).launch {
                        // Memanggil API helper yang ada di project Anda
                        simpanFirestoreBulanan(db = db, modulUtama = "reimbursement", idDokumenUnique = docId, dataPayload = payload,
                            onBerhasil = {
                                CoroutineScope(Dispatchers.IO).launch {
                                    try {
                                        KirimPayloadKeServer(JSONObject().apply { put("action", "REIMBURSEMENT"); put("data", JSONObject().apply { put("idDokumen", docId); put("namaKaryawan", namaKaryawan); put("kategori", kategoriTerpilih); put("nominal", nominalInput); put("deskripsi", deskripsiInput); put("foto_base64", b64Snap) }) }) { _, _ -> }
                                    } catch (_: Exception) {}
                                }
                            }, onGagal = { }
                        )
                    }
                }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
            ) {
                Icon(Icons.Default.Send, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                Text("KIRIM KLAIM", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

// ==============================================
// FUNGSI HELPER KAMERA (Tambahan untuk Fix Error)
// ===============================================
fun buatUriKameraAman(context: Context): Pair<Uri, File> {
    val imagePath = File(context.cacheDir, "images")
    imagePath.mkdirs()
    val file = File(imagePath, "temp_img_${System.currentTimeMillis()}.jpg")
    // Pastikan "${context.packageName}.provider" sesuai dengan FileProvider di AndroidManifest.xml Anda
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    return Pair(uri, file)
}

fun prosesKameraDenganWatermark(context: Context, file: File, namaKaryawan: String, onResult: (Bitmap?) -> Unit) {
    try {
        val options = BitmapFactory.Options()
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
        // Di sini Anda bisa menambahkan logika Draw Text (Canvas) untuk Watermark jika diperlukan
        onResult(bitmap)
    } catch (e: Exception) {
        e.printStackTrace()
        onResult(null)
    }
}