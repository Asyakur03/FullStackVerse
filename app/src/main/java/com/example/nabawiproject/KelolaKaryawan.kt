package com.example.nabawiproject

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore

// Model Data Penampung (Di-rename agar tidak ada namespace error)
data class DataKelolaKaryawan(
    val idKaryawan: String = "",
    val nama: String = "",
    val posisi: String = "",
    val namaTeam: String = "",
    val email: String = "",
    val noHp: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanKelolaKaryawan(posisiKaryawan: String, kembaliKeDashboard: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    val jabatanUpper = posisiKaryawan.uppercase()
    val isBisaEditHapus = jabatanUpper.contains("ADMIN") || jabatanUpper.contains("IT") || jabatanUpper.contains("PM") || jabatanUpper.contains("MANAGER")

    // Error list diselesaikan dengan menggunakan tipe class baru
    var listKaryawan by remember { mutableStateOf<List<DataKelolaKaryawan>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    var showDialogEdit by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf("") }
    var editNama by remember { mutableStateOf("") }
    var editPosisi by remember { mutableStateOf("") }
    var editTeam by remember { mutableStateOf("") }
    var editNoHp by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        db.collection("users").addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                isLoading = false
                return@addSnapshotListener
            }
            val temp = mutableListOf<DataKelolaKaryawan>()
            for (doc in snapshot.documents) {
                temp.add(
                    DataKelolaKaryawan(
                        idKaryawan = doc.getString("idKaryawan") ?: doc.id,
                        nama = doc.getString("nama") ?: "",
                        posisi = doc.getString("posisi") ?: "",
                        namaTeam = doc.getString("namaTeam") ?: "",
                        email = doc.getString("email") ?: "",
                        noHp = doc.getString("noHp") ?: ""
                    )
                )
            }
            listKaryawan = temp
            isLoading = false
        }
    }

    if (showDialogEdit) {
        AlertDialog(
            onDismissRequest = { showDialogEdit = false },
            title = { Text("Edit Data Karyawan", fontWeight = FontWeight.Bold, color = Color(0xFF0052CC)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editId, onValueChange = {}, label = { Text("ID Karyawan") }, readOnly = true, enabled = false, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editNama, onValueChange = { editNama = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editPosisi, onValueChange = { editPosisi = it }, label = { Text("Jabatan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editTeam, onValueChange = { editTeam = it }, label = { Text("Kelompok Team") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editNoHp, onValueChange = { editNoHp = it }, label = { Text("No. WhatsApp") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updateData = mapOf("nama" to editNama, "posisi" to editPosisi, "namaTeam" to editTeam, "noHp" to editNoHp)
                        db.collection("users").document(editId).update(updateData).addOnSuccessListener {
                            Toast.makeText(context, "Data berhasil di-update!", Toast.LENGTH_SHORT).show()
                            showDialogEdit = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC))
                ) { Text("Simpan Perubahan") }
            },
            dismissButton = { TextButton(onClick = { showDialogEdit = false }) { Text("Batal") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if(isBisaEditHapus) "A. KELOLA DATA KARYAWAN (ADMIN)" else "A. DAFTAR KONTAK KARYAWAN", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0052CC), titleContentColor = Color.White)
            )
        }
    ) { pv ->
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).padding(pv).padding(16.dp)) {
            Surface(color = Color(0xFFE0F2FE), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text(
                    text = if(isBisaEditHapus) "Sistem mendeteksi Anda sebagai Admin/PM. Fitur Edit dan Hapus Data terbuka penuh." else "Anda masuk sebagai Staff/Teknisi. Anda hanya dapat melihat kontak karyawan lain.",
                    fontWeight = FontWeight.SemiBold, color = Color(0xFF0284C7), modifier = Modifier.padding(12.dp), fontSize = 12.sp
                )
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFF0052CC)) }
            } else if (listKaryawan.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Belum ada data karyawan terdaftar.", color = Color.Gray) }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(listKaryawan) { kar ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(40.dp).background(Color(0xFF0052CC), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, contentDescription = null, tint = Color.White) }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(kar.nama, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                                        Text("${kar.idKaryawan} | ${kar.posisi}", fontSize = 12.sp, color = Color.Gray)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Email: ${kar.email}", fontSize = 12.sp, color = Color.DarkGray)
                                Text("No. HP: ${kar.noHp}", fontSize = 12.sp, color = Color.DarkGray)
                                Text("Team: ${kar.namaTeam}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0052CC))

                                if (isBisaEditHapus) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFFF1F5F9))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Button(
                                            onClick = {
                                                editId = kar.idKaryawan; editNama = kar.nama; editPosisi = kar.posisi; editTeam = kar.namaTeam; editNoHp = kar.noHp; showDialogEdit = true
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), modifier = Modifier.height(35.dp)
                                        ) { Icon(Icons.Default.Edit, null, modifier = Modifier.size(14.dp)); Spacer(modifier = Modifier.width(4.dp)); Text("Edit", fontSize = 11.sp) }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Button(
                                            onClick = {
                                                db.collection("users").document(kar.idKaryawan).delete().addOnSuccessListener { Toast.makeText(context, "Karyawan ${kar.nama} dihapus!", Toast.LENGTH_SHORT).show() }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), modifier = Modifier.height(35.dp)
                                        ) { Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp)); Spacer(modifier = Modifier.width(4.dp)); Text("Hapus", fontSize = 11.sp) }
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