package com.example.nabawiproject

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class TiketJaringan(
    val idTiket: String,
    val judulGangguan: String,
    val prioritas: String,
    val status: String,
    val teknisi: String,
    val tanggal: String,
    val ratingKepuasan: Int,
    val durasiResolusiMenit: Int
)

data class PerformaTeknisi(
    val nama: String,
    val tiketSelesai: Int,
    val rataRating: Double,
    val slaTerpenuhiPersen: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanDashboardTiket(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 🟢 FIX: Variabel lokal disarankan menggunakan huruf kecil (camelCase)
    val urlWebAppAppsScript = "URL APP SPRIPT"

    val daftarTiketMurni = remember { mutableStateListOf<TiketJaringan>() }
    var sedangLoadingData by remember { mutableStateOf(false) }

    var filterTahunPilihan by remember { mutableStateOf("Semua Tahun") }
    var urutanTerbaru by remember { mutableStateOf(true) }

    var dialogDetailSLA by remember { mutableStateOf(false) }
    var dialogDetailTeknisi by remember { mutableStateOf(false) }
    var dialogDetailStatus by remember { mutableStateOf<String?>(null) }

    val muatDataDariGoogleSheet: () -> Unit = {
        sedangLoadingData = true
        scope.launch(Dispatchers.IO) {
            try {
                val urlMurni = "$urlWebAppAppsScript?action=read_tiket"
                var conn: HttpURLConnection
                var statusRespon: Int
                var urlObj = URL(urlMurni)

                var redirectMaksimal = 3
                while (redirectMaksimal > 0) {
                    conn = urlObj.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 10000
                    conn.readTimeout = 10000
                    conn.instanceFollowRedirects = false

                    statusRespon = conn.responseCode

                    // 🟢 FIX: HTTP_MOVED_TEMP sudah berarti 302, jadi pengecekan 302 dihapus
                    if (statusRespon == HttpURLConnection.HTTP_MOVED_TEMP || statusRespon == HttpURLConnection.HTTP_MOVED_PERM) {
                        val lokasiBaruUrl = conn.getHeaderField("Location")
                        urlObj = URL(lokasiBaruUrl)
                        redirectMaksimal--
                        continue
                    }

                    if (statusRespon == HttpURLConnection.HTTP_OK) {
                        val reader = BufferedReader(InputStreamReader(conn.inputStream))
                        val response = StringBuilder()
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            response.append(line)
                        }
                        reader.close()

                        val jsonArray = JSONArray(response.toString())
                        withContext(Dispatchers.Main) {
                            daftarTiketMurni.clear()
                            for (i in 0 until jsonArray.length()) {
                                val obj = jsonArray.getJSONObject(i)
                                daftarTiketMurni.add(
                                    TiketJaringan(
                                        idTiket = obj.optString("noTiket", "-"),
                                        judulGangguan = obj.optString("judulGangguan", "-"),
                                        prioritas = obj.optString("prioritas", "Medium"),
                                        status = obj.optString("status", "Open"),
                                        teknisi = obj.optString("teknisi", "-"),
                                        tanggal = obj.optString("tanggal", "2026-06-23"),
                                        ratingKepuasan = obj.optInt("ratingKepuasan", 5),
                                        durasiResolusiMenit = obj.optInt("durasiResolusiMenit", 45)
                                    )
                                )
                            }
                            sedangLoadingData = false
                        }
                        return@launch
                    }
                    redirectMaksimal--
                }
                withContext(Dispatchers.Main) { sedangLoadingData = false }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    sedangLoadingData = false
                    Log.e("NNI_SHEET", "Crash: ${e.message}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        muatDataDariGoogleSheet()
    }

    val tiketDifilterTahun = daftarTiketMurni.filter {
        if (filterTahunPilihan == "Semua Tahun") true
        else it.tanggal.startsWith(filterTahunPilihan)
    }

    val totalTiket = tiketDifilterTahun.size
    val totalSelesai = tiketDifilterTahun.count { it.status == "Selesai" }
    val totalOpen = tiketDifilterTahun.count { it.status == "Open" }
    val totalPengerjaan = tiketDifilterTahun.count { it.status == "Pengerjaan" }
    val totalEskalasi = tiketDifilterTahun.count { it.status == "Eskalasi" }

    val rataResolusi = if (totalSelesai > 0) tiketDifilterTahun.filter { it.status == "Selesai" }.map { it.durasiResolusiMenit }.average().toInt() else 0
    val rataRating = if (totalSelesai > 0) tiketDifilterTahun.filter { it.status == "Selesai" }.map { it.ratingKepuasan }.average() else 0.0

    val listTeknisiDinamis = remember(daftarTiketMurni) {
        daftarTiketMurni.filter { it.status == "Selesai" || it.status == "Eskalasi" }
            .groupBy { it.teknisi }
            .map { (namaTeknisi, tiketList) ->
                val selesai = tiketList.count { it.status == "Selesai" }
                val totalKasus = tiketList.size
                val avgRating = if (selesai > 0) tiketList.filter { it.status == "Selesai" }.map { it.ratingKepuasan }.average() else 0.0
                val slaPersen = if (totalKasus > 0) (selesai * 100 / totalKasus) else 0
                PerformaTeknisi(namaTeknisi, selesai, avgRating, slaPersen)
            }.sortedByDescending { it.tiketSelesai }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Laporan Jaringan Engine (Google Sheet)", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                navigationIcon = {
                    // 🟢 FIX: Menggunakan Icons.AutoMirrored
                    IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White) }
                },
                actions = {
                    IconButton(onClick = { muatDataDariGoogleSheet() }) { Icon(Icons.Default.Refresh, null, tint = Color.White) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0052CC), titleContentColor = Color.White)
            )
        }
    ) { paddingValues ->
        if (sedangLoadingData) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF0052CC))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).padding(paddingValues).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Periode Sheet:", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Semua Tahun", "2026", "2025").forEach { tahun ->
                                    FilterChip(
                                        selected = filterTahunPilihan == tahun,
                                        onClick = { filterTahunPilihan = tahun },
                                        label = { Text(tahun, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        onClick = { dialogDetailSLA = true },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("ANALISIS KINERJA SLA", color = Color(0xFF94A3B8), fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("$totalTiket Kasus", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Text("Total di Google Sheet", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${if(totalTiket > 0) (totalSelesai * 100 / totalTiket) else 0}%", color = Color(0xFF4ADE80), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Text("Target SLA Terpenuhi", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFF334155))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("$rataResolusi Menit", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Rata Waktu Selesai", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    // 🟢 FIX: Menggunakan Locale.getDefault() pada String Format
                                    Text(String.format(Locale.getDefault(), "%.1f ⭐", rataRating), color = Color(0xFFFBBF24), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Rating Kepuasan User", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Status Tiket Saat Ini (Klik Detail)", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BoxStatus(judul = "Open", jumlah = totalOpen, warna = Color(0xFF3B82F6), modifier = Modifier.weight(1f).clickable { dialogDetailStatus = "Open" })
                        BoxStatus(judul = "Proses", jumlah = totalPengerjaan, warna = Color(0xFFF59E0B), modifier = Modifier.weight(1f).clickable { dialogDetailStatus = "Pengerjaan" })
                        BoxStatus(judul = "Selesai", jumlah = totalSelesai, warna = Color(0xFF10B981), modifier = Modifier.weight(1f).clickable { dialogDetailStatus = "Selesai" })
                        BoxStatus(judul = "Eskalasi", jumlah = totalEskalasi, warna = Color(0xFFEF4444), modifier = Modifier.weight(1f).clickable { dialogDetailStatus = "Eskalasi" })
                    }
                }

                item {
                    Card(
                        onClick = { dialogDetailTeknisi = true },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBox, contentDescription = null, tint = Color(0xFF0052CC), modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Rapor Penilaian Kinerja Teknisi", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                Text("Nilai kepuasan dari tiket berstatus Close", fontSize = 11.sp, color = Color(0xFF64748B))
                            }
                            // 🟢 FIX: Menggunakan Icons.AutoMirrored
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8))
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Daftar Live Laporan Jaringan", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontSize = 14.sp)
                        Row(
                            modifier = Modifier.background(Color(0xFFE2E8F0), RoundedCornerShape(8.dp)).clickable { urutanTerbaru = !urutanTerbaru }.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(if(urutanTerbaru) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if(urutanTerbaru) "Terbaru" else "Terlama", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                        }
                    }
                }

                val tiketUrut = if (urutanTerbaru) {
                    tiketDifilterTahun.sortedByDescending { it.tanggal }
                } else {
                    tiketDifilterTahun.sortedBy { it.tanggal }
                }

                if (tiketUrut.isEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFFEE2E2), RoundedCornerShape(12.dp))) {
                            Column(modifier = Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.LayersClear, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Data Kosong / Terhapus", fontWeight = FontWeight.Bold, color = Color(0xFF991B1B), fontSize = 14.sp)
                                Text("Seluruh kolom/baris di Google Sheet Laporan_Jaringan sedang kosong.", textAlign = TextAlign.Center, color = Color(0xFF991B1B), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                } else {
                    items(tiketUrut, key = { it.idTiket }) { tiket ->
                        ItemTiketDashboard(
                            tiket = tiket,
                            onDeleteClick = {
                                val targetId = tiket.idTiket
                                daftarTiketMurni.remove(tiket)

                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val paramString = "action=delete&idTiket=" + URLEncoder.encode(targetId, "UTF-8")
                                        val urlObj = URL("$urlWebAppAppsScript?$paramString")
                                        val deleteConn = urlObj.openConnection() as HttpURLConnection
                                        deleteConn.requestMethod = "POST"
                                        deleteConn.connectTimeout = 6000

                                        val responseCode = deleteConn.responseCode
                                        withContext(Dispatchers.Main) {
                                            if (responseCode == HttpURLConnection.HTTP_OK) {
                                                Toast.makeText(context, "Sukses Terhapus dari Google Sheet!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    } catch (_: Exception) {}
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // --- POP-UP MODAL DIALOG DETAIL TEKNISI ---
    if (dialogDetailTeknisi) {
        AlertDialog(
            onDismissRequest = { dialogDetailTeknisi = false },
            title = { Text("Peringkat Teknisi (Google Sheet)", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (listTeknisiDinamis.isEmpty()) {
                        Text("Tidak ada data teknisi yang berhasil melakukan close tiket.", fontSize = 12.sp, color = Color.Gray)
                    } else {
                        listTeknisiDinamis.forEach { tek ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(tek.nama, fontWeight = FontWeight.Bold, color = Color(0xFF0052CC), fontSize = 13.sp)
                                    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Tiket Sukses (Close): ${tek.tiketSelesai}", fontSize = 11.sp)
                                        Text("SLA: ${tek.slaTerpenuhiPersen}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                                    }
                                    // 🟢 FIX: Menggunakan Locale.getDefault() pada String Format
                                    Text(String.format(Locale.getDefault(), "Skor Kepuasan: %.1f / 5.0 ⭐", tek.rataRating), fontSize = 11.sp, color = Color(0xFFF59E0B))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialogDetailTeknisi = false }) { Text("Kembali") } }
        )
    }

    // --- POP-UP MODAL DIALOG TARGET SLA ---
    if (dialogDetailSLA) {
        AlertDialog(
            onDismissRequest = { dialogDetailSLA = false },
            title = { Text("Detail Kontrak Batas SLA NNI", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• High Priority: Maksimal 2 Jam resolusi pengerjaan.")
                    Text("• Medium Priority: Maksimal 6 Jam resolusi pengerjaan.")
                    Text("• Low Priority: Maksimal 24 Jam resolusi pengerjaan.")
                }
            },
            confirmButton = { TextButton(onClick = { dialogDetailSLA = false }) { Text("Tutup") } }
        )
    }

    // --- POP-UP MODAL DIALOG RINCIAN STATUS KELOMPOK ---
    if (dialogDetailStatus != null) {
        val statusYangDipilih = dialogDetailStatus!!
        val listTiketStatus = tiketDifilterTahun.filter { it.status == statusYangDipilih }

        AlertDialog(
            onDismissRequest = { dialogDetailStatus = null },
            title = { Text("Status Kelompok: $statusYangDipilih", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Box(modifier = Modifier.heightIn(max = 260.dp)) {
                    if (listTiketStatus.isEmpty()) {
                        Text("Tidak ada tiket dengan status ini di Google Sheet kawan.", fontSize = 12.sp, color = Color.Gray)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listTiketStatus) { tkt -> Text("• [${tkt.idTiket}] ${tkt.judulGangguan} - Teknisi: ${tkt.teknisi}", fontSize = 12.sp) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialogDetailStatus = null }) { Text("Tutup") } }
        )
    }
}

@Composable
fun BoxStatus(judul: String, jumlah: Int, warna: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = modifier.border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(judul, fontSize = 11.sp, color = Color(0xFF64748B), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "$jumlah", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = warna)
        }
    }
}

@Composable
fun ItemTiketDashboard(tiket: TiketJaringan, onDeleteClick: () -> Unit) {
    val warnaStatus = when(tiket.status) {
        "Open" -> Color(0xFF3B82F6)
        "Pengerjaan" -> Color(0xFFF59E0B)
        "Selesai" -> Color(0xFF10B981)
        else -> Color(0xFFEF4444)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tiket.idTiket, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF64748B))
                    Text(tiket.tanggal, fontSize = 11.sp, color = Color.Gray)
                    Box(modifier = Modifier.background(warnaStatus.copy(alpha = 0.1f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text(tiket.status, color = warnaStatus, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(tiket.judulGangguan, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0F172A))
                Text("Teknisi: ${tiket.teknisi} | Prioritas: ${tiket.prioritas}", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 2.dp))
            }
            IconButton(onClick = onDeleteClick) { Icon(Icons.Default.Delete, null, tint = Color(0xFFEF4444)) }
        }
    }
}