package com.example.nabawiproject

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanRegistrasiPelangganBaru(kembaliKeDashboard: () -> Unit) {
    val context = LocalContext.current
    var idPelanggan by remember { mutableStateOf("CUST-2026-991") }
    var namaPelanggan by remember { mutableStateOf("Ahmad Subarjo") }
    var perusahaan by remember { mutableStateOf("PT. Maju Sentosa") }
    var noHp by remember { mutableStateOf("081299881122") }
    var email by remember { mutableStateOf("info@majusentosa.com") }
    var alamatPasang by remember { mutableStateOf("Ruko Skena Blok B12, Jakarta") }

    Scaffold(topBar = { TopAppBar(title = { Text("REGISTRASI PELANGGAN BARU", fontWeight = FontWeight.Bold, fontSize = 14.sp) }, navigationIcon = { IconButton(onClick = kembaliKeDashboard) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFEC4899), titleContentColor = Color.White)) }) { pv ->
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).padding(pv).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = idPelanggan, onValueChange = { idPelanggan = it }, label = { Text("ID Pelanggan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = namaPelanggan, onValueChange = { namaPelanggan = it }, label = { Text("Nama Pelanggan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = perusahaan, onValueChange = { perusahaan = it }, label = { Text("Perusahaan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No HP") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = alamatPasang, onValueChange = { alamatPasang = it }, label = { Text("Alamat Pasang") }, modifier = Modifier.fillMaxWidth())

                    Button(onClick = { Toast.makeText(context, "Pelanggan Baru Sukses Direkam!", Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)), modifier = Modifier.fillMaxWidth()) {
                        Text("SIMPAN DATA PELANGGAN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}