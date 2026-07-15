package com.example.nabawiproject

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanLogin(
    bahasa: String,
    onLoginSukses: (id: String, nama: String, posisi: String, email: String, noHp: String, team: String) -> Unit,
    KeHalamanSignUp: () -> Unit,
    KeHalamanLupaPassword: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val sharedPref = remember { context.getSharedPreferences("NNI_STORAGE", Context.MODE_PRIVATE) }

    val statusIngatSaya = sharedPref.getBoolean("INGAT_SAYA", false)
    var ingatSaya by remember { mutableStateOf(statusIngatSaya) }
    var idInput by remember { mutableStateOf(sharedPref.getString("SAVED_ID", "") ?: "") }
    var passwordInput by remember { mutableStateOf(if (statusIngatSaya) sharedPref.getString("SAVED_PASS", "") ?: "" else "") }
    var sedangLoading by remember { mutableStateOf(false) }

    var passwordTerlihat by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding(), contentAlignment = Alignment.Center) {

        Image(
            painter = painterResource(id = R.drawable.bg_login),
            contentDescription = "Background Login",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))

        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {

            Image(painter = painterResource(id = R.drawable.logo_nabawi), contentDescription = "Logo Nabawi", modifier = Modifier.size(100.dp))
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "NABAWI NETWORK INDONESIA", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center,
                style = TextStyle(shadow = Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 8f))
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Menjunjung Tinggi Integritas Dan Saling Menghargai", fontSize = 12.sp, color = Color(0xFFF1F5F9), textAlign = TextAlign.Center,
                style = TextStyle(shadow = Shadow(color = Color.Black, offset = Offset(1f, 1f), blurRadius = 6f))
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(24.dp))) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(text = "Selamat Datang", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(value = idInput, onValueChange = { idInput = it }, placeholder = { Text("ID Karyawan (Cth: NNI0001)") }, leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = passwordInput, onValueChange = { passwordInput = it }, placeholder = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            val image = if (passwordTerlihat) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                            IconButton(onClick = { passwordTerlihat = !passwordTerlihat }) { Icon(imageVector = image, contentDescription = "Tampilkan Password") }
                        },
                        visualTransformation = if (passwordTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = ingatSaya, onCheckedChange = { ingatSaya = it }, colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0052CC)))
                        Text("Simpan ID & Password", fontSize = 13.sp, color = Color(0xFF64748B))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    if (sedangLoading) CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))

                    Button(onClick = {
                        if (idInput.isEmpty() || passwordInput.isEmpty()) return@Button
                        sedangLoading = true
                        db.collection("users").document(idInput).get().addOnSuccessListener { doc ->
                            sedangLoading = false
                            if (doc.exists() && doc.getString("password") == passwordInput) {

                                val namaKaryawanDb = doc.getString("nama") ?: "Karyawan"
                                val posisiKaryawanDb = doc.getString("posisi") ?: "Teknisi"

                                sharedPref.edit().apply {
                                    putString("SAVED_ID", idInput)
                                    putString("SAVED_NAMA", namaKaryawanDb)
                                    putString("SAVED_POSISI", posisiKaryawanDb)

                                    if (ingatSaya) {
                                        putString("SAVED_PASS", passwordInput).putBoolean("INGAT_SAYA", true)
                                    } else {
                                        putString("SAVED_PASS", "").putBoolean("INGAT_SAYA", false)
                                    }
                                }.apply()

                                val teamMurni = doc.getString("namaTeam") ?: "Non-Teknis"
                                onLoginSukses(idInput, namaKaryawanDb, posisiKaryawanDb, doc.getString("email") ?: "-", doc.getString("noHp") ?: "-", teamMurni)
                            } else { Toast.makeText(context, "ID/Password Salah!", Toast.LENGTH_SHORT).show() }
                        }.addOnFailureListener { sedangLoading = false }
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC)), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Login", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            TextButton(
                onClick = KeHalamanSignUp,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(20.dp)).padding(horizontal = 16.dp)
            ) {
                Text("Daftar Akun Baru", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@SuppressLint("HardwareIds")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanSignUp(KeHalamanLogin: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val sharedPref = remember { context.getSharedPreferences("NNI_STORAGE", Context.MODE_PRIVATE) }

    BackHandler { KeHalamanLogin() }

    var generatedId by remember { mutableStateOf("") }

    var namaLengkap by remember { mutableStateOf("") }
    var namaPanggilan by remember { mutableStateOf("") }
    var nikInput by remember { mutableStateOf("") }
    var ttlInput by remember { mutableStateOf("") }
    var jenisKelamin by remember { mutableStateOf("") }
    var agamaInput by remember { mutableStateOf("") }
    var divisiInput by remember { mutableStateOf("") }
    var noHpInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var dropJK by remember { mutableStateOf(false) }
    var dropAgama by remember { mutableStateOf(false) }
    var dropDivisi by remember { mutableStateOf(false) }

    var passwordTerlihat by remember { mutableStateOf(false) }
    var confirmPasswordTerlihat by remember { mutableStateOf(false) }
    var ingatSaya by remember { mutableStateOf(true) }
    var sedangLoading by remember { mutableStateOf(false) }

    val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "Unknown"

    LaunchedEffect(Unit) {
        db.collection("users").get().addOnSuccessListener { result ->
            var maxNum = 0
            for (doc in result.documents) {
                val id = doc.id
                if (id.startsWith("NNI")) {
                    val num = id.removePrefix("NNI").toIntOrNull()
                    if (num != null && num > maxNum) maxNum = num
                }
            }
            val nextNum = maxNum + 1
            generatedId = "NNI" + nextNum.toString().padStart(4, '0')
        }.addOnFailureListener {
            generatedId = "NNI0001"
        }
    }

    Box(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding(), contentAlignment = Alignment.Center) {

        Image(
            painter = painterResource(id = R.drawable.bg_login),
            contentDescription = "Background Sign Up",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)))

        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {

            Text(
                text = "Pendaftaran Karyawan Baru", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                style = TextStyle(shadow = Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 8f))
            )
            Text(
                text = "Silakan lengkapi data diri dengan benar", fontSize = 14.sp, color = Color(0xFFF1F5F9), modifier = Modifier.padding(bottom = 20.dp),
                style = TextStyle(shadow = Shadow(color = Color.Black, offset = Offset(1f, 1f), blurRadius = 6f))
            )

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

                    OutlinedTextField(value = namaLengkap, onValueChange = { namaLengkap = it }, label = { Text("Nama Lengkap (Sesuai KTP)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = namaPanggilan, onValueChange = { namaPanggilan = it }, label = { Text("Nama Panggilan") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = nikInput, onValueChange = { nikInput = it }, label = { Text("Nomor Induk Kependudukan (NIK)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = ttlInput, onValueChange = { ttlInput = it }, label = { Text("Tempat, Tanggal Lahir") }, placeholder = { Text("Cth: Jakarta, 05 November 2001") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                    ExposedDropdownMenuBox(expanded = dropJK, onExpandedChange = { dropJK = !dropJK }) {
                        OutlinedTextField(
                            value = jenisKelamin, onValueChange = {}, readOnly = true, label = { Text("Jenis Kelamin") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropJK) }, modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dropJK, onDismissRequest = { dropJK = false }) {
                            listOf("Laki-laki", "Perempuan").forEach { item ->
                                DropdownMenuItem(text = { Text(item) }, onClick = { jenisKelamin = item; dropJK = false })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(expanded = dropAgama, onExpandedChange = { dropAgama = !dropAgama }) {
                        OutlinedTextField(
                            value = agamaInput, onValueChange = {}, readOnly = true, label = { Text("Agama") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropAgama) }, modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dropAgama, onDismissRequest = { dropAgama = false }) {
                            listOf("Islam", "Kristen", "Katolik", "Hindu", "Buddha", "Konghucu").forEach { item ->
                                DropdownMenuItem(text = { Text(item) }, onClick = { agamaInput = item; dropAgama = false })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(expanded = dropDivisi, onExpandedChange = { dropDivisi = !dropDivisi }) {
                        OutlinedTextField(
                            value = divisiInput, onValueChange = {}, readOnly = true, label = { Text("Divisi / Jabatan") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropDivisi) }, modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dropDivisi, onDismissRequest = { dropDivisi = false }) {
                            listOf("Teknisi", "Admin", "HRD", "Project Manager", "IT Development").forEach { item ->
                                DropdownMenuItem(text = { Text(item) }, onClick = { divisiInput = item; dropDivisi = false })
                            }
                        }
                    }

                    OutlinedTextField(value = noHpInput, onValueChange = { noHpInput = it }, label = { Text("Nomor Telepon / WhatsApp") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = emailInput, onValueChange = { emailInput = it }, label = { Text("Email Pribadi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), singleLine = true)

                    OutlinedTextField(
                        value = passwordInput, onValueChange = { passwordInput = it }, label = { Text("Buat Password") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        trailingIcon = {
                            val image = if (passwordTerlihat) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                            IconButton(onClick = { passwordTerlihat = !passwordTerlihat }) { Icon(imageVector = image, contentDescription = null) }
                        },
                        visualTransformation = if (passwordTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                    )

                    OutlinedTextField(
                        value = confirmPassword, onValueChange = { confirmPassword = it }, label = { Text("Konfirmasi Password") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        trailingIcon = {
                            val image = if (confirmPasswordTerlihat) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                            IconButton(onClick = { confirmPasswordTerlihat = !confirmPasswordTerlihat }) { Icon(imageVector = image, contentDescription = null) }
                        },
                        visualTransformation = if (confirmPasswordTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = confirmPassword.isNotEmpty() && passwordInput != confirmPassword
                    )
                    if (confirmPassword.isNotEmpty() && passwordInput != confirmPassword) {
                        Text("Password tidak cocok!", color = Color.Red, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = ingatSaya, onCheckedChange = { ingatSaya = it }, colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0052CC)))
                        Text("Simpan ID Karyawan dan Password untuk Login", fontSize = 12.sp, color = Color(0xFF334155))
                    }

                    if (sedangLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp), color = Color(0xFF0052CC))
                    } else {
                        Button(
                            onClick = {
                                if (generatedId.isEmpty() || namaLengkap.isEmpty() || nikInput.isEmpty() || jenisKelamin.isEmpty() || divisiInput.isEmpty() || noHpInput.isEmpty() || passwordInput.isEmpty()) {
                                    Toast.makeText(context, "Mohon lengkapi semua data wajib!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (passwordInput != confirmPassword) {
                                    Toast.makeText(context, "Konfirmasi password salah!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                sedangLoading = true

                                val userData = hashMapOf(
                                    "idKaryawan" to generatedId,
                                    "nama" to namaLengkap,
                                    "namaPanggilan" to namaPanggilan,
                                    "nik" to nikInput,
                                    "ttl" to ttlInput,
                                    "jenisKelamin" to jenisKelamin,
                                    "agama" to agamaInput,
                                    "posisi" to divisiInput,
                                    "noHp" to noHpInput,
                                    "email" to emailInput,
                                    "password" to passwordInput,
                                    "namaTeam" to "Non-Teknis",
                                    "deviceAndroidId" to androidId,
                                    "deviceIpAddress" to "192.168.1.59",
                                    "deviceMacAddress" to "Restricted by Android",
                                    "deviceTipeHp" to "${Build.MANUFACTURER} ${Build.MODEL}"
                                )

                                db.collection("users").document(generatedId).set(userData)
                                    .addOnSuccessListener {
                                        sedangLoading = false

                                        sharedPref.edit().apply {
                                            putString("SAVED_ID", generatedId)
                                            putString("SAVED_NAMA", namaLengkap)
                                            putString("SAVED_POSISI", divisiInput)
                                            if (ingatSaya) {
                                                putString("SAVED_PASS", passwordInput)
                                                putBoolean("INGAT_SAYA", true)
                                            } else {
                                                putString("SAVED_PASS", "")
                                                putBoolean("INGAT_SAYA", false)
                                            }
                                        }.apply()

                                        Toast.makeText(context, "SUKSES! ID Karyawan Anda: $generatedId", Toast.LENGTH_LONG).show()
                                        Toast.makeText(context, "Mengarahkan ke halaman Login...", Toast.LENGTH_LONG).show()
                                        KeHalamanLogin()
                                    }
                                    .addOnFailureListener { e ->
                                        sedangLoading = false
                                        Toast.makeText(context, "Pendaftaran Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC)),
                            modifier = Modifier.fillMaxWidth().height(50.dp).padding(top = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("DAFTAR SEKARANG", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = KeHalamanLogin,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(20.dp)).padding(horizontal = 16.dp)
            ) {
                Text("Sudah punya akun? Kembali ke Login", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}