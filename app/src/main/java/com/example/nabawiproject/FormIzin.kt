@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST", "OPT_IN_USAGE")

package com.example.nabawiproject

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanAjukanCuti(idKaryawan: String, namaKaryawan: String, posisiKaryawan: String, kembaliKeDashboard: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val coroutineScope = rememberCoroutineScope()

    var jenisCuti by remember { mutableStateOf("Cuti Tahunan") }
    var dropJenisCuti by remember { mutableStateOf(false) }
    var tanggalMulai by remember { mutableStateOf("") }
    var tanggalSelesai by remember { mutableStateOf("") }
    var jumlahHari by remember { mutableStateOf("") }
    var alasanCuti by remember { mutableStateOf("Keperluan keluarga") }
    var dropAlasan by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("FORM AJUKAN CUTI KARYAWAN") }, navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }) }) { pv ->
        Column(modifier = Modifier.fillMaxSize().padding(pv).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Detail Pengajuan Cuti", fontWeight = FontWeight.Bold, color = Color(0xFF0052CC))
                    ExposedDropdownMenuBox(expanded = dropJenisCuti, onExpandedChange = { dropJenisCuti = !dropJenisCuti }) {
                        OutlinedTextField(value = jenisCuti, onValueChange = {}, readOnly = true, label = { Text("Jenis Cuti") }, modifier = Modifier.menuAnchor().fillMaxWidth())
                        ExposedDropdownMenu(expanded = dropJenisCuti, onDismissRequest = { dropJenisCuti = false }) { listOf("Cuti Tahunan", "Cuti Besar", "Cuti Melahirkan", "Cuti Menikah", "Cuti Duka", "Cuti Khusus").forEach { j -> DropdownMenuItem(text = { Text(j) }, onClick = { jenisCuti = j; dropJenisCuti = false }) } }
                    }
                    OutlinedTextField(value = tanggalMulai, onValueChange = { tanggalMulai = it }, label = { Text("Tanggal Mulai (DD/MM/YYYY)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tanggalSelesai, onValueChange = { tanggalSelesai = it }, label = { Text("Tanggal Selesai (DD/MM/YYYY)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = jumlahHari, onValueChange = { jumlahHari = it }, label = { Text("Jumlah Hari") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenuBox(expanded = dropAlasan, onExpandedChange = { dropAlasan = !dropAlasan }) {
                        OutlinedTextField(value = alasanCuti, onValueChange = {}, readOnly = true, label = { Text("Alasan Cuti") }, modifier = Modifier.menuAnchor().fillMaxWidth())
                        ExposedDropdownMenu(expanded = dropAlasan, onDismissRequest = { dropAlasan = false }) { listOf("Keperluan keluarga", "Liburan", "Pernikahan", "Kondisi kesehatan", "Keperluan pribadi").forEach { a -> DropdownMenuItem(text = { Text(a) }, onClick = { alasanCuti = a; dropAlasan = false }) } }
                    }
                }
            }

            Button(
                enabled = tanggalMulai.isNotEmpty() && tanggalSelesai.isNotEmpty() && jumlahHari.isNotEmpty(),
                onClick = {
                    val docId = "CUTI_${System.currentTimeMillis()}"
                    val keteranganCutiFinal = "Dari $tanggalMulai s/d $tanggalSelesai ($jumlahHari Hari) - Alasan: $alasanCuti"
                    val payload = mapOf(
                        "idDokumen" to docId,
                        "idKaryawan" to idKaryawan,
                        "namaKaryawan" to namaKaryawan,
                        "posisiKaryawan" to posisiKaryawan, // Disematkan agar datanya utuh
                        "jenisPengajuan" to jenisCuti,
                        "keterangan" to keteranganCutiFinal,
                        "statusApproval" to "PENDING",
                        "statusFinal" to "Pending",
                        "kategoriModul" to "cuti",
                        "waktuSubmit" to System.currentTimeMillis()
                    )

                    Toast.makeText(context, "Cuti Diajukan di Latar Belakang!", Toast.LENGTH_LONG).show()
                    kembaliKeDashboard()

                    coroutineScope.launch(Dispatchers.IO) {
                        simpanFirestoreBulanan(db = db, modulUtama = "cuti", idDokumenUnique = docId, dataPayload = payload, onBerhasil = {
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    KirimPayloadKeServer(JSONObject().apply {
                                        put("action", "CUTI");
                                        put("data", JSONObject().apply {
                                            put("idDokumen", docId);
                                            put("namaKaryawan", namaKaryawan);
                                            put("jenisCuti", jenisCuti);
                                            put("keterangan", keteranganCutiFinal)
                                        })
                                    }) { _, _ -> }
                                } catch (_: Exception) {}
                            }
                        }, onGagal = {})
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC)), modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("KIRIM PENGAJUAN CUTI", fontWeight = FontWeight.Bold) }
        }
    }
}