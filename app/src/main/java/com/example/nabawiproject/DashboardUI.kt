@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST", "LocalVariableName")

package com.example.nabawiproject

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanBerandaUtama(
    namaKaryawan: String,
    posisiKaryawan: String,
    onMenuClick: (String) -> Unit,
    KeHalamanSettings: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val divisiClean = posisiKaryawan.trim().uppercase()
    val isSuperAdmin = divisiClean.contains("HR") || divisiClean.contains("ADMIN") || divisiClean.contains("IT")

    val kalenderSistem = remember { Calendar.getInstance() }
    val namaBulanTahun = remember { SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(kalenderSistem.time) }
    val formatPengecekMerah = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    val deretanHari = remember {
        val list = mutableListOf<Calendar>()
        val tmpCal = Calendar.getInstance()
        tmpCal.add(Calendar.DAY_OF_MONTH, -3)
        for (i in 0..6) {
            val copyCal = tmpCal.clone() as Calendar
            list.add(copyCal)
            tmpCal.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    var daftarTanggalMerah by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val tahunIni = Calendar.getInstance().get(Calendar.YEAR)
                val url = URL("https://dayoffapi.vercel.app/api?year=$tahunIni")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                if (conn.responseCode == 200) {
                    val resp = conn.inputStream.bufferedReader().readText()
                    val arr = JSONArray(resp)
                    val merahList = mutableListOf<String>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        if (obj.getBoolean("is_national_holiday")) merahList.add(obj.getString("tanggal"))
                    }
                    withContext(Dispatchers.Main) { daftarTanggalMerah = merahList }
                }
            } catch (_: Exception) { }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFFF8FAFC)
    ) { pv ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pv)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = Color(0xFF0B132B),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enterprise Network Operations", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(namaKaryawan, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            color = Color(0xFF2563EB).copy(alpha = 0.25f),
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f))
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(6.dp).background(Color(0xFF60A5FA), CircleShape))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(posisiKaryawan, color = Color(0xFFBFDBFE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Surface(
                        onClick = KeHalamanSettings,
                        shape = CircleShape,
                        color = Color(0xFF1E293B),
                        border = BorderStroke(1.5.dp, Color(0xFF475569)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Tune, null, tint = Color.White, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Kalender Kerja Sistem", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF0F172A))
                            Text(namaBulanTahun, fontSize = 12.sp, color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val tglHariIniSistem = kalenderSistem.get(Calendar.DAY_OF_MONTH)

                            deretanHari.forEach { calHarian ->
                                val tanggalAngka = calHarian.get(Calendar.DAY_OF_MONTH)
                                val namaHariSingkat = SimpleDateFormat("EE", Locale("id", "ID")).format(calHarian.time)
                                val tglString = formatPengecekMerah.format(calHarian.time)

                                val isHariIni = (tanggalAngka == tglHariIniSistem)
                                val isMerah = (calHarian.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) || daftarTanggalMerah.contains(tglString)

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(namaHariSingkat, fontSize = 10.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isHariIni) Color(0xFF2563EB) else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tanggalAngka.toString(),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = if (isHariIni) Color.White else if (isMerah) Color(0xFFEF4444) else Color(0xFF1E293B)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isSuperAdmin) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Executive Management Hub", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF0F172A), modifier = Modifier.padding(bottom = 10.dp, start = 4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoCardModern(Modifier.weight(1f), "Kelola Pegawai", "Database & Hak Akses", Icons.Default.ManageAccounts, Color(0xFF7C3AED), Color(0xFFF5F3FF)) { onMenuClick("hr_kelola_karyawan") }
                        BentoCardModern(Modifier.weight(1f), "Approval ACC", "Persetujuan Klaim", Icons.Default.FactCheck, Color(0xFF059669), Color(0xFFECFDF5)) { onMenuClick("hr_approval") }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text("Layanan Mandiri Pegawai", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF0F172A), modifier = Modifier.padding(bottom = 10.dp, start = 4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoCardModern(Modifier.weight(1f), "Live Absen GPS", "Rekam Kehadiran", Icons.Default.LocationOn, Color(0xFF2563EB), Color(0xFFEFF6FF)) { onMenuClick("menu_absen") }
                        BentoCardModern(Modifier.weight(1f), "Live Tracking", "Armada Lapangan", Icons.Default.MyLocation, Color(0xFF4F46E5), Color(0xFFEEF2FF)) { onMenuClick("menu_tracking") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoCardModern(Modifier.weight(1f), "Izin & Sakit", "Lampiran Dokter", Icons.Default.LocalHospital, Color(0xFFE11D48), Color(0xFFFFF1F2)) { onMenuClick("menu_izin") }
                        BentoCardModern(Modifier.weight(1f), "Ajukan Cuti", "Jadwal Tahunan", Icons.Default.EventAvailable, Color(0xFFD97706), Color(0xFFFFFBEB)) { onMenuClick("menu_cuti") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoCardModern(Modifier.weight(1f), "Kasbon Dinamis", "DP & Pelunasan", Icons.Default.RequestQuote, Color(0xFF0D9488), Color(0xFFF0FDFA)) { onMenuClick("menu_kasbon") }
                        BentoCardModern(Modifier.weight(1f), "Reimbursement", "Klaim Nota Bensin", Icons.Default.ReceiptLong, Color(0xFF16A34A), Color(0xFFF0FDF4)) { onMenuClick("menu_reimbursement") }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text("Field Technical Operations", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF0F172A), modifier = Modifier.padding(bottom = 10.dp, start = 4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoCardModern(Modifier.weight(1f), "Log Aset QR", "Gudang & Material", Icons.Default.QrCodeScanner, Color(0xFF0284C7), Color(0xFFF0F9FF)) { onMenuClick("menu_asset") }
                        BentoCardModern(Modifier.weight(1f), "Tiket Jaringan", "Penanganan NOC", Icons.Default.ConfirmationNumber, Color(0xFF9333EA), Color(0xFFF5F3FF)) { onMenuClick("menu_jaringan") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoCardModern(Modifier.weight(1f), "Metrik SLA", "Statistik Kinerja", Icons.Default.AutoGraph, Color(0xFFEA580C), Color(0xFFFFF7ED)) { onMenuClick("menu_sla") }
                        BentoCardModern(Modifier.weight(1f), "Registrasi Cust", "Pemasangan Baru", Icons.Default.PersonAdd, Color(0xFFDB2777), Color(0xFFFDF2F8)) { onMenuClick("menu_pelanggan_baru") }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                val templatePesanBug = "Halo IT Helpdesk NNI! Saya [$namaKaryawan - $posisiKaryawan] ingin melaporkan kendala sistem/aplikasi:\n\nDetail Kendala: \n"
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().clickable {
                        try {
                            val noWa = "6283876014354"
                            uriHandler.openUri("https://api.whatsapp.com/send?phone=$noWa&text=${URLEncoder.encode(templatePesanBug, "UTF-8")}")
                        } catch (_: Exception) { Toast.makeText(context, "WhatsApp tidak terinstal", Toast.LENGTH_SHORT).show() }
                    }
                ) {
                    Row(modifier = Modifier.padding(18.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = Color(0xFF2563EB).copy(alpha = 0.3f), modifier = Modifier.size(46.dp)) {
                            Icon(Icons.Default.SupportAgent, null, tint = Color(0xFF60A5FA), modifier = Modifier.padding(10.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pusat Kendala & Bantuan IT", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            Text("Laporkan bug atau gangguan sistem secara langsung ke tim developer.", color = Color(0xFF94A3B8), fontSize = 11.sp, lineHeight = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF64748B))
                    }
                }

                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }
}

@Composable
fun BentoCardModern(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    bgColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = bgColor, modifier = Modifier.size(38.dp)) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.padding(8.dp))
            }
            Column {
                Text(title, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF0F172A), maxLines = 1)
                Text(subtitle, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = Color(0xFF64748B), maxLines = 1)
            }
        }
    }
}