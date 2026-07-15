package com.example.nabawiproject

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, arrayOf(
                android.Manifest.permission.POST_NOTIFICATIONS,
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ), 101)
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ), 101)
        }

        setContent {
            MaterialTheme {
                Surface(color = Color.White, modifier = Modifier.fillMaxSize()) {
                    NabawiAppNavigation()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NabawiAppNavigation() {
    val context = LocalContext.current

    var screen by remember { mutableStateOf("login") }
    var idUser by remember { mutableStateOf("NNI0005") }
    var namaUser by remember { mutableStateOf("Muhammad Rizki Asyakur") }
    var posisiUser by remember { mutableStateOf("IT Development") }
    var emailUser by remember { mutableStateOf("") }
    var phoneUser by remember { mutableStateOf("") }
    var teamUser by remember { mutableStateOf("Non-Teknis") }
    var fotoProfilUriString by remember { mutableStateOf<String?>(null) }
    var bahasaAplikasi by remember { mutableStateOf("Indonesia") }

    BackHandler(enabled = screen != "login" && screen != "dashboard") { screen = "dashboard" }

    Box(modifier = Modifier.fillMaxSize()) {
        when (screen) {
            "login" -> HalamanLogin(
                bahasa = "Indonesia",
                onLoginSukses = { id: String, n: String, p: String, e: String, ph: String, tm: String ->
                    idUser = id
                    namaUser = n
                    posisiUser = p
                    emailUser = e
                    phoneUser = ph
                    teamUser = tm
                    screen = "dashboard"

                    val sp = context.getSharedPreferences("NNI_STORAGE", Context.MODE_PRIVATE)
                    sp.edit {
                        putString("SAVED_ID", id)
                        putString("SAVED_NAME", n)
                    }

                    val intentGps = Intent(context, LocationForegroundService::class.java)
                    ContextCompat.startForegroundService(context, intentGps)

                    val jb = p.uppercase()
                    if (jb.contains("ADMIN") || jb.contains("PM") || jb.contains("IT") || jb.contains("MANAGER")) {
                        ContextCompat.startForegroundService(
                            context,
                            Intent(context, NotifikasiService::class.java)
                        )
                    }
                },
                KeHalamanSignUp = { screen = "signup" },
                KeHalamanLupaPassword = {}
            )

            "signup" -> HalamanSignUp(KeHalamanLogin = { screen = "login" })

            "dashboard" -> HalamanBerandaUtama(
                namaKaryawan = namaUser,
                posisiKaryawan = posisiUser,
                onMenuClick = { screen = it },
                KeHalamanSettings = { screen = "settings" }
            )

            "hr_kelola_karyawan" -> HalamanKelolaKaryawan(posisiKaryawan = posisiUser, kembaliKeDashboard = { screen = "dashboard" })
            "hr_approval" -> HalamanApprovalCenter(posisiKaryawan = posisiUser, kembaliKeDashboard = { screen = "dashboard" })

            "menu_absen" -> HalamanDashboardAbsensi(
                idKaryawan = idUser,
                namaKaryawan = namaUser,
                kembaliKeDashboard = { screen = "dashboard" },
                keKameraAbsen = { tipe -> screen = "kamera_absen_$tipe" }
            )
            "kamera_absen_MASUK" -> HalamanAbsenCloudBypass(
                idKaryawanTerlogin = idUser,
                namaKaryawanTerlogin = namaUser,
                tipeAbsen = "MASUK",
                onAbsenSuksesComplete = { screen = "dashboard" },
                kembaliKeDashboard = { screen = "menu_absen" }
            )
            "kamera_absen_PULANG" -> HalamanAbsenCloudBypass(
                idKaryawanTerlogin = idUser,
                namaKaryawanTerlogin = namaUser,
                tipeAbsen = "PULANG",
                onAbsenSuksesComplete = { screen = "dashboard" },
                kembaliKeDashboard = { screen = "menu_absen" }
            )

            "menu_izin" -> HalamanFormIzinSakit(namaKaryawanTerlogin = namaUser, kembaliKeDashboard = { screen = "dashboard" })
            "menu_cuti" -> HalamanAjukanCuti(idKaryawan = idUser, namaKaryawan = namaUser, posisiKaryawan = posisiUser, kembaliKeDashboard = { screen = "dashboard" })
            "menu_reimbursement" -> HalamanFormReimbursement(idKaryawan = idUser, namaKaryawan = namaUser, posisiKaryawan = posisiUser, kembaliKeDashboard = { screen = "dashboard" })
            "menu_kasbon" -> HalamanPengajuanKasbon(idKaryawan = idUser, namaKaryawan = namaUser, posisiKaryawan = posisiUser, namaTeamTerkunci = teamUser, kembaliKeDashboard = { screen = "dashboard" })

            "menu_asset" -> HalamanManajemenAsset(namaKaryawanTerlogin = namaUser, posisiKaryawan = posisiUser, kembaliKeDashboard = { screen = "dashboard" })
            "menu_jaringan" -> HalamanLaporanJaringan(namaKaryawanTerlogin = namaUser, idKaryawan = idUser, posisiKaryawan = posisiUser, kembaliKeDashboard = { screen = "dashboard" })
            "menu_sla" -> HalamanDashboardTiket(onBackClick = { screen = "dashboard" })
            "menu_pelanggan_baru" -> HalamanRegistrasiPelangganBaru(kembaliKeDashboard = { screen = "dashboard" })

            "menu_tracking" -> HalamanFleetMonitoring(
                idUserTerlogin = idUser,
                namaUser = namaUser,
                posisiUser = posisiUser,
                kembaliKeDashboard = { screen = "dashboard" }
            )

            "settings" -> HalamanSettingsKaryawan(
                idKaryawan = idUser,
                namaKaryawan = namaUser,
                posisiKaryawan = posisiUser,
                emailKaryawan = emailUser,
                phoneKaryawan = phoneUser,
                fotoProfilUriStr = fotoProfilUriString,
                bahasaSekarang = bahasaAplikasi,
                onBahasaChanged = { bahasaAplikasi = it },
                onFotoChanged = { fotoProfilUriString = it },
                kembaliKeDashboard = { screen = "dashboard" },
                onLogout = { screen = "login" }
            )

            else -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Rute $screen tidak ditemukan", color = Color.Red)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = { screen = "dashboard" }) { Text("Kembali Ke Beranda") }
                }
            }
        }
    }
}