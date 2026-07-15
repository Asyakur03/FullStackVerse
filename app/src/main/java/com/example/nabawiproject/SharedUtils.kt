@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection", "UNCHECKED_CAST", "UnusedMaterial3ScaffoldPaddingParameter")

package com.example.nabawiproject

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.location.Geocoder
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.Color as AndroidColor

// =========================================================================
// 🟢 JURUS 1: PEMBUAT URI KAMERA GLOBAL
// =========================================================================
fun buatUriKameraGlobal(context: Context): Pair<Uri, File> {
    val dir = File(context.cacheDir, "nni_images_global")
    if (!dir.exists()) dir.mkdirs()
    val file = File(dir, "IMG_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    return Pair(uri, file)
}

// =========================================================================
// 🟢 JURUS 2: MESIN SAKTI PENJINAK XIAOMI, VIVO, OPPO & SAMSUNG (GLOBAL)
// =========================================================================
@SuppressLint("MissingPermission")
fun prosesKameraGlobal(
    context: Context,
    fileFoto: File,
    namaPegawai: String,
    onSelesai: (Bitmap?) -> Unit
) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            if (!fileFoto.exists() || fileFoto.length() == 0L) {
                withContext(Dispatchers.Main) { onSelesai(null) }
                return@launch
            }

            val options = BitmapFactory.Options()
            options.inJustDecodeBounds = true
            BitmapFactory.decodeFile(fileFoto.absolutePath, options)
            var inSampleSize = 1
            while (options.outWidth / inSampleSize > 1280 || options.outHeight / inSampleSize > 1280) {
                inSampleSize *= 2
            }
            options.inJustDecodeBounds = false
            options.inSampleSize = inSampleSize
            var bmpAman = BitmapFactory.decodeFile(fileFoto.absolutePath, options)

            if (bmpAman == null) {
                withContext(Dispatchers.Main) { onSelesai(null) }
                return@launch
            }

            val exif = ExifInterface(fileFoto.absolutePath)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            }
            bmpAman = Bitmap.createBitmap(bmpAman, 0, 0, bmpAman.width, bmpAman.height, matrix, true)
            val mutableBmp = bmpAman.copy(Bitmap.Config.ARGB_8888, true)

            fun gambarDanKirim(alamatTeks: String) {
                try {
                    val canvas = Canvas(mutableBmp)
                    val tinggiBanner = (mutableBmp.height * 0.18f).toInt()
                    val catBanner = Paint().apply {
                        color = AndroidColor.parseColor("#CC000000")
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(0f, (mutableBmp.height - tinggiBanner).toFloat(), mutableBmp.width.toFloat(), mutableBmp.height.toFloat(), catBanner)

                    val ukuranFont = mutableBmp.width * 0.028f
                    val catTeks = Paint().apply {
                        color = AndroidColor.WHITE
                        textSize = ukuranFont
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }

                    val marginKiri = mutableBmp.width * 0.04f
                    var posisiY = mutableBmp.height - (tinggiBanner * 0.65f)

                    canvas.drawText("PERSONIL : $namaPegawai", marginKiri, posisiY, catTeks)
                    posisiY += ukuranFont * 1.35f
                    catTeks.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    canvas.drawText("LOKASI   : $alamatTeks", marginKiri, posisiY, catTeks)
                    posisiY += ukuranFont * 1.35f
                    val waktuCap = SimpleDateFormat("dd/MM/yyyy HH:mm:ss 'WIB'", Locale.getDefault()).format(Date())
                    canvas.drawText("TIMESTAMP: $waktuCap", marginKiri, posisiY, catTeks)

                    CoroutineScope(Dispatchers.Main).launch { onSelesai(mutableBmp) }
                } catch (e: Exception) {
                    CoroutineScope(Dispatchers.Main).launch { onSelesai(mutableBmp) }
                }
            }

            try {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                fusedLocationClient.lastLocation.addOnCompleteListener { task ->
                    CoroutineScope(Dispatchers.IO).launch {
                        var alamatLengkap = "Koordinat Tidak Terdeteksi (Sinyal Lemah)"
                        if (task.isSuccessful && task.result != null) {
                            val loc = task.result
                            alamatLengkap = "Koordinat: ${loc.latitude}, ${loc.longitude}"
                            try {
                                val geocoder = Geocoder(context, Locale.getDefault())
                                val listAlamat = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                                if (!listAlamat.isNullOrEmpty()) {
                                    alamatLengkap = listAlamat[0].getAddressLine(0)
                                }
                            } catch (e: Exception) {}
                        }
                        gambarDanKirim(alamatLengkap)
                    }
                }.addOnFailureListener { gambarDanKirim("Gagal mengakses GPS") }
            } catch (e: SecurityException) {
                gambarDanKirim("Izin Lokasi Belum Diberikan Secara Penuh")
            } catch (e: Exception) {
                gambarDanKirim("Terjadi kesalahan pada sistem GPS")
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onSelesai(null) }
        }
    }
}

fun simpanFirestoreBulanan(
    db: FirebaseFirestore,
    modulUtama: String,
    subKoleksi: String = "records",
    idDokumenUnique: String,
    dataPayload: Map<String, Any?>,
    onBerhasil: () -> Unit,
    onGagal: (Exception) -> Unit
) {
    val partisiBulanIni = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
    val finalPayload = dataPayload.toMutableMap()
    finalPayload["kategoriModul"] = modulUtama.lowercase()
    finalPayload["partisiBulan"] = partisiBulanIni

    db.collection(modulUtama).document(partisiBulanIni).collection(subKoleksi).document(idDokumenUnique).set(finalPayload)
        .addOnSuccessListener { onBerhasil() }
        .addOnFailureListener { e -> onGagal(e) }
}