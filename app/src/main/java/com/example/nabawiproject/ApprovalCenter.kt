@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST")

package com.example.nabawiproject

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BerkasApproval(
    val idDokumen: String = "",
    val koleksiAsal: String = "",
    val docPath: String = "",
    val idKaryawan: String = "",
    val namaKaryawan: String = "",
    val jenisPengajuan: String = "",
    val keterangan: String = "",
    val detailInfo: String = "",
    val fotoBase64: String = "",
    val kumpulanFoto: String = "",
    val status: String = "",
    val nominal: String = "",
    val waktuSubmit: Long = 0L,
    val alasanTolak: String = ""
)

fun decodeBase64KeBitmap(base64Str: String): Bitmap? {
    return try {
        val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    } catch (e: Exception) { null }
}

fun formatWaktu(millis: Long): String {
    if (millis == 0L) return "-"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanApprovalCenter(posisiKaryawan: String, kembaliKeDashboard: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    val jabatanUpper = posisiKaryawan.uppercase()
    val isGodMode = jabatanUpper.contains("IT") || jabatanUpper.contains("DEVELOPMENT")
    val isAdmin   = isGodMode || jabatanUpper.contains("ADMIN")
    val isPM      = isGodMode || jabatanUpper.contains("PM") || jabatanUpper.contains("CEO") || jabatanUpper.contains("MANAGER")

    // 🟢 FIX: Gunakan mutableIntStateOf untuk Int
    var selectedTab by remember { mutableIntStateOf(0) }
    var kataKunciCariKategori by remember { mutableStateOf("Kasbon") }
    var searchExpanded by remember { mutableStateOf(false) }

    var listBerkasPending by remember { mutableStateOf<List<BerkasApproval>>(emptyList()) }
    var listBerkasHistori by remember { mutableStateOf<List<BerkasApproval>>(emptyList()) }
    var berkasTerpilih by remember { mutableStateOf<BerkasApproval?>(null) }
    var fotoZoomFullscreen by remember { mutableStateOf<Bitmap?>(null) }

    var showRejectDialog by remember { mutableStateOf(false) }
    var alasanTolak by remember { mutableStateOf("") }
    val opsiTolak = listOf("Foto bukti tidak jelas", "Dokumen tidak lengkap", "Nominal tidak sesuai", "Lokasi/GPS tidak valid", "Lainnya")
    var dropAlasan by remember { mutableStateOf(false) }

    fun fetchBerkas(kategori: String) {
        val folderTarget = when (kategori) {
            "Kasbon" -> "kasbon"
            "Cuti" -> "cuti"
            "Reimbursement" -> "reimbursement"
            "Izin/Sakit" -> "data_izin_karyawan"
            else -> "kasbon"
        }

        db.collectionGroup("records")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val tempPending = mutableListOf<BerkasApproval>()
                    val tempHistori = mutableListOf<BerkasApproval>()

                    snapshot.documents.forEach { doc ->
                        val pathDoc = doc.reference.path
                        val isCocokKamar = pathDoc.startsWith("$folderTarget/") || pathDoc.contains("/$folderTarget/")

                        if (isCocokKamar) {
                            val rawStatus = doc.getString("statusFinal") ?: doc.getString("statusApproval") ?: "PENDING"
                            val statusClean = rawStatus.uppercase()

                            val berkas = BerkasApproval(
                                idDokumen = doc.getString("idKasbon") ?: doc.getString("idDokumen") ?: doc.id,
                                koleksiAsal = folderTarget,
                                docPath = pathDoc,
                                idKaryawan = doc.getString("idKaryawan") ?: "",
                                namaKaryawan = doc.getString("namaKaryawan") ?: "-",
                                jenisPengajuan = kategori,
                                keterangan = doc.getString("keterangan") ?: doc.getString("alasan") ?: doc.getString("jenisIzin") ?: "-",
                                detailInfo = doc.getString("detailInfo") ?: "",
                                fotoBase64 = doc.getString("fotoBase64") ?: doc.getString("fotoBuktiBase64") ?: "",
                                kumpulanFoto = doc.getString("kumpulanFoto") ?: "",
                                status = statusClean,
                                nominal = doc.getLong("nominal")?.toString() ?: doc.getString("nominal") ?: "",
                                waktuSubmit = doc.getLong("waktuSubmit") ?: 0L,
                                alasanTolak = doc.getString("alasanTolak") ?: ""
                            )

                            if (statusClean == "PENDING" || statusClean == "MENUNGGU PM") tempPending.add(berkas)
                            else if (statusClean == "APPROVED" || statusClean == "REJECTED" || statusClean == "DISETUJUI") tempHistori.add(berkas)
                        }
                    }
                    listBerkasPending = tempPending.sortedByDescending { it.waktuSubmit }
                    listBerkasHistori = tempHistori.sortedByDescending { it.waktuSubmit }
                }
            }
    }

    LaunchedEffect(kataKunciCariKategori) { fetchBerkas(kataKunciCariKategori) }

    if (fotoZoomFullscreen != null) {
        Dialog(onDismissRequest = { fotoZoomFullscreen = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black).clickable { fotoZoomFullscreen = null }, contentAlignment = Alignment.Center) {
                Image(bitmap = fotoZoomFullscreen!!.asImageBitmap(), contentDescription = "Zoom Bukti HD", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                IconButton(onClick = { fotoZoomFullscreen = null }, modifier = Modifier.align(Alignment.TopEnd).padding(24.dp).background(Color.White.copy(alpha = 0.25f), CircleShape)) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                }
            }
        }
    }

    if (showRejectDialog && berkasTerpilih != null) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Tolak Pengajuan", color = Color.Red, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Pilih alasan penolakan:", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    ExposedDropdownMenuBox(expanded = dropAlasan, onExpandedChange = { dropAlasan = !dropAlasan }) {
                        OutlinedTextField(value = alasanTolak, onValueChange = {}, readOnly = true, label = { Text("Alasan Tolak") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropAlasan) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                        ExposedDropdownMenu(expanded = dropAlasan, onDismissRequest = { dropAlasan = false }) {
                            opsiTolak.forEach { a -> DropdownMenuItem(text = { Text(a) }, onClick = { alasanTolak = a; dropAlasan = false }) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = alasanTolak.isNotEmpty(),
                    onClick = {
                        val berkasTolak = berkasTerpilih!!
                        val updateTolak = mapOf("statusFinal" to "REJECTED", "statusApproval" to "REJECTED", "alasanTolak" to alasanTolak)

                        Toast.makeText(context, "Membatalkan di latar belakang...", Toast.LENGTH_SHORT).show()
                        showRejectDialog = false
                        berkasTerpilih = null

                        scope.launch(Dispatchers.IO) {
                            // 🟢 FIX: Deklarasikan 'it' menjadi eksplisit ' _ -> '
                            db.document(berkasTolak.docPath).update(updateTolak).addOnSuccessListener { _ ->
                                scope.launch(Dispatchers.IO) {
                                    val jsonTolak = JSONObject().apply {
                                        put("action", "TOLAK_PENGAJUAN")
                                        put("data", JSONObject().apply {
                                            put("modul", berkasTolak.jenisPengajuan)
                                            put("idDokumen", berkasTolak.idDokumen)
                                            put("alasanTolak", alasanTolak)
                                            put("penolak", posisiKaryawan)
                                        })
                                    }
                                    // 🟢 FIX: Gunakan parameter lambda eksplisit
                                    try { KirimPayloadKeServer(jsonTolak) { sukses, respon -> } } catch (_: Exception) {}
                                }
                            }
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) { Text("Kunci Penolakan") }
            },
            dismissButton = { TextButton(onClick = { showRejectDialog = false }) { Text("Batal") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("APPROVAL CENTER & REVIEW ${if(isGodMode) "(GOD MODE)" else ""}", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0052CC), titleContentColor = Color.White)
            )
        }
    ) { pv ->
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).padding(pv)) {
            TabRow(selectedTabIndex = selectedTab, containerColor = Color.White) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0; berkasTerpilih = null }, text = { Text("Antrean Baru", fontSize = 12.sp, fontWeight = FontWeight.Bold) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1; berkasTerpilih = null }, text = { Text("Log Histori", fontSize = 12.sp, fontWeight = FontWeight.Bold) })
            }

            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                ExposedDropdownMenuBox(expanded = searchExpanded, onExpandedChange = { searchExpanded = !searchExpanded }) {
                    OutlinedTextField(value = kataKunciCariKategori, onValueChange = {}, readOnly = true, label = { Text("🔍 Filter Antrean Berkas") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = searchExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = searchExpanded, onDismissRequest = { searchExpanded = false }) {
                        listOf("Kasbon", "Cuti", "Reimbursement", "Izin/Sakit").forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { kataKunciCariKategori = cat; searchExpanded = false; berkasTerpilih = null })
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                val listAktif = if (selectedTab == 0) listBerkasPending else listBerkasHistori

                if (listAktif.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) { Text(if (selectedTab == 0) "Hore! Tidak ada antrean." else "Belum ada histori.", color = Color.Gray) }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxHeight()) {
                        items(listAktif) { berkas ->
                            val isTerpilih = berkasTerpilih?.idDokumen == berkas.idDokumen

                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().border(1.dp, if(isTerpilih) Color(0xFF0052CC) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp)).clickable { berkasTerpilih = if(isTerpilih) null else berkas }) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Pemohon: ${berkas.namaKaryawan}", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                            Text(formatWaktu(berkas.waktuSubmit), fontSize = 11.sp, color = Color.Gray)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(berkas.keterangan, fontSize = 13.sp)
                                            if (berkas.nominal.isNotEmpty()) Text("Nominal: Rp ${berkas.nominal}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                                        }

                                        if (selectedTab == 1 && isGodMode) {
                                            IconButton(
                                                onClick = {
                                                    // 🟢 FIX: Deklarasikan 'it' menjadi eksplisit ' _ -> '
                                                    db.document(berkas.docPath).delete().addOnSuccessListener { _ ->
                                                        scope.launch(Dispatchers.IO) {
                                                            val jsonDelete = JSONObject().apply {
                                                                put("action", "DELETE_LOG")
                                                                put("data", JSONObject().apply { put("koleksiAsal", berkas.koleksiAsal); put("idDokumen", berkas.idDokumen) })
                                                            }
                                                            // 🟢 FIX: Gunakan parameter lambda eksplisit
                                                            try { KirimPayloadKeServer(jsonDelete) { sukses, respon -> } } catch (_: Exception) {}
                                                        }
                                                        Toast.makeText(context, "Log Dihapus!", Toast.LENGTH_SHORT).show()
                                                    }
                                                }, modifier = Modifier.size(30.dp)
                                            ) { Icon(Icons.Default.Delete, "Hapus", tint = Color.Red) }
                                        }
                                    }

                                    val bgStatus = when(berkas.status) { "PENDING" -> Color(0xFFFEF9C3); "MENUNGGU PM" -> Color(0xFFDBEAFE); "APPROVED" -> Color(0xFFDCFCE7); else -> Color(0xFFFEE2E2) }
                                    val textStatus = when(berkas.status) { "PENDING" -> Color(0xFFB45309); "MENUNGGU PM" -> Color(0xFF1D4ED8); "APPROVED" -> Color(0xFF15803D); else -> Color(0xFFB91C1C) }

                                    Surface(color = bgStatus, shape = RoundedCornerShape(4.dp), modifier = Modifier.padding(top=8.dp)) {
                                        Text("Status: ${berkas.status}", fontSize = 11.sp, modifier = Modifier.padding(6.dp), color = textStatus, fontWeight = FontWeight.Bold)
                                    }

                                    if (isTerpilih) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                                        if (berkas.detailInfo.isNotEmpty()) {
                                            Text("Data Spesifikasi Teknis:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0052CC))
                                            Text(berkas.detailInfo, fontSize = 12.sp, color = Color.DarkGray, modifier = Modifier.padding(bottom = 10.dp))
                                        }

                                        Text("🖼️ Bukti Terlampir (Klik Zoom HD):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Spacer(modifier = Modifier.height(4.dp))

                                        val fotoList = mutableListOf<Pair<String, Bitmap?>>()
                                        var isErrorParsing = false
                                        if (berkas.kumpulanFoto.isNotEmpty()) {
                                            try {
                                                val arrayFoto = JSONArray(berkas.kumpulanFoto)
                                                for (i in 0 until arrayFoto.length()) {
                                                    val objFoto = arrayFoto.getJSONObject(i)
                                                    fotoList.add(Pair(objFoto.getString("nama_foto"), decodeBase64KeBitmap(objFoto.getString("base64"))))
                                                }
                                            } catch(e: Exception) { isErrorParsing = true }
                                        }

                                        if (isErrorParsing) Text("Gagal memuat struktur foto.", color = Color.Red, fontSize = 11.sp)
                                        else if (fotoList.isNotEmpty()) {
                                            fotoList.forEach { (namaFoto, bmp) ->
                                                Text("👉 $namaFoto:", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = Modifier.padding(top=6.dp))
                                                if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black).clickable { fotoZoomFullscreen = bmp })
                                            }
                                        } else if (berkas.fotoBase64.isNotEmpty()) {
                                            val bmp = decodeBase64KeBitmap(berkas.fotoBase64)
                                            if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black).clickable { fotoZoomFullscreen = bmp })
                                        } else {
                                            Box(modifier = Modifier.fillMaxWidth().height(70.dp).background(Color.LightGray, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text("Tidak ada foto", fontSize = 12.sp) }
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        if (selectedTab == 0) {
                                            val eksekusiStatus: (String) -> Unit = { stBaru ->
                                                Toast.makeText(context, "Memproses $stBaru di Latar Belakang...", Toast.LENGTH_SHORT).show()
                                                berkasTerpilih = null

                                                scope.launch(Dispatchers.IO) {
                                                    val updateMap = mapOf("statusFinal" to stBaru, "statusApproval" to stBaru)
                                                    // 🟢 FIX: Deklarasikan 'it' menjadi eksplisit ' _ -> '
                                                    db.document(berkas.docPath).update(updateMap).addOnSuccessListener { _ ->
                                                        if (stBaru == "APPROVED" || stBaru == "DISETUJUI") {
                                                            scope.launch(Dispatchers.IO) {
                                                                try {
                                                                    val payloadAccServer = JSONObject().apply {
                                                                        put("action", "ACC_PENGAJUAN_FINAL")
                                                                        put("data", JSONObject().apply {
                                                                            put("modul", berkas.jenisPengajuan)
                                                                            put("idDokumen", berkas.idDokumen)
                                                                            put("namaKaryawan", berkas.namaKaryawan)
                                                                            put("penyetuju", posisiKaryawan)
                                                                        })
                                                                    }
                                                                    // 🟢 FIX: Gunakan parameter lambda eksplisit
                                                                    KirimPayloadKeServer(payloadAccServer) { sukses, respon -> }
                                                                } catch (_: Exception) {}
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (berkas.status == "PENDING") {
                                                if (isGodMode) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Button(onClick = { eksekusiStatus("APPROVED") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), modifier = Modifier.fillMaxWidth()) {
                                                            Icon(Icons.Default.FlashOn, null); Spacer(Modifier.width(6.dp))
                                                            Text("⚡ ACC DEWA (Langsung Setujui)")
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            Button(onClick = { eksekusiStatus("MENUNGGU PM") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC)), modifier = Modifier.weight(1f)) { Text("➡️ Teruskan ke PM") }
                                                            Button(onClick = { showRejectDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)), modifier = Modifier.weight(1f)) { Text("❌ Tolak") }
                                                        }
                                                    }
                                                } else if (isAdmin) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Button(onClick = { eksekusiStatus("MENUNGGU PM") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC)), modifier = Modifier.weight(1f)) { Text("Submit ke PM") }
                                                        Button(onClick = { showRejectDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)), modifier = Modifier.weight(1f)) { Text("Tolak") }
                                                    }
                                                }
                                            }
                                            else if (berkas.status == "MENUNGGU PM") {
                                                if (isGodMode || isPM) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Button(onClick = { eksekusiStatus("APPROVED") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), modifier = Modifier.weight(1f)) { Text("✅ ACC / Setujui") }
                                                        Button(onClick = { showRejectDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)), modifier = Modifier.weight(1f)) { Text("❌ Tolak") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}