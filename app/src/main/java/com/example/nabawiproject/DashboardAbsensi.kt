@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UnusedMaterial3ScaffoldPaddingParameter")

package com.example.nabawiproject

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 🟢 FIX: Deklarasi data class dipastikan rapi
data class ModelAbsenHarian(
    val idAbsen: String,
    val tanggal: String,
    val jamMasuk: String,
    val statusMasuk: String,
    val jamPulang: String,
    val statusPulang: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanDashboardAbsensi(
    idKaryawan: String,
    namaKaryawan: String,
    kembaliKeDashboard: () -> Unit,
    keKameraAbsen: (String) -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }

    val bulanTahunSekarang = remember { SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date()) }
    val namaBulanIndo = remember { SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(Date()) }

    var listRiwayatAbsen by remember { mutableStateOf<List<ModelAbsenHarian>>(emptyList()) }
    var memuatData by remember { mutableStateOf(true) }

    // 🟢 FIX: Menggunakan mutableIntStateOf untuk performa angka (Int)
    var jumlahHadir by remember { mutableIntStateOf(0) }
    var jumlahTelat by remember { mutableIntStateOf(0) }
    var jumlahBolos by remember { mutableIntStateOf(0) }

    BackHandler { kembaliKeDashboard() }

    LaunchedEffect(Unit) {
        db.collection("rekap_absen")
            .whereEqualTo("idKaryawan", idKaryawan)
            .orderBy("waktuSubmit", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    var h = 0; var t = 0; var b = 0
                    val tempList = mutableListOf<ModelAbsenHarian>()

                    for (doc in snapshot.documents) {
                        val tglStr = doc.getString("tanggal") ?: ""
                        if (tglStr.endsWith(bulanTahunSekarang)) {
                            val stMasuk = doc.getString("statusMasuk")?.uppercase() ?: ""
                            val stPulang = doc.getString("statusPulang")?.uppercase() ?: ""

                            if (stMasuk.contains("TEPAT")) h++
                            if (stMasuk.contains("TERLAMBAT")) t++
                            if (stPulang.contains("POTENSI BOLOS")) b++

                            tempList.add(
                                ModelAbsenHarian(
                                    idAbsen = doc.id,
                                    tanggal = tglStr,
                                    jamMasuk = doc.getString("jamMasuk") ?: "-",
                                    statusMasuk = stMasuk,
                                    jamPulang = doc.getString("jamPulang") ?: "-",
                                    statusPulang = stPulang
                                )
                            )
                        }
                    }
                    jumlahHadir = h; jumlahTelat = t; jumlahBolos = b
                    listRiwayatAbsen = tempList
                }
                memuatData = false
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RINGKASAN ABSENSI", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0052CC), titleContentColor = Color.White)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { pv ->
        Column(modifier = Modifier.fillMaxSize().padding(pv).padding(16.dp)) {

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(namaKaryawan, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0F172A))
                    Text("Periode Rekap: $namaBulanIndo", fontSize = 12.sp, color = Color(0xFF0052CC), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top=4.dp))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFDCFCE7)), modifier = Modifier.weight(1f).border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(12.dp))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Hadir", fontSize = 12.sp, color = Color(0xFF166534), fontWeight = FontWeight.Bold)
                        Text("$jumlahHadir Hari", fontSize = 14.sp, color = Color(0xFF166534), fontWeight = FontWeight.ExtraBold)
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF9C3)), modifier = Modifier.weight(1f).border(1.dp, Color(0xFFFDE047), RoundedCornerShape(12.dp))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Telat", fontSize = 12.sp, color = Color(0xFFA16207), fontWeight = FontWeight.Bold)
                        Text("$jumlahTelat Hari", fontSize = 14.sp, color = Color(0xFFA16207), fontWeight = FontWeight.ExtraBold)
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.1f)), modifier = Modifier.weight(1f).border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(12.dp))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Bolos", fontSize = 12.sp, color = Color(0xFF991B1B), fontWeight = FontWeight.Bold)
                        Text("$jumlahBolos Hari", fontSize = 14.sp, color = Color(0xFF991B1B), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { keKameraAbsen("MASUK") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC)), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("ABSEN MASUK", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Button(onClick = { keKameraAbsen("PULANG") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("ABSEN PULANG", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            Text("Riwayat Bulan Ini:", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontSize = 14.sp, modifier = Modifier.padding(bottom=10.dp))

            if (memuatData) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFF0052CC)) }
            } else if (listRiwayatAbsen.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Belum ada data absensi bulan ini.", color = Color.Gray, fontSize = 12.sp) }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(listRiwayatAbsen) { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(item.tanggal, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("IN: ${item.jamMasuk}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0052CC))
                                        Text(item.statusMasuk, fontSize = 10.sp, color = if(item.statusMasuk.contains("TERLAMBAT")) Color.Red else Color(0xFF16A34A))
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("OUT: ${item.jamPulang}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0052CC))
                                        Text(item.statusPulang, fontSize = 10.sp, color = if(item.statusPulang.contains("BOLOS")) Color.Red else Color(0xFF16A34A))
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}