package com.example.nabawiproject

import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 🟢 FUNGSI PENYIMPANAN FIREBASE BULANAN (AGAR DATABASE RAPI & CEPAT)
 */
fun simpanFirestoreBulanan(
    db: FirebaseFirestore,
    modulUtama: String,
    idDokumenUnique: String,
    dataPayload: Map<String, Any>,
    onBerhasil: () -> Unit,
    onGagal: (Exception) -> Unit
) {
    // Membuat nama map/folder berdasarkan bulan dan tahun saat ini (Contoh: 07_2026)
    val bulanTahun = SimpleDateFormat("MM_yyyy", Locale.getDefault()).format(Date())

    // Menyimpan data ke dalam sub-koleksi yang rapi
    db.collection("records")
        .document("arsip_$bulanTahun")
        .collection(modulUtama)
        .document(idDokumenUnique)
        .set(dataPayload)
        .addOnSuccessListener {
            onBerhasil()
        }
        .addOnFailureListener { error ->
            onGagal(error)
        }
}