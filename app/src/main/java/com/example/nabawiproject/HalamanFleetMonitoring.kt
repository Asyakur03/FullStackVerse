@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST")

package com.example.nabawiproject

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.firestore.FirebaseFirestore
import com.google.maps.android.compose.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

// ==============================================
// Data Model (Di-rename agar tidak konflik)
// ==============================================
data class FleetModelKaryawan(
    val idUser: String = "",
    val nama: String = "",
    val email: String = "",
    val posisi: String = "",
    val deviceId: String = ""
)

data class FleetTeknisiLive(
    val idUser: String = "",
    val nama: String = "",
    val role: String = "",
    val lat: Double = -6.2088,
    val lng: Double = 106.8456,
    val speedKmH: Float = 0f,
    val heading: Float = 0f,
    val totalJarakMeter: Float = 0f,
    val status: String = "DIAM",
    val updateTerakhir: String = ""
)

// ==============================================
// Warna Pin & Indikator
// ==============================================
private val listWarnaPinFleet = listOf(
    BitmapDescriptorFactory.HUE_RED,
    BitmapDescriptorFactory.HUE_BLUE,
    BitmapDescriptorFactory.HUE_GREEN,
    BitmapDescriptorFactory.HUE_YELLOW,
    BitmapDescriptorFactory.HUE_ORANGE,
    BitmapDescriptorFactory.HUE_CYAN,
    BitmapDescriptorFactory.HUE_MAGENTA,
    BitmapDescriptorFactory.HUE_ROSE,
    BitmapDescriptorFactory.HUE_VIOLET,
    BitmapDescriptorFactory.HUE_AZURE
)

private val listWarnaTeksFleet = listOf(
    Color(0xFFDC2626), Color(0xFF2563EB), Color(0xFF16A34A),
    Color(0xFFCA8A04), Color(0xFFEA580C), Color(0xFF0891B2),
    Color(0xFFDB2777), Color(0xFFE11D48), Color(0xFF7C3AED), Color(0xFF0284C7)
)

// ==============================================
// Halaman Utama
// ==============================================
@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanFleetMonitoring(
    idUserTerlogin: String,
    namaUser: String,
    posisiUser: String,
    kembaliKeDashboard: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    val roleUpper = posisiUser.uppercase()
    val adalahITDev = roleUpper.contains("IT") || roleUpper.contains("DEVELOPMENT")
    val adalahCEOatauPM = roleUpper.contains("CEO") || roleUpper.contains("PM") || roleUpper.contains("PROJECT MANAGER")

    var tabUtama by remember { mutableIntStateOf(0) }
    var kueriCari by remember { mutableStateOf("") }
    var sedangMuat by remember { mutableStateOf(false) }

    // Memperbaiki "Cannot infer type" dengan memberikan tipe <FleetModelKaryawan> secara eksplisit
    var daftarSemuaKaryawan by remember { mutableStateOf<List<FleetModelKaryawan>>(emptyList()) }
    var daftarLokasiRealtime by remember { mutableStateOf<List<FleetTeknisiLive>>(emptyList()) }

    val petaWarnaUser = remember { mutableStateMapOf<String, Int>() }

    var kecepatanSaya by remember { mutableFloatStateOf(0f) }
    var jarakTempuhSaya by remember { mutableFloatStateOf(0f) }
    var lokasiTerakhir by remember { mutableStateOf<Location?>(null) }

    val posisiPeta = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(-6.2088, 106.8456), 11f) }

    fun startForegroundService() {
        val intent = Intent(context, LocationForegroundService::class.java)
        ContextCompat.startForegroundService(context, intent)
    }

    val lokasiClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val lokasiCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(hasil: LocationResult) {
                hasil.lastLocation?.let { lokasi ->
                    val kecepatanKm = lokasi.speed * 3.6f
                    kecepatanSaya = kecepatanKm
                    if (lokasiTerakhir != null) { jarakTempuhSaya += lokasiTerakhir!!.distanceTo(lokasi) }
                    lokasiTerakhir = lokasi
                }
            }
        }
    }

    fun ambilSemuaKaryawan() {
        sedangMuat = true
        db.collection("users").get()
            .addOnSuccessListener { hasil ->
                val daftar = hasil.documents.mapIndexed { idx, d ->
                    val id = d.id
                    if (!petaWarnaUser.containsKey(id)) { petaWarnaUser[id] = idx % listWarnaPinFleet.size }
                    FleetModelKaryawan(
                        idUser = id,
                        nama = d.getString("nama") ?: d.getString("email") ?: "Tanpa Nama",
                        email = d.getString("email") ?: "",
                        posisi = d.getString("posisi") ?: "Karyawan",
                        deviceId = d.getString("deviceAndroidId") ?: ""
                    )
                }
                daftarSemuaKaryawan = daftar

                daftar.forEach { k ->
                    db.collection("live_fleet").document(k.idUser).get()
                        .addOnSuccessListener { dok ->
                            if (!dok.exists()) {
                                db.collection("live_fleet").document(k.idUser).set(
                                    hashMapOf("idUser" to k.idUser, "nama" to k.nama, "role" to k.posisi, "lat" to -6.2088, "lng" to 106.8456, "speedKmH" to 0f, "heading" to 0f, "totalJarakMeter" to 0f, "status" to "DIAM", "updateTerakhir" to "-")
                                )
                            }
                        }
                }
            }
            .addOnCompleteListener { sedangMuat = false }
    }

    val izinLokasi = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) { startForegroundService() }
    }

    LaunchedEffect(Unit) {
        val sudahAdaIzin = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!sudahAdaIzin) {
            val izinList = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { izinList.add(Manifest.permission.POST_NOTIFICATIONS) }
            izinLokasi.launch(izinList.toTypedArray())
        } else {
            startForegroundService()
        }

        lokasiClient.requestLocationUpdates(LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 2000L).build(), lokasiCallback, Looper.getMainLooper())
        ambilSemuaKaryawan()

        db.collection("live_fleet").addSnapshotListener { snap, _ ->
            val semua = snap?.documents?.mapIndexed { idx, d ->
                val id = d.id
                if (!petaWarnaUser.containsKey(id)) { petaWarnaUser[id] = idx % listWarnaPinFleet.size }
                FleetTeknisiLive(
                    idUser = id,
                    nama = d.getString("nama") ?: "",
                    role = d.getString("role") ?: "",
                    lat = d.getDouble("lat") ?: 0.0,
                    lng = d.getDouble("lng") ?: 0.0,
                    speedKmH = d.getDouble("speedKmH")?.toFloat() ?: 0f,
                    heading = d.getDouble("heading")?.toFloat() ?: 0f,
                    totalJarakMeter = d.getDouble("totalJarakMeter")?.toFloat() ?: 0f,
                    status = d.getString("status") ?: "DIAM",
                    updateTerakhir = d.getString("updateTerakhir") ?: "-"
                )
            } ?: emptyList()

            daftarLokasiRealtime = when {
                adalahITDev -> semua
                adalahCEOatauPM -> semua.filter { !it.role.uppercase().contains("IT") }
                else -> emptyList()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { lokasiClient.removeLocationUpdates(lokasiCallback) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GPS FLEET MONITORING", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White) } },
                actions = {
                    if (adalahITDev || adalahCEOatauPM) {
                        IconButton(onClick = { ambilSemuaKaryawan() }, enabled = !sedangMuat) {
                            if (sedangMuat) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            else Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F172A), titleContentColor = Color.White)
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC)).padding(paddingValues)) {
            if (adalahITDev || adalahCEOatauPM) {
                TabRow(selectedTabIndex = tabUtama, containerColor = Color.White) {
                    Tab(selected = tabUtama == 0, onClick = { tabUtama = 0 }, text = { Text("🗺️ PETA", fontSize = 12.sp, fontWeight = FontWeight.Bold) })
                    Tab(selected = tabUtama == 1, onClick = { tabUtama = 1 }, text = { Text("👥 DAFTAR", fontSize = 12.sp, fontWeight = FontWeight.Bold) })
                    Tab(selected = tabUtama == 2, onClick = { tabUtama = 2 }, text = { Text("📊 STATISTIK", fontSize = 12.sp, fontWeight = FontWeight.Bold) })
                }

                when (tabUtama) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            OutlinedTextField(value = kueriCari, onValueChange = { kueriCari = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari") }, placeholder = { Text("Cari nama karyawan...") }, shape = RoundedCornerShape(12.dp))
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                GoogleMap(modifier = Modifier.fillMaxSize(), cameraPositionState = posisiPeta, properties = MapProperties(isMyLocationEnabled = true)) {
                                    daftarLokasiRealtime.filter { it.nama.contains(kueriCari, ignoreCase = true) && it.lat != 0.0 && it.lng != 0.0 }.forEach { lokasi ->
                                        val indexWarna = petaWarnaUser[lokasi.idUser] ?: (lokasi.idUser.hashCode().and(0x7FFFFFFF) % listWarnaPinFleet.size)
                                        val hueWarna = listWarnaPinFleet[indexWarna]
                                        Marker(state = rememberMarkerState(position = LatLng(lokasi.lat, lokasi.lng)), title = lokasi.nama, snippet = buildString { append("${lokasi.role} | "); append("${lokasi.speedKmH.toInt()} Km/J | "); append(lokasi.status) }, icon = BitmapDescriptorFactory.defaultMarker(hueWarna))
                                    }
                                }

                                if (daftarLokasiRealtime.isNotEmpty()) {
                                    Card(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).widthIn(max = 160.dp), colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.93f)), elevation = CardDefaults.cardElevation(4.dp), shape = RoundedCornerShape(8.dp)) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text("Legenda", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
                                            daftarLokasiRealtime.filter { it.nama.contains(kueriCari, ignoreCase = true) }.take(8).forEach { lokasi ->
                                                val idx = petaWarnaUser[lokasi.idUser] ?: (lokasi.idUser.hashCode().and(0x7FFFFFFF) % listWarnaTeksFleet.size)
                                                val warnaTeks = listWarnaTeksFleet[idx]
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                                    Box(modifier = Modifier.size(10.dp).background(warnaTeks, shape = RoundedCornerShape(2.dp)))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(text = lokasi.nama.split(" ").firstOrNull() ?: lokasi.nama, fontSize = 10.sp, maxLines = 1)
                                                }
                                            }
                                            if (daftarLokasiRealtime.size > 8) { Text("+${daftarLokasiRealtime.size - 8} lainnya", fontSize = 9.sp, color = Color.Gray) }
                                        }
                                    }
                                }
                            }

                            LazyColumn(modifier = Modifier.height(180.dp).background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                items(daftarLokasiRealtime) { data ->
                                    val idx = petaWarnaUser[data.idUser] ?: (data.idUser.hashCode().and(0x7FFFFFFF) % listWarnaTeksFleet.size)
                                    val warnaTeks = listWarnaTeksFleet[idx]

                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(12.dp).background(warnaTeks, shape = RoundedCornerShape(3.dp)))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(text = data.nama, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(text = "${data.role} | Update: ${data.updateTerakhir}", fontSize = 11.sp, color = Color.Gray)
                                            }
                                        }
                                        Text(text = "${data.speedKmH.toInt()} Km/J", fontWeight = FontWeight.Bold, color = if (data.speedKmH > 40) Color.Red else Color(0xFF16A34A))
                                    }
                                    HorizontalDivider(thickness = 0.5.dp)
                                }
                            }
                        }
                    }
                    1 -> {
                        val daftarTampil = when {
                            adalahITDev -> daftarSemuaKaryawan
                            adalahCEOatauPM -> daftarSemuaKaryawan.filter { !it.posisi.uppercase().contains("IT") }
                            else -> emptyList()
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            items(daftarTampil) { karyawan ->
                                val idx = petaWarnaUser[karyawan.idUser] ?: (karyawan.idUser.hashCode().and(0x7FFFFFFF) % listWarnaTeksFleet.size)
                                val warnaTeks = listWarnaTeksFleet[idx]
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(14.dp).background(warnaTeks, shape = RoundedCornerShape(3.dp)))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(text = karyawan.nama, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(text = karyawan.email, fontSize = 12.sp, color = Color.Gray)
                                            }
                                        }
                                        Text(text = karyawan.posisi, color = Color(0xFF0052CC), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        val totalPengguna = daftarLokasiRealtime.size
                        val sedangBergerak = daftarLokasiRealtime.count { it.status != "DIAM" }
                        val kecepatanTertinggi = daftarLokasiRealtime.maxOfOrNull { it.speedKmH } ?: 0f
                        val userTercepat = daftarLokasiRealtime.maxByOrNull { it.speedKmH }?.nama ?: "-"
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(text = "📊 RINGKASAN MONITORING", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(bottom = 8.dp))
                            Card(modifier = Modifier.fillMaxWidth()) { Row(modifier = Modifier.padding(20.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(text = "Total Pengguna Terpantau", fontSize = 14.sp); Text(text = "$totalPengguna Orang", fontWeight = FontWeight.Bold, color = Color(0xFF2563EB)) } }
                            Card(modifier = Modifier.fillMaxWidth()) { Row(modifier = Modifier.padding(20.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(text = "Sedang Bergerak", fontSize = 14.sp); Text(text = "$sedangBergerak Orang", fontWeight = FontWeight.Bold, color = Color(0xFF16A34A)) } }
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(text = "Kecepatan Tertinggi", fontSize = 14.sp); Text(text = "${kecepatanTertinggi.toInt()} Km/J", fontWeight = FontWeight.Bold, color = if (kecepatanTertinggi > 60) Color.Red else Color(0xFF0052CC)) }
                                    Text(text = "oleh: $userTercepat", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                            Text(text = "Detail Per Karyawan", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(daftarLokasiRealtime) { data ->
                                    val idx = petaWarnaUser[data.idUser] ?: (data.idUser.hashCode().and(0x7FFFFFFF) % listWarnaTeksFleet.size)
                                    val warnaTeks = listWarnaTeksFleet[idx]
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(12.dp).background(warnaTeks, shape = RoundedCornerShape(3.dp)))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(data.nama, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text("${data.role} | ${(data.totalJarakMeter / 1000f).let { "%.1f".format(it) }} Km", fontSize = 11.sp, color = Color.Gray)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("${data.speedKmH.toInt()} Km/J", fontWeight = FontWeight.Bold, color = if (data.speedKmH > 40) Color.Red else Color(0xFF16A34A), fontSize = 12.sp)
                                                Text(data.status, fontSize = 10.sp, color = if (data.status == "BERJALAN") Color(0xFF16A34A) else Color.Gray)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFDCFCE7))) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "📡 PELACAKAN AKTIF", fontWeight = FontWeight.ExtraBold, color = Color(0xFF16A34A), fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(text = "${kecepatanSaya.toInt()} Km/Jam", fontSize = 36.sp, fontWeight = FontWeight.Black, color = Color(0xFF166534))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Jarak Tempuh: ${(jarakTempuhSaya / 1000f).roundToInt()} Km", fontSize = 14.sp, color = Color.DarkGray)
                            Text(text = "Pembaruan otomatis setiap 1 detik", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF))) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = "Info", tint = Color(0xFF1D4ED8))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = "Pelacakan berjalan otomatis di latar belakang dan tidak dapat dimatikan selama jam kerja.", color = Color(0xFF1E40AF), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}