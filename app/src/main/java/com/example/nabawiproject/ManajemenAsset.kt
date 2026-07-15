@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST", "OPT_IN_USAGE")

package com.example.nabawiproject

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

data class ModelStokSkena(val kode: String, val nama: String, val awal: Int, val masuk: Int, val keluar: Int, val akhir: Int)
data class ModelHistoriSheet(val tanggal: String, val kode: String, val nama: String, val jumlah: Int, val lokasi: String, val pic: String)
data class ModelAntreanReq(val idDoc: String, val idReq: String, val pemohon: String, val pekerjaan: String, val kode: String, val nama: String, val qty: Int, val rtrw: String, val ket: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanManajemenAsset(
    namaKaryawanTerlogin: String, posisiKaryawan: String, kembaliKeDashboard: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()
    val isITDevelopment = posisiKaryawan.contains("IT", true) || posisiKaryawan.contains("ADMIN", true) || posisiKaryawan.contains("DEVELOPMENT", true)

    val spCache = remember { context.getSharedPreferences("NNI_ASSET_CACHE", Context.MODE_PRIVATE) }

    var activeTab by remember { mutableStateOf(0) }
    var subTabHistori by remember { mutableStateOf("KELUAR") }
    var isMemuatData by remember { mutableStateOf(false) }

    val listMasterAsset = remember { mutableStateListOf<ModelStokSkena>() }
    var listHistoriTampil by remember { mutableStateOf<List<ModelHistoriSheet>>(emptyList()) }
    var listAntreanReqIT by remember { mutableStateOf<List<ModelAntreanReq>>(emptyList()) }

    var tambahKode by remember { mutableStateOf("") }
    var tambahNama by remember { mutableStateOf("") }
    var tambahQty by remember { mutableStateOf("") }

    var subMenuReqIT by remember { mutableStateOf("FORM") }
    var reqPekerjaan by remember { mutableStateOf("Maintenance") }
    var dropReqKerja by remember { mutableStateOf(false) }
    var reqRtRw by remember { mutableStateOf("") }
    var reqKeterangan by remember { mutableStateOf("") }
    var barangPilihanReq by remember { mutableStateOf<ModelStokSkena?>(null) }
    var reqQtyInput by remember { mutableStateOf("1") }

    var showDialogCariAsset by remember { mutableStateOf(false) }
    var kueriCariDialog by remember { mutableStateOf("") }
    var modeDialog by remember { mutableStateOf("TAMBAH") }

    var inspeksiTargetReq by remember { mutableStateOf<ModelAntreanReq?>(null) }
    var fileFotoPathTempACC by rememberSaveable { mutableStateOf("") }

    fun muatMasterStok(isLatarBelakang: Boolean = false) {
        if (!isLatarBelakang) isMemuatData = true
        scope.launch {
            try {
                KirimPayloadKeServer(JSONObject().apply { put("action", "AMBIL_MASTER_ASSET") }) { sukses: Boolean, respon: String ->
                    if (sukses && respon.isNotEmpty()) {
                        try {
                            val resp = JSONObject(respon)
                            if (resp.has("data")) {
                                spCache.edit().putString("CACHE_MASTER", respon).apply()
                                val tempKatalog = mutableListOf<ModelStokSkena>()
                                val arr = resp.getJSONArray("data")
                                for (i in 0 until arr.length()) {
                                    val o = arr.getJSONObject(i)
                                    tempKatalog.add(ModelStokSkena(o.optString("kode"), o.optString("nama"), o.optInt("stok_awal"), o.optInt("masuk"), o.optInt("keluar"), o.optInt("stok_akhir")))
                                }
                                listMasterAsset.clear()
                                listMasterAsset.addAll(tempKatalog)
                            }
                        } catch (e: Exception) {}
                    } else if (!isLatarBelakang) {
                        Toast.makeText(context, "Sinyal internet lambat, pastikan koneksi stabil.", Toast.LENGTH_SHORT).show()
                    }
                    isMemuatData = false
                }
            } catch (e: Exception) {
                isMemuatData = false
            }
        }
    }

    fun muatHistori(tipe: String, isLatarBelakang: Boolean = false) {
        if (!isLatarBelakang) isMemuatData = true
        scope.launch {
            try {
                KirimPayloadKeServer(JSONObject().apply { put("action", "AMBIL_HISTORI_ASET"); put("data", JSONObject().apply { put("tipeLog", tipe) }) }) { sukses: Boolean, respon: String ->
                    if (sukses && respon.isNotEmpty()) {
                        try {
                            val resp = JSONObject(respon)
                            if (resp.has("data")) {
                                spCache.edit().putString("CACHE_HISTORI_$tipe", respon).apply()
                                val tmp = mutableListOf<ModelHistoriSheet>()
                                val arr = resp.getJSONArray("data")
                                for(i in 0 until arr.length()) {
                                    val o = arr.getJSONObject(i)
                                    tmp.add(ModelHistoriSheet(o.optString("tanggal"), o.optString("kode"), o.optString("nama"), o.optInt("jumlah"), o.optString("lokasi"), o.optString("pic")))
                                }
                                listHistoriTampil = tmp
                            }
                        } catch (e: Exception) {}
                    }
                    isMemuatData = false
                }
            } catch (e: Exception) {
                isMemuatData = false
            }
        }
    }

    val kameraACCHandler = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sukses ->
        if (sukses && fileFotoPathTempACC.isNotEmpty() && inspeksiTargetReq != null) {
            val fileAman = File(fileFotoPathTempACC)
            val tgt = inspeksiTargetReq!!
            inspeksiTargetReq = null

            Toast.makeText(context, "Memproses ACC & Potong Stok di Latar Belakang...", Toast.LENGTH_LONG).show()

            // 🟢 MENGGUNAKAN NAMA FUNGSI GLOBAL BARU
            prosesKameraGlobal(context, fileAman, namaKaryawanTerlogin) { bmpDenganWatermark ->
                if (bmpDenganWatermark != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        val baos = ByteArrayOutputStream()
                        bmpDenganWatermark.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                        val base64Foto = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT).replace("\n", "")

                        db.collection("req_gudang_live").document(tgt.idDoc).update("status", "DISETUJUI").addOnSuccessListener {
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    val payloadAcc = JSONObject().apply {
                                        put("action", "ACC_PERMINTAAN")
                                        put("data", JSONObject().apply {
                                            put("idPermintaan", tgt.idReq)
                                            put("jabatan", posisiKaryawan)
                                            put("namaIT", namaKaryawanTerlogin)
                                            put("fotoBase64", base64Foto)
                                            put("kodeBarang", tgt.kode)
                                            put("namaBarang", tgt.nama)
                                            put("jumlah", tgt.qty)
                                            put("lokasi", tgt.rtrw)
                                            put("pemohon", tgt.pemohon)
                                            put("pekerjaan", tgt.pekerjaan)
                                        })
                                    }
                                    KirimPayloadKeServer(payloadAcc) { _: Boolean, _: String -> }
                                } catch (_: Exception) {}
                            }
                        }
                    }
                } else {
                    Toast.makeText(context, "Gagal memproses foto", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val cacheMaster = spCache.getString("CACHE_MASTER", "")
        if (!cacheMaster.isNullOrEmpty()) {
            try {
                val resp = JSONObject(cacheMaster)
                val tempKatalog = mutableListOf<ModelStokSkena>()
                resp.optJSONArray("data")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        tempKatalog.add(ModelStokSkena(o.optString("kode"), o.optString("nama"), o.optInt("stok_awal"), o.optInt("masuk"), o.optInt("keluar"), o.optInt("stok_akhir")))
                    }
                }
                if (tempKatalog.isNotEmpty()) {
                    listMasterAsset.clear()
                    listMasterAsset.addAll(tempKatalog)
                }
            } catch (e: Exception) {}
        }

        muatMasterStok(isLatarBelakang = listMasterAsset.isNotEmpty())

        if (isITDevelopment) {
            db.collection("req_gudang_live").whereEqualTo("status", "MENUNGGU").addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                listAntreanReqIT = snap.documents.map { d ->
                    ModelAntreanReq(
                        idDoc = d.id,
                        idReq = d.getString("idReq") ?: "",
                        pemohon = d.getString("pemohon") ?: "",
                        pekerjaan = d.getString("pekerjaan") ?: "",
                        kode = d.getString("kode") ?: "",
                        nama = d.getString("nama") ?: "",
                        qty = d.getLong("qty")?.toInt() ?: 1,
                        rtrw = d.getString("rtrw") ?: "",
                        ket = d.getString("ket") ?: ""
                    )
                }
            }
        }
    }

    LaunchedEffect(activeTab, subTabHistori) {
        if (activeTab == 3) {
            val cacheHistori = spCache.getString("CACHE_HISTORI_$subTabHistori", "")
            if (!cacheHistori.isNullOrEmpty()) {
                try {
                    val resp = JSONObject(cacheHistori)
                    val tmp = mutableListOf<ModelHistoriSheet>()
                    resp.optJSONArray("data")?.let { arr ->
                        for(i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            tmp.add(ModelHistoriSheet(o.optString("tanggal"), o.optString("kode"), o.optString("nama"), o.optInt("jumlah"), o.optString("lokasi"), o.optString("pic")))
                        }
                    }
                    if (tmp.isNotEmpty()) listHistoriTampil = tmp
                } catch (e: Exception) {}
            }
            muatHistori(subTabHistori, isLatarBelakang = listHistoriTampil.isNotEmpty())
        }
    }

    if (inspeksiTargetReq != null) {
        val tgt = inspeksiTargetReq!!
        AlertDialog(
            onDismissRequest = { inspeksiTargetReq = null },
            title = { Text("📋 PERIKSA MATERIAL", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)), modifier = Modifier.fillMaxWidth().border(1.5.dp, Color(0xFF2563EB), RoundedCornerShape(10.dp))) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(tgt.nama, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color(0xFF1E3A8A))
                            Spacer(Modifier.height(4.dp))
                            Text("Jumlah Diminta: ${tgt.qty} pcs", fontWeight = FontWeight.Bold, color = Color(0xFF2563EB), fontSize = 13.sp)
                            Text("Kode SKU: ${tgt.kode}", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                    Text("• Pemohon: ${tgt.pemohon}\n• Tujuan: ${tgt.pekerjaan}\n• Lokasi: ${tgt.rtrw}", fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // 🟢 MENGGUNAKAN NAMA FUNGSI GLOBAL BARU
                        val (uri, file) = buatUriKameraGlobal(context)
                        fileFotoPathTempACC = file.absolutePath
                        kameraACCHandler.launch(uri)
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                ) { Text("Foto Bukti Serah Terima (HD)", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { inspeksiTargetReq = null }) { Text("Batal") } }
        )
    }

    if (showDialogCariAsset) {
        AlertDialog(
            onDismissRequest = { showDialogCariAsset = false },
            title = { Text("Pilih Katalog Asset", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(value = kueriCariDialog, onValueChange = { kueriCariDialog = it }, placeholder = { Text("Ketik nama barang...") }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    if (listMasterAsset.isEmpty()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("Mensinkronkan gudang...", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                            items(listMasterAsset.filter { it.nama.contains(kueriCariDialog, true) || it.kode.contains(kueriCariDialog, true) }) { item ->
                                Row(modifier = Modifier.fillMaxWidth().clickable {
                                    if (modeDialog == "TAMBAH") { tambahKode = item.kode; tambahNama = item.nama } else { barangPilihanReq = item }
                                    showDialogCariAsset = false; kueriCariDialog = ""
                                }.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column { Text(item.nama, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text(item.kode, fontSize = 10.sp, color = Color.Gray) }
                                    Text("Sisa: ${item.akhir}", color = Color(0xFF0052CC), fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }, confirmButton = { TextButton(onClick = { showDialogCariAsset = false }) { Text("Tutup") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WMS ASSET HUB", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = {
                        if (activeTab == 0 || activeTab == 1 || activeTab == 2) muatMasterStok(false)
                        if (activeTab == 3) muatHistori(subTabHistori, false)
                    }) { Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang") }
                }
            )
        }
    ) { pv ->
        Box(modifier = Modifier.fillMaxSize().padding(pv).imePadding()) {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(selectedTabIndex = activeTab, containerColor = Color.White) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("📦 LIHAT", fontSize = 10.sp, fontWeight = FontWeight.Bold) })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("➕ TAMBAH", fontSize = 10.sp, fontWeight = FontWeight.Bold) })
                    Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("🛎️ REQUEST", fontSize = 10.sp, fontWeight = FontWeight.Bold) })
                    Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("📜 HISTORY", fontSize = 10.sp, fontWeight = FontWeight.Bold) })
                }

                if (isMemuatData) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFFF59E0B))

                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    when (activeTab) {
                        0 -> {
                            var kueriLihat by remember { mutableStateOf("") }
                            OutlinedTextField(value = kueriLihat, onValueChange = { kueriLihat = it }, placeholder = { Text("Pencarian...") }, leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))

                            if (listMasterAsset.isEmpty() && !isMemuatData) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Katalog kosong atau belum tersinkronisasi.", color = Color.Gray)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(onClick = { muatMasterStok(false) }) { Text("Muat Ulang") }
                                    }
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listMasterAsset.filter { it.nama.contains(kueriLihat, true) || it.kode.contains(kueriLihat, true) }) { st ->
                                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().border(1.dp, Color.LightGray, RoundedCornerShape(10.dp))) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(st.nama, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text("Kode: ${st.kode}", fontSize = 11.sp, color = Color.Gray)
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(modifier = Modifier.fillMaxWidth().background(Color(0xFFF1F5F9), RoundedCornerShape(6.dp)).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("Awal: ${st.awal}", fontSize = 10.sp)
                                                    Text("➕ In: ${st.masuk}", fontSize = 10.sp, color = Color(0xFF16A34A))
                                                    Text("➖ Out: ${st.keluar}", fontSize = 10.sp, color = Color.Red)
                                                    Text("Sisa: ${st.akhir}", fontSize = 11.sp, color = Color(0xFF0052CC), fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                        }
                                    }
                                    item { Spacer(Modifier.height(80.dp)) }
                                }
                            }
                        }
                        1 -> {
                            if (!isITDevelopment) {
                                Text("Akses Terkunci. Khusus IT Development.", color = Color.Red, fontWeight = FontWeight.Bold)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = { modeDialog = "TAMBAH"; showDialogCariAsset = true }, modifier = Modifier.fillMaxWidth()) { Text("🔍 Pilih Katalog") }
                                    OutlinedTextField(value = tambahKode, onValueChange = { tambahKode = it }, label = { Text("Kode Barang") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = tambahNama, onValueChange = { tambahNama = it }, label = { Text("Nama Asset") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = tambahQty, onValueChange = { tambahQty = it }, label = { Text("Qty Masuk") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                                    Button(enabled = tambahKode.isNotEmpty() && tambahNama.isNotEmpty() && tambahQty.isNotEmpty(), onClick = {
                                        scope.launch {
                                            KirimPayloadKeServer(JSONObject().apply { put("action", "TAMBAH_ASSET_BARU"); put("data", JSONObject().apply { put("kodeBarang", tambahKode); put("namaBarang", tambahNama); put("jumlah", tambahQty); put("jabatan", posisiKaryawan) }) }) { sukses: Boolean, _: String ->
                                                if (sukses) {
                                                    tambahKode = ""; tambahNama = ""; tambahQty = ""; muatMasterStok(false)
                                                    Toast.makeText(context, "Stok Berhasil Ditambah", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "Gagal menambahkan stok", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("SIMPAN") }
                                }
                            }
                        }
                        2 -> {
                            Column {
                                if (isITDevelopment) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { subMenuReqIT = "FORM" }, colors = ButtonDefaults.buttonColors(containerColor = if(subMenuReqIT == "FORM") Color(0xFF0052CC) else Color.LightGray), modifier = Modifier.weight(1f)) { Text("Ajukan Rekues") }
                                        Button(onClick = { subMenuReqIT = "LIST" }, colors = ButtonDefaults.buttonColors(containerColor = if(subMenuReqIT == "LIST") Color(0xFFD97706) else Color.LightGray), modifier = Modifier.weight(1f)) { Text("Antrean IT (${listAntreanReqIT.size})") }
                                    }
                                }
                                if (!isITDevelopment || subMenuReqIT == "FORM") {
                                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        ExposedDropdownMenuBox(expanded = dropReqKerja, onExpandedChange = { dropReqKerja = !dropReqKerja }) {
                                            OutlinedTextField(value = reqPekerjaan, onValueChange = {}, readOnly = true, label = { Text("Tujuan Pekerjaan") }, modifier = Modifier.menuAnchor().fillMaxWidth())
                                            ExposedDropdownMenu(expanded = dropReqKerja, onDismissRequest = { dropReqKerja = false }) { listOf("Maintenance", "IKR", "Aktivasi", "Feeder", "Terminasi").forEach { k -> DropdownMenuItem(text = { Text(k) }, onClick = { reqPekerjaan = k; dropReqKerja = false }) } }
                                        }
                                        OutlinedTextField(value = reqRtRw, onValueChange = { reqRtRw = it }, label = { Text("Lokasi RT / RW") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = reqKeterangan, onValueChange = { reqKeterangan = it }, label = { Text("Catatan Tambahan") }, modifier = Modifier.fillMaxWidth())

                                        Button(onClick = { modeDialog = "REKUES"; showDialogCariAsset = true }, colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray), modifier = Modifier.fillMaxWidth()) { Text(if(barangPilihanReq==null) "+ Pilih Barang Gudang" else "🔄 Ganti Barang") }

                                        if (barangPilihanReq != null) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(barangPilihanReq!!.nama, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                                OutlinedTextField(value = reqQtyInput, onValueChange = { reqQtyInput = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(80.dp))
                                            }
                                        }
                                        val siapAjukan = reqRtRw.isNotEmpty() && barangPilihanReq != null
                                        Button(enabled = siapAjukan, onClick = {
                                            val tgt = barangPilihanReq!!
                                            val qtyInt = reqQtyInput.toIntOrNull() ?: 1
                                            val idReqResmi = "REQ-${System.currentTimeMillis()}"

                                            Toast.makeText(context, "Permintaan dikirim ke IT!", Toast.LENGTH_SHORT).show()
                                            barangPilihanReq = null
                                            reqRtRw = ""
                                            reqKeterangan = ""

                                            CoroutineScope(Dispatchers.IO).launch {
                                                db.collection("req_gudang_live").document("DOC_${System.currentTimeMillis()}").set(hashMapOf("idReq" to idReqResmi, "pemohon" to namaKaryawanTerlogin, "pekerjaan" to reqPekerjaan, "kode" to tgt.kode, "nama" to tgt.nama, "qty" to qtyInt, "rtrw" to reqRtRw, "ket" to reqKeterangan, "status" to "MENUNGGU", "waktu" to System.currentTimeMillis())).addOnSuccessListener {
                                                    CoroutineScope(Dispatchers.IO).launch {
                                                        try {
                                                            val payload = JSONObject().apply {
                                                                put("action", "PERMINTAAN_BARANG")
                                                                put("data", JSONObject().apply {
                                                                    put("idReq", idReqResmi)
                                                                    put("namaKaryawan", namaKaryawanTerlogin)
                                                                    put("jabatan", posisiKaryawan)
                                                                    put("tipePekerjaan", reqPekerjaan)
                                                                    put("kodeBarang", tgt.kode)
                                                                    put("namaBarang", tgt.nama)
                                                                    put("jumlah", qtyInt)
                                                                    put("lokasiRtRw", reqRtRw)
                                                                    put("keterangan", reqKeterangan)
                                                                })
                                                            }
                                                            KirimPayloadKeServer(payload) { _: Boolean, _: String -> }
                                                        } catch (_: Exception) {}
                                                    }
                                                }
                                            }
                                        }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("KIRIM PERMINTAAN") }
                                        Spacer(Modifier.height(100.dp))
                                    }
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listAntreanReqIT) { req ->
                                            Card(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(8.dp))) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(req.idReq, fontWeight = FontWeight.Bold, color = Color(0xFFB45309), fontSize = 11.sp)
                                                    Text("${req.nama} (${req.qty} pcs)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                                    Text("Pemohon: ${req.pemohon} | Tujuan: ${req.pekerjaan}", fontSize = 12.sp)
                                                    Button(onClick = { inspeksiTargetReq = req }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)), modifier = Modifier.fillMaxWidth().padding(top=8.dp)) { Text("Periksa & ACC") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        3 -> {
                            Column {
                                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { subTabHistori = "KELUAR" }, colors = ButtonDefaults.buttonColors(containerColor = if(subTabHistori=="KELUAR") Color.Red else Color.LightGray), modifier = Modifier.weight(1f)) { Text("Keluar (-)") }
                                    Button(onClick = { subTabHistori = "MASUK" }, colors = ButtonDefaults.buttonColors(containerColor = if(subTabHistori=="MASUK") Color(0xFF16A34A) else Color.LightGray), modifier = Modifier.weight(1f)) { Text("Masuk (+)") }
                                }

                                if (listHistoriTampil.isEmpty() && !isMemuatData) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Belum ada histori.", color = Color.Gray)
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(onClick = { muatHistori(subTabHistori, false) }) { Text("Muat Ulang") }
                                        }
                                    }
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listHistoriTampil) { h ->
                                            Card(modifier = Modifier.fillMaxWidth().border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(h.nama, fontWeight = FontWeight.Bold); Text("${h.jumlah} pcs", fontWeight = FontWeight.ExtraBold, color = if(subTabHistori=="MASUK") Color(0xFF16A34A) else Color.Red) }
                                                    Text("${h.tanggal} | Kode: ${h.kode}", fontSize = 10.sp, color = Color.Gray)
                                                    if(subTabHistori == "KELUAR") Text("Tujuan: ${h.lokasi} | PIC: ${h.pic}", fontSize = 11.sp, modifier = Modifier.padding(top=2.dp))
                                                }
                                            }
                                        }
                                        item { Spacer(Modifier.height(100.dp)) }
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