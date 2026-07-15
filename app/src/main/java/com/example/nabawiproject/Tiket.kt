@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UnusedMaterial3ScaffoldPaddingParameter")

package com.example.nabawiproject

import android.graphics.Bitmap
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class ModelDataTiket(
    val docId: String = "", val noTiket: String = "", val csArea: String = "", val namaPelanggan: String = "",
    val idPelanggan: String = "", val noHp: String = "", val rtRw: String = "", val keteranganKendala: String = "",
    val slaWaktu: String = "", val statusFinal: String = "", val ikrBertugas: String = "",
    var asetDiminta: String = ""
)

data class ModelMasterAset(val namaAsset: String, val stok: Int)

data class ModelAsetDitutup(
    val namaAsset: String,
    var statusPenggunaan: String = "Dipasang",
    var base64FotoBukti: String? = null
)

@Composable
fun HalamanLaporanJaringan(namaKaryawanTerlogin: String, idKaryawan: String, posisiKaryawan: String, kembaliKeDashboard: () -> Unit) {
    var halamanAktif by remember { mutableStateOf("MENU_UTAMA") }
    var tiketTerpilih by remember { mutableStateOf<ModelDataTiket?>(null) }

    val bisaBuatTiket = posisiKaryawan.contains("Admin", ignoreCase = true) ||
            posisiKaryawan.contains("CS", ignoreCase = true) ||
            posisiKaryawan.contains("Teknisi", ignoreCase = true) ||
            posisiKaryawan.contains("IT Development", ignoreCase = true)

    BackHandler { if (halamanAktif == "MENU_UTAMA") kembaliKeDashboard() else halamanAktif = "MENU_UTAMA" }

    when (halamanAktif) {
        "MENU_UTAMA" -> TampilanMenuPilihanTiket(bisaBuatTiket, { halamanAktif = "BUAT_TIKET" }, { halamanAktif = "LIST_PROSES" }, { halamanAktif = "LIST_RIWAYAT" }, kembaliKeDashboard)
        "BUAT_TIKET" -> TampilanBuatTiket(kembali = { halamanAktif = "MENU_UTAMA" })
        "LIST_PROSES" -> TampilanDaftarTiket("OPEN", posisiKaryawan, onPilihTiket = { tiket -> tiketTerpilih = tiket; halamanAktif = "CLOSE_TIKET" }, kembali = { halamanAktif = "MENU_UTAMA" })
        "LIST_RIWAYAT" -> TampilanDaftarTiket("CLOSED", posisiKaryawan, onPilihTiket = { }, kembali = { halamanAktif = "MENU_UTAMA" })
        "CLOSE_TIKET" -> TampilanTutupTiket(tiketTerpilih!!, namaKaryawanTerlogin, kembali = { halamanAktif = "LIST_PROSES" })
    }
}

@Composable
fun TampilanMenuPilihanTiket(bisaBuatTiket: Boolean, keBuatTiket: () -> Unit, keListProses: () -> Unit, keListRiwayat: () -> Unit, kembaliKeDashboard: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).systemBarsPadding().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("WORKFLOW TIKET JARINGAN NNI", color = Color(0xFF0F172A), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text("Pilih modul operasional yang ingin diakses", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 24.dp))

            if (!bisaBuatTiket) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                    Text("🔒 VIEW ONLY MODE: Pembuatan tiket hanya diizinkan untuk divisi Admin, CS, Teknisi, atau IT Development.", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(100.dp).padding(bottom = 16.dp).clickable { if(bisaBuatTiket) keBuatTiket() }.border(1.dp, if(bisaBuatTiket) Color(0xFF0052CC) else Color.LightGray, RoundedCornerShape(16.dp))) {
                Row(modifier = Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AddCircle, null, tint = if(bisaBuatTiket) Color(0xFF0052CC) else Color.Gray, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column { Text("BUAT TIKET BARU", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if(bisaBuatTiket) Color(0xFF0F172A) else Color.Gray); Text("Input data awal gangguan pelanggan", fontSize = 12.sp, color = Color.Gray) }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(100.dp).padding(bottom = 16.dp).clickable { keListProses() }.border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(16.dp))) {
                Row(modifier = Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Build, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column { Text("TIKET ON-PROGRESS", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0F172A)); Text("Eksekusi, Rekues Material & Tutup Tiket", fontSize = 12.sp, color = Color.Gray) }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(100.dp).padding(bottom = 24.dp).clickable { keListRiwayat() }.border(1.dp, Color(0xFF10B981), RoundedCornerShape(16.dp))) {
                Row(modifier = Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF10B981), modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column { Text("RIWAYAT TIKET CLOSED", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0F172A)); Text("Data sukses tersimpan di Cloud & Sheet", fontSize = 12.sp, color = Color.Gray) }
                }
            }
            TextButton(onClick = kembaliKeDashboard) { Text("Kembali to Dashboard", color = Color(0xFF64748B)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TampilanBuatTiket(kembali: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    var noTiketOtomatis by remember { mutableStateOf("Memuat...") }
    var csAreaVst by remember { mutableStateOf("") }
    var namaPelangganVst by remember { mutableStateOf("") }
    var idPelangganVst by remember { mutableStateOf("") }
    var noHpPelangganVst by remember { mutableStateOf("") }
    var rtVst by remember { mutableStateOf("") }
    var rwVst by remember { mutableStateOf("") }
    var keteranganKendalaVst by remember { mutableStateOf("") }
    var slaWaktuVst by remember { mutableStateOf("") }

    var ikrBertugasVst by remember { mutableStateOf("") }
    var dropdownTeknisiExpanded by remember { mutableStateOf(false) }
    val daftarTeknisiRegistered = remember { mutableStateListOf<String>() }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val bulanRomawi = arrayOf("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
        val cal = Calendar.getInstance()
        val bln = cal.get(Calendar.MONTH) + 1
        val thn = SimpleDateFormat("yy", Locale.getDefault()).format(cal.time)

        db.collection("laporan_jaringan").get().addOnSuccessListener { snapshot ->
            var maxAngka = 0
            for (doc in snapshot.documents) {
                val no = doc.getString("noTiket") ?: ""
                val angkaDepan = no.substringBefore("/").toIntOrNull() ?: 0
                if (angkaDepan > maxAngka) { maxAngka = angkaDepan }
            }
            val nextAngka = maxAngka + 1
            noTiketOtomatis = String.format(Locale.getDefault(), "%05d", nextAngka) + "/${bulanRomawi[bln]}/NOC-NBW/$thn"
        }.addOnFailureListener {
            noTiketOtomatis = "00001/${bulanRomawi[bln]}/NOC-NBW/$thn"
        }

        db.collection("users").get().addOnSuccessListener { snapshot ->
            daftarTeknisiRegistered.clear()
            for (doc in snapshot.documents) {
                val nama = doc.getString("nama")
                if (!nama.isNullOrEmpty()) { daftarTeknisiRegistered.add(nama) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).systemBarsPadding().imePadding(), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("FORM PEMBUATAN TIKET BARU", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0F172A))
            Spacer(modifier = Modifier.height(16.dp))

            val tc = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF0F172A), unfocusedTextColor = Color(0xFF0F172A), disabledTextColor = Color(0xFF0052CC), disabledBorderColor = Color(0xFF0052CC))

            OutlinedTextField(value = noTiketOtomatis, onValueChange = {}, label = { Text("No Tiket (Auto Generate)") }, enabled = false, shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
            OutlinedTextField(value = csAreaVst, onValueChange = { csAreaVst = it }, label = { Text("CS Area") }, shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
            OutlinedTextField(value = namaPelangganVst, onValueChange = { namaPelangganVst = it }, label = { Text("Nama Pelanggan") }, shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
            OutlinedTextField(value = idPelangganVst, onValueChange = { idPelangganVst = it }, label = { Text("ID Pelanggan") }, shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
            OutlinedTextField(value = noHpPelangganVst, onValueChange = { noHpPelangganVst = it }, label = { Text("No HP Pelanggan") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) { OutlinedTextField(value = rtVst, onValueChange = { rtVst = it }, label = { Text("RT") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), colors = tc) }
                Box(modifier = Modifier.weight(1f)) { OutlinedTextField(value = rwVst, onValueChange = { rwVst = it }, label = { Text("RW") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), colors = tc) }
            }
            OutlinedTextField(value = keteranganKendalaVst, onValueChange = { keteranganKendalaVst = it }, label = { Text("Keterangan Masalah / Kendala") }, shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp))
            OutlinedTextField(value = slaWaktuVst, onValueChange = { slaWaktuVst = it }, label = { Text("Waktu SLA Pengerjaan (Manual)") }, shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))

            ExposedDropdownMenuBox(expanded = dropdownTeknisiExpanded, onExpandedChange = { dropdownTeknisiExpanded = !dropdownTeknisiExpanded }) {
                OutlinedTextField(
                    value = ikrBertugasVst, onValueChange = {}, readOnly = true,
                    label = { Text("IKR Bertugas (Pilih Teknisi Resmi)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownTeknisiExpanded) },
                    shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.menuAnchor().fillMaxWidth().padding(bottom = 16.dp)
                )
                ExposedDropdownMenu(expanded = dropdownTeknisiExpanded, onDismissRequest = { dropdownTeknisiExpanded = false }) {
                    daftarTeknisiRegistered.forEach { namaTeknisi ->
                        DropdownMenuItem(text = { Text(namaTeknisi) }, onClick = { ikrBertugasVst = namaTeknisi; dropdownTeknisiExpanded = false })
                    }
                }
            }

            if (loading) CircularProgressIndicator(color = Color(0xFF0052CC))

            val bisaSubmit = !noTiketOtomatis.contains("Memuat") && namaPelangganVst.isNotEmpty() && ikrBertugasVst.isNotEmpty()

            Button(
                onClick = {
                    if (!bisaSubmit) return@Button
                    loading = true
                    val docId = "Tiket_${System.currentTimeMillis()}"
                    val payload = hashMapOf(
                        "docId" to docId,
                        "noTiket" to noTiketOtomatis, "csArea" to csAreaVst, "namaPelanggan" to namaPelangganVst,
                        "idPelanggan" to idPelangganVst, "noHp" to noHpPelangganVst, "rtRw" to "RT $rtVst / RW $rwVst",
                        "keteranganKendala" to keteranganKendalaVst, "slaWaktu" to slaWaktuVst, "ikrBertugas" to ikrBertugasVst,
                        "statusFinal" to "OPEN", "waktuBuat" to System.currentTimeMillis(), "asetDiminta" to "Tidak Ada"
                    )

                    db.collection("laporan_jaringan").document(docId).set(payload)
                        .addOnSuccessListener {
                            loading = false
                            Toast.makeText(context, "Tiket Berhasil Terbit!", Toast.LENGTH_LONG).show()
                            kembali()
                        }.addOnFailureListener { e ->
                            loading = false
                            Toast.makeText(context, "Gagal terbit: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                },
                colors = ButtonDefaults.buttonColors(containerColor = if(bisaSubmit) Color(0xFF0052CC) else Color(0xFFCBD5E1)), enabled = bisaSubmit && !loading, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("TERBITKAN TIKET", color = Color.White, fontWeight = FontWeight.Bold) }

            TextButton(onClick = kembali, modifier = Modifier.padding(bottom = 30.dp)) { Text("Batal & Kembali", color = Color(0xFF64748B)) }
        }
    }
}

@Composable
fun TampilanDaftarTiket(statusDicari: String, posisiKaryawan: String, onPilihTiket: (ModelDataTiket) -> Unit, kembali: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    var listData by remember { mutableStateOf<List<ModelDataTiket>>(emptyList()) }
    var isMemuat by remember { mutableStateOf(true) }

    val bisaHapus = posisiKaryawan.contains("IT", ignoreCase = true) || posisiKaryawan.contains("Admin", ignoreCase = true)

    LaunchedEffect(Unit) {
        db.collection("laporan_jaringan")
            .whereEqualTo("statusFinal", statusDicari)
            .orderBy("waktuSubmit", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                listData = result.documents.map { doc ->
                    ModelDataTiket(
                        docId = doc.id, noTiket = doc.getString("noTiket") ?: "", csArea = doc.getString("csArea") ?: "",
                        namaPelanggan = doc.getString("namaPelanggan") ?: "", idPelanggan = doc.getString("idPelanggan") ?: "",
                        noHp = doc.getString("noHp") ?: "", rtRw = doc.getString("rtRw") ?: "", keteranganKendala = doc.getString("keteranganKendala") ?: "",
                        slaWaktu = doc.getString("slaWaktu") ?: "", ikrBertugas = doc.getString("ikrBertugas") ?: "",
                        statusFinal = doc.getString("statusFinal") ?: "", asetDiminta = doc.getString("asetDiminta") ?: "Tidak Ada"
                    )
                }
                isMemuat = false
            }
            .addOnFailureListener { isMemuat = false }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).systemBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = kembali) { Icon(Icons.Default.ArrowBack, contentDescription = null) }
            Text(if(statusDicari == "OPEN") "Daftar Tiket On-Progress" else "Riwayat Tiket Selesai", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F172A))
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (isMemuat) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFF0052CC)) }
        } else if (listData.isEmpty()) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Tidak ada data tiket.", color = Color.Gray) }
        } else {
            LazyColumn {
                items(listData) { tiket ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clickable { if (statusDicari == "OPEN") onPilihTiket(tiket) }.border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tiket.noTiket, fontWeight = FontWeight.Bold, color = Color(0xFF0052CC), fontSize = 13.sp)

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if(tiket.statusFinal == "OPEN") "⏳ PROSES" else "✅ CLOSED", color = if(tiket.statusFinal == "OPEN") Color(0xFFF59E0B) else Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 11.sp)

                                    if (bisaHapus) {
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Hapus",
                                            tint = Color.Red,
                                            modifier = Modifier.size(20.dp).clickable {
                                                db.collection("laporan_jaringan").document(tiket.docId).delete().addOnSuccessListener {
                                                    listData = listData.filter { it.docId != tiket.docId }
                                                    scope.launch {
                                                        try {
                                                            KirimPayloadKeServer(
                                                                payload = JSONObject().apply {
                                                                    put("action", "DELETE_LOG")
                                                                    put("data", JSONObject().apply {
                                                                        put("koleksiAsal", "tiket_jaringan")
                                                                        put("idDokumen", tiket.docId)
                                                                    })
                                                                },
                                                                onSelesai = { _, _ -> }
                                                            )
                                                        } catch (_: Exception) {}
                                                    }
                                                    Toast.makeText(context, "Tiket Terhapus dari Cloud & Sheet!", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${tiket.idPelanggan} - ${tiket.namaPelanggan}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                            Text("Kendala: ${tiket.keteranganKendala}", fontSize = 12.sp, color = Color.DarkGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TampilanTutupTiket(tiket: ModelDataTiket, namaKaryawanTerlogin: String, kembali: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    var startJamVst by remember { mutableStateOf("") }
    var finishJamVst by remember { mutableStateOf("") }
    var actionLapanganVst by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var loadingNotifGudang by remember { mutableStateOf(false) }

    var pilihMintaAsset by remember { mutableStateOf(tiket.asetDiminta != "Tidak Ada") }
    var cameraTarget by remember { mutableStateOf("NONE") }
    var base64FotoKerusakanAwal by remember { mutableStateOf<String?>(null) }
    var base64FotoPengambilan by remember { mutableStateOf<String?>(null) }

    val daftarAsetClose = remember { mutableStateListOf<ModelAsetDitutup>() }
    val masterAssetDinamis = remember { mutableStateListOf<ModelMasterAset>() }
    var indexAsetYangSedangDifoto by remember { mutableStateOf(-1) }

    var fileFotoPathTemp by rememberSaveable { mutableStateOf("") }

    var dialogPilihBarangTerbuka by remember { mutableStateOf(false) }
    var kueriPencarianAsset by remember { mutableStateOf("") }

    val apakahFotoPengambilanValid = if (pilihMintaAsset) base64FotoPengambilan != null else true
    val apakahSemuaFotoBarangValid = if (pilihMintaAsset) (daftarAsetClose.isNotEmpty() && daftarAsetClose.all { it.base64FotoBukti != null }) else true
    val systemKunciDokumenValid = base64FotoKerusakanAwal != null && apakahFotoPengambilanValid && apakahSemuaFotoBarangValid

    LaunchedEffect(Unit) {
        if (tiket.asetDiminta.isNotEmpty() && tiket.asetDiminta != "Tidak Ada") {
            val listBarang = tiket.asetDiminta.split(",")
            listBarang.forEach { if(it.trim().isNotEmpty()) daftarAsetClose.add(ModelAsetDitutup(namaAsset = it.trim())) }
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val jsonReq = JSONObject().apply { put("tipeData", "AMBIL_MASTER_ASSET") }
                val url = java.net.URL("https://script.google.com/macros/s/AKfycbyXt5fVLtgk1BW6ZqWWdGQFRjQnbwc5RSHA_25jxx5uaiOlHPfI8Or1KJH_bzMCwos/exec")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                conn.outputStream.use { it.write(jsonReq.toString().toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode == 200) {
                    val arrayData = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).getJSONArray("data")
                    withContext(Dispatchers.Main) {
                        for (i in 0 until arrayData.length()) {
                            masterAssetDinamis.add(ModelMasterAset(arrayData.getJSONObject(i).getString("namaAsset"), arrayData.getJSONObject(i).getInt("stok")))
                        }
                    }
                }
            } catch (_: Exception) { }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sukses ->
        if (sukses && fileFotoPathTemp.isNotEmpty()) {
            val fileAman = File(fileFotoPathTemp)
            // 🟢 MENGGUNAKAN NAMA FUNGSI GLOBAL BARU
            prosesKameraGlobal(context, fileAman, namaKaryawanTerlogin) { bmpDenganWatermark ->
                if (bmpDenganWatermark != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        val baos = ByteArrayOutputStream()
                        bmpDenganWatermark.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                        val base64Str = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT).replace("\n", "")

                        withContext(Dispatchers.Main) {
                            when (cameraTarget) {
                                "KERUSAKAN" -> base64FotoKerusakanAwal = base64Str
                                "PENGAMBILAN" -> base64FotoPengambilan = base64Str
                                "ASSET" -> {
                                    if (indexAsetYangSedangDifoto >= 0) {
                                        daftarAsetClose[indexAsetYangSedangDifoto] = daftarAsetClose[indexAsetYangSedangDifoto].copy(base64FotoBukti = base64Str)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Toast.makeText(context, "Gagal memproses foto", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (dialogPilihBarangTerbuka) {
        AlertDialog(
            onDismissRequest = { dialogPilihBarangTerbuka = false },
            title = { Text("PILIH BARANG DARI GUDANG", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column {
                    OutlinedTextField(
                        value = kueriPencarianAsset, onValueChange = { kueriPencarianAsset = it },
                        placeholder = { Text("Ketik nama asset...") }, leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
                        shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF0052CC))
                    )

                    val listAssetTerfilter = masterAssetDinamis.filter { it.namaAsset.contains(kueriPencarianAsset, ignoreCase = true) }
                    Column(modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                        if (listAssetTerfilter.isEmpty()) Text("Material tidak ditemukan.", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                        listAssetTerfilter.forEach { asset ->
                            Row(modifier = Modifier.fillMaxWidth().clickable {
                                if (!daftarAsetClose.any { it.namaAsset == asset.namaAsset }) daftarAsetClose.add(ModelAsetDitutup(namaAsset = asset.namaAsset))
                                dialogPilihBarangTerbuka = false; kueriPencarianAsset = ""
                            }.padding(12.dp)) {
                                Text(asset.namaAsset, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text("Stok: ${asset.stok}", fontSize = 12.sp, color = Color(0xFF0052CC), fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(color = Color(0xFFE2E8F0))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialogPilihBarangTerbuka = false; kueriPencarianAsset = "" }) { Text("Tutup") } }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).systemBarsPadding().imePadding(), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("EKSEKUSI PENYELESAIAN TIKET", color = Color(0xFF0F172A), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(14.dp))

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(tiket.noTiket, fontWeight = FontWeight.Bold, color = Color(0xFF0052CC), fontSize = 14.sp)
                    Text("${tiket.idPelanggan} - ${tiket.namaPelanggan}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Kendala Lapangan: ${tiket.keteranganKendala}", fontSize = 13.sp, color = Color.DarkGray)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).border(1.dp, Color(0xFFEF4444), RoundedCornerShape(16.dp))) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("📸 FOTO KONDISI MASALAH / GEJALA AWAL (WAJIB HD)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFEF4444))
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().background(Color(0xFFFEF2F2)).padding(8.dp)) {
                        Text(text = if(base64FotoKerusakanAwal != null) "✅ FOTO MASALAH TERKUNCI" else "❌ BELUM ADA FOTO", fontSize = 11.sp, color = if(base64FotoKerusakanAwal != null) Color(0xFF22C55E) else Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            cameraTarget = "KERUSAKAN"
                            // 🟢 MENGGUNAKAN NAMA FUNGSI GLOBAL BARU
                            val (uri, file) = buatUriKameraGlobal(context)
                            fileFotoPathTemp = file.absolutePath
                            cameraLauncher.launch(uri)
                        }) { Icon(Icons.Default.CameraAlt, null, tint = if(base64FotoKerusakanAwal != null) Color(0xFF22C55E) else Color(0xFFEF4444)) }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("⚙️ Opsi Penanganan Material", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pilihMintaAsset, onCheckedChange = {
                            pilihMintaAsset = it
                            if(!it) { daftarAsetClose.clear(); base64FotoPengambilan = null }
                        })
                        Text("Saya membutuhkan/mengambil material dari gudang NNI", fontSize = 12.sp)
                    }
                }
            }

            if (pilihMintaAsset) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).border(1.dp, Color(0xFF0052CC), RoundedCornerShape(16.dp))) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("📦 DAFTAR PERMINTAAN MATERIAL GUDANG", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0052CC))
                        Spacer(modifier = Modifier.height(8.dp))

                        Button(onClick = { dialogPilihBarangTerbuka = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                            Text("PILIH BARANG LOGISTIK", fontSize = 12.sp)
                        }

                        daftarAsetClose.forEachIndexed { index, item ->
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}. ${item.namaAsset}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Icon(Icons.Default.Delete, null, tint = Color.Red, modifier = Modifier.size(20.dp).clickable { daftarAsetClose.removeAt(index) })
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        if (loadingNotifGudang) LinearProgressIndicator(color = Color(0xFFF59E0B), modifier = Modifier.fillMaxWidth())

                        Button(
                            onClick = {
                                if (daftarAsetClose.isEmpty()) { Toast.makeText(context, "Pilih barang dulu kawan!", Toast.LENGTH_SHORT).show(); return@Button }
                                loadingNotifGudang = true
                                val listNamaString = daftarAsetClose.joinToString(",") { it.namaAsset }

                                db.collection("laporan_jaringan").document(tiket.docId)
                                    .update(mapOf("asetDiminta" to listNamaString, "waktuUpdateNotif" to System.currentTimeMillis()))
                                    .addOnSuccessListener {
                                        loadingNotifGudang = false
                                        tiket.asetDiminta = listNamaString
                                        Toast.makeText(context, "Rekues Terkirim! Pop-Up menyala di layar IT Dev 🔔", Toast.LENGTH_LONG).show()
                                    }
                                    .addOnFailureListener { loadingNotifGudang = false }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Notifications, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("KIRIM REKUES BARANG KE IT/GUDANG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(16.dp))) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("📸 FOTO BUKTI SERAH TERIMA FISIK ASSET GUDANG", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFD97706))
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().background(Color(0xFFFEF3C7)).padding(8.dp)) {
                            Text(text = if(base64FotoPengambilan != null) "✅ FOTO SERAH TERIMA VALID" else "❌ BELUM ADA FOTO", fontSize = 11.sp, color = if(base64FotoPengambilan != null) Color(0xFF22C55E) else Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                cameraTarget = "PENGAMBILAN"
                                // 🟢 MENGGUNAKAN NAMA FUNGSI GLOBAL BARU
                                val (uri, file) = buatUriKameraGlobal(context)
                                fileFotoPathTemp = file.absolutePath
                                cameraLauncher.launch(uri)
                            }) { Icon(Icons.Default.CameraAlt, null, tint = if(base64FotoPengambilan != null) Color(0xFF22C55E) else Color(0xFF0052CC)) }
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("📦 FORM NASIB FISIK MATERIAL & DOKUMENTASI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        daftarAsetClose.forEachIndexed { index, item ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${index + 1}. ${item.namaAsset}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected = item.statusPenggunaan == "Dipasang", onClick = { daftarAsetClose[index] = item.copy(statusPenggunaan = "Dipasang") })
                                        Text("Dipasang", fontSize = 11.sp, modifier = Modifier.padding(end = 12.dp))
                                        RadioButton(selected = item.statusPenggunaan == "Dikembalikan", onClick = { daftarAsetClose[index] = item.copy(statusPenggunaan = "Dikembalikan") })
                                        Text("Dipulangkan", fontSize = 11.sp)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = if(item.base64FotoBukti != null) "✅ FOTO MATERIAL VALID" else "❌ BELUM ADA FOTO", fontSize = 11.sp, color = if(item.base64FotoBukti != null) Color(0xFF22C55E) else Color.Red, fontWeight = FontWeight.Bold)
                                        IconButton(onClick = {
                                            cameraTarget = "ASSET"
                                            indexAsetYangSedangDifoto = index
                                            // 🟢 MENGGUNAKAN NAMA FUNGSI GLOBAL BARU
                                            val (uri, file) = buatUriKameraGlobal(context)
                                            fileFotoPathTemp = file.absolutePath
                                            cameraLauncher.launch(uri)
                                        }) { Icon(Icons.Default.CameraAlt, null, tint = if(item.base64FotoBukti != null) Color(0xFF22C55E) else Color(0xFF0052CC)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val tc = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF0F172A), unfocusedTextColor = Color(0xFF0F172A), focusedBorderColor = Color(0xFF0052CC))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) { OutlinedTextField(value = startJamVst, onValueChange = { startJamVst = it }, placeholder = { Text("09:00") }, label = { Text("Jam Start") }, shape = RoundedCornerShape(12.dp), colors = tc) }
                Box(modifier = Modifier.weight(1f)) { OutlinedTextField(value = finishJamVst, onValueChange = { finishJamVst = it }, placeholder = { Text("10:30") }, label = { Text("Jam Finish") }, shape = RoundedCornerShape(12.dp), colors = tc) }
            }
            OutlinedTextField(value = actionLapanganVst, onValueChange = { actionLapanganVst = it }, label = { Text("Action Perbaikan Lapangan") }, shape = RoundedCornerShape(12.dp), colors = tc, modifier = Modifier.fillMaxWidth().height(80.dp).padding(top = 10.dp, bottom = 16.dp))

            if (!systemKunciDokumenValid) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Text("⚠️ LOCK SYSTEM: Foto kerusakan awal wajib diisi. Jika mengaktifkan opsi material, seluruh bukti serah terima dan foto nasib barang tidak boleh ada yang kosong!", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
                }
            }

            if (loading) CircularProgressIndicator(color = Color(0xFF0052CC))

            Button(
                onClick = {
                    if (!systemKunciDokumenValid || startJamVst.isBlank() || finishJamVst.isBlank() || actionLapanganVst.isBlank()) {
                        Toast.makeText(context, "Harap isi durasi jam & tindakan perbaikan!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    loading = true

                    val materialTerpakaiSaja = daftarAsetClose.filter { it.statusPenggunaan == "Dipasang" }.map { it.namaAsset }
                    val rekapMaterialTerpakai = if (materialTerpakaiSaja.isEmpty()) "Tidak Ada" else materialTerpakaiSaja.joinToString(", ")
                    val rekapDetailGabungan = "Action: $actionLapanganVst | Mat Dipasang: $rekapMaterialTerpakai"

                    val arrayFotoMaterialServer = JSONArray()
                    daftarAsetClose.forEach { if (!it.base64FotoBukti.isNullOrEmpty()) arrayFotoMaterialServer.put(it.base64FotoBukti) }

                    val payloadRinganFirestore = mapOf(
                        "statusFinal" to "CLOSED",
                        "detailLog" to rekapDetailGabungan,
                        "asetDiminta" to (if (pilihMintaAsset && daftarAsetClose.isNotEmpty()) tiket.asetDiminta else "Tidak Ada")
                    )

                    db.collection("laporan_jaringan").document(tiket.docId).update(payloadRinganFirestore)
                        .addOnSuccessListener {
                            Toast.makeText(context, "Sukses! Tiket Tertutup di Cloud & Sheet!", Toast.LENGTH_LONG).show()
                            kembali()

                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    KirimPayloadKeServer(
                                        payload = JSONObject().apply {
                                            put("action", "JARINGAN_CLOSE")
                                            put("tipeData", "JARINGAN_CLOSE")
                                            put("noTiket", tiket.noTiket)
                                            put("namaKaryawan", tiket.ikrBertugas)
                                            put("idPelanggan", tiket.idPelanggan)
                                            put("namaPelanggan", tiket.namaPelanggan)
                                            put("jamStart", startJamVst)
                                            put("jamFinish", finishJamVst)
                                            put("actionLapangan", actionLapanganVst)
                                            put("materialTerpakai", rekapMaterialTerpakai)
                                            put("fotoKerusakanBase64", base64FotoKerusakanAwal)
                                            put("fotoMaterialArray", arrayFotoMaterialServer.toString())
                                        },
                                        onSelesai = { _, _ -> }
                                    )
                                } catch (_: Exception) {}
                            }
                        }
                        .addOnFailureListener { e ->
                            loading = false
                            Toast.makeText(context, "Gagal update Firestore: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                },
                colors = ButtonDefaults.buttonColors(containerColor = if(systemKunciDokumenValid) Color(0xFF22C55E) else Color(0xFFCBD5E1)), enabled = systemKunciDokumenValid && !loading, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Icon(Icons.Default.CheckCircle, null, tint = Color.White); Spacer(modifier = Modifier.width(8.dp)); Text("SUBMIT VISIT REPORT & CLOSE TIKET", color = Color.White, fontWeight = FontWeight.Bold) }

            TextButton(onClick = kembali, modifier = Modifier.padding(bottom = 30.dp)) { Text("Batal & Kembali", color = Color(0xFF64748B)) }
        }
    }
}