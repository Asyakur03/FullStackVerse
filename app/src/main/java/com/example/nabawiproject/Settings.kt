@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UnusedMaterial3ScaffoldPaddingParameter")

package com.example.nabawiproject

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.scale // 🟢 FIX: Untuk Bitmap.scale KTX
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanSettingsKaryawan(
    idKaryawan: String,
    namaKaryawan: String,
    posisiKaryawan: String,
    emailKaryawan: String,
    phoneKaryawan: String,
    fotoProfilUriStr: String?,
    bahasaSekarang: String,
    onBahasaChanged: (String) -> Unit,
    onFotoChanged: (String) -> Unit,
    kembaliKeDashboard: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()
    BackHandler { kembaliKeDashboard() }

    var notifikasiAktif by remember { mutableStateOf(true) }
    var biometrikAktif by remember { mutableStateOf(false) }

    var fotoBase64 by remember { mutableStateOf<String?>(fotoProfilUriStr) }
    var sedangUploadFoto by remember { mutableStateOf(false) }
    var bukaDialogPilihFoto by remember { mutableStateOf(false) }

    LaunchedEffect(idKaryawan) {
        if (idKaryawan.isNotBlank()) {
            db.collection("users").document(idKaryawan).get().addOnSuccessListener { doc ->
                val fotoCloud = doc.getString("fotoProfilBase64")
                // 🟢 FIX: Memanfaatkan ifBlank sesuai anjuran IDE
                fotoCloud?.ifBlank { null }?.let { validFoto ->
                    fotoBase64 = validFoto
                    onFotoChanged(validFoto)
                }
            }
        }
    }

    val prosesUploadBitmap: (Bitmap) -> Unit = { bmpAsli ->
        sedangUploadFoto = true
        scope.launch(Dispatchers.IO) {
            try {
                // 🟢 FIX: Menggunakan ekstensi .scale() dari KTX
                val bmpKecil = bmpAsli.scale(300, 300)
                val baos = ByteArrayOutputStream()
                bmpKecil.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                val base64Hasil = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT).replace("\n", "")

                db.collection("users").document(idKaryawan).update("fotoProfilBase64", base64Hasil).addOnSuccessListener {
                    sedangUploadFoto = false; fotoBase64 = base64Hasil; onFotoChanged(base64Hasil)
                    Toast.makeText(context, "Foto Profil Permanen Tersimpan!", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) { sedangUploadFoto = false }
        }
    }

    val launcherKamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp -> if (bmp != null) prosesUploadBitmap(bmp) }
    val launcherGaleri = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try { BitmapFactory.decodeStream(context.contentResolver.openInputStream(uri))?.let { prosesUploadBitmap(it) } } catch (_: Exception) {}
        }
    }

    val decodedImageBitmap = remember(fotoBase64) {
        if (fotoBase64.isNullOrBlank()) null
        else try { Base64.decode(fotoBase64, Base64.DEFAULT).let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } } catch (_: Exception) { null }
    }

    if (bukaDialogPilihFoto) {
        AlertDialog(
            onDismissRequest = { bukaDialogPilihFoto = false },
            title = { Text("Perbarui Foto Profil", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text("Pilih metode pengambilan gambar:", fontSize = 13.sp) },
            containerColor = Color.White,
            confirmButton = { TextButton(onClick = { bukaDialogPilihFoto = false; launcherKamera.launch(null) }) { Text("Kamera", fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { bukaDialogPilihFoto = false; launcherGaleri.launch("image/*") }) { Text("Galeri HP") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PENGATURAN & AKUN", fontWeight = FontWeight.Black, fontSize = 14.sp) },
                navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF8FAFC))
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { pv ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pv).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Box(modifier = Modifier.size(96.dp).clip(CircleShape).background(Color(0xFFE2E8F0)).border(2.dp, Color(0xFF2563EB), CircleShape), contentAlignment = Alignment.Center) {
                        if (sedangUploadFoto) CircularProgressIndicator(color = Color(0xFF2563EB), strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                        else if (decodedImageBitmap != null) Image(decodedImageBitmap, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else Icon(Icons.Default.Person, null, modifier = Modifier.size(54.dp), tint = Color(0xFF94A3B8))
                    }
                    Surface(
                        onClick = { bukaDialogPilihFoto = true }, shape = CircleShape, color = Color(0xFF0B132B),
                        modifier = Modifier.size(30.dp).align(Alignment.BottomEnd).border(2.dp, Color.White, CircleShape)
                    ) { Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.padding(6.dp)) }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(namaKaryawan, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Default.Verified, null, tint = Color(0xFF2563EB), modifier = Modifier.size(18.dp))
                }
                Text(posisiKaryawan, fontSize = 13.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {

                // 🟢 FIX: Memanggil fungsi helper dengan nama baru
                GrupPengaturanModern("DATA OPERASIONAL") {
                    ItemPengaturanInfo("ID Karyawan Resmi", idKaryawan)
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ItemPengaturanInfo("Alamat Email", if(emailKaryawan.isNotBlank()) emailKaryawan else "-")
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ItemPengaturanInfo("Nomor WhatsApp", if(phoneKaryawan.isNotBlank()) phoneKaryawan else "-")
                }

                GrupPengaturanModern("PREFERENSI APLIKASI") {
                    ItemPengaturanToggle("Notifikasi Realtime", "Tiket NOC & Approval", Icons.Default.NotificationsActive, Color(0xFF2563EB), notifikasiAktif) { notifikasiAktif = it }
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ItemPengaturanToggle("Login Biometrik", "Sidik Jari / Face ID", Icons.Default.Fingerprint, Color(0xFF10B981), biometrikAktif) { biometrikAktif = it }
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ItemPengaturanKlik("Bahasa Portal", bahasaSekarang, Icons.Default.Language, Color(0xFF8B5CF6)) { }
                }

                GrupPengaturanModern("KEAMANAN AKUN") {
                    ItemPengaturanKlik("Ubah Kata Sandi", "*****", Icons.Default.Lock, Color(0xFFEA580C)) { Toast.makeText(context, "Ganti Sandi Terbuka", Toast.LENGTH_SHORT).show() }
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ItemPengaturanKlik("Versi Sistem NNI", "v2.1 Enterprise", Icons.Default.Info, Color(0xFF64748B)) { }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEE2E2)),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("KELUAR DARI SISTEM", fontWeight = FontWeight.Black, color = Color(0xFFDC2626), fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

// ==========================================================
// 🟢 HELPER KOMPONEN PENGATURAN (SUDAH DI-RENAME & DIPERBAIKI)
// ==========================================================
@Composable
inline fun GrupPengaturanModern(header: String, crossinline content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(header, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF94A3B8), modifier = Modifier.padding(start = 4.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp)),
            elevation = CardDefaults.cardElevation(0.dp)
        ) { Column { content() } }
    }
}

@Composable
fun ItemPengaturanInfo(label: String, valText: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
        Text(valText, fontSize = 13.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ItemPengaturanToggle(title: String, sub: String, icon: ImageVector, color: Color, state: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(10.dp), color = color.copy(alpha = 0.12f), modifier = Modifier.size(36.dp)) { Icon(icon, null, tint = color, modifier = Modifier.padding(7.dp)) }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            Text(sub, fontSize = 11.sp, color = Color(0xFF94A3B8))
        }
        Switch(checked = state, onCheckedChange = onToggle, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF10B981)))
    }
}

@Composable
fun ItemPengaturanKlik(title: String, trailing: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(10.dp), color = color.copy(alpha = 0.12f), modifier = Modifier.size(36.dp)) { Icon(icon, null, tint = color, modifier = Modifier.padding(7.dp)) }
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), modifier = Modifier.weight(1f))
        Text(trailing, fontSize = 12.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(18.dp))
    }
}