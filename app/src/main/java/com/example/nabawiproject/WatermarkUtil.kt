@file:Suppress("DEPRECATION", "UNUSED_PARAMETER", "SpellCheckingInspection")

package com.example.nabawiproject

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.location.Geocoder
import androidx.exifinterface.media.ExifInterface
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

/**
 * Mesin pembakar Watermark Geotag HD berstandar Korporat.
 * 🟢 FITUR: Kompresi Anti-RAM Jebol, Logo Perusahaan, & Google Maps Thumbnail
 */
@SuppressLint("MissingPermission", "DiscouragedApi")
fun pasangWatermarkGeotag(
    context: Context,
    fileFoto: File,
    namaPegawai: String,
    onSelesai: (Bitmap?) -> Unit
) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            // =======================================================
            // 1. MESIN ANTI RAM JEBOL (Kompresi & Rotasi)
            // =======================================================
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
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
            val matrix = Matrix()
            when (orientation) {
                6 -> matrix.postRotate(90f)
                3 -> matrix.postRotate(180f)
                8 -> matrix.postRotate(270f)
            }
            bmpAman = Bitmap.createBitmap(bmpAman, 0, 0, bmpAman.width, bmpAman.height, matrix, true)

            // =======================================================
            // 2. PENCARI SINYAL GPS & ALAMAT
            // =======================================================
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                CoroutineScope(Dispatchers.IO).launch {
                    var alamatLengkap = "Tidak Terdeteksi (Sinyal Lemah)"
                    var lat = 0.0
                    var lon = 0.0

                    if (location != null) {
                        lat = location.latitude
                        lon = location.longitude
                        alamatLengkap = "Koordinat: $lat, $lon"
                        try {
                            val geocoder = Geocoder(context, Locale.getDefault())
                            val listAlamat = geocoder.getFromLocation(lat, lon, 1)
                            if (!listAlamat.isNullOrEmpty()) {
                                alamatLengkap = listAlamat[0].getAddressLine(0)
                            }
                        } catch (_: Exception) {}
                    }

                    // =======================================================
                    // 3. MENGAMBIL MINIATUR PETA (STATIC MAPS)
                    // =======================================================
                    var mapBmp: Bitmap? = null
                    if (lat != 0.0 && lon != 0.0) {
                        try {
                            // URL Static Map (Menggunakan Yandex sebagai free fallback, atau ganti ke Google Maps API)
                            val mapUrl = "https://static-maps.yandex.ru/1.x/?ll=$lon,$lat&z=16&l=map&size=300,300&pt=$lon,$lat,pm2rdm"
                            val url = URL(mapUrl)
                            val conn = url.openConnection() as HttpURLConnection
                            conn.connectTimeout = 3000
                            conn.readTimeout = 3000
                            mapBmp = BitmapFactory.decodeStream(conn.inputStream)
                        } catch (_: Exception) {} // Abaikan jika internet lambat, mapBmp tetap null
                    }

                    // =======================================================
                    // 4. MENGGAMBAR WATERMARK FINAL (Teks, Peta & Logo)
                    // =======================================================
                    val waktuCap = SimpleDateFormat("dd/MM/yyyy HH:mm:ss 'WIB'", Locale.getDefault()).format(Date())
                    val bitmapMutasi = bmpAman.copy(Bitmap.Config.ARGB_8888, true)
                    val canvas = Canvas(bitmapMutasi)

                    // A. Menggambar Logo di Pojok Kanan Atas
                    try {
                        val idLogo = context.resources.getIdentifier("logo_nabawi", "drawable", context.packageName)
                        if (idLogo != 0) {
                            val logoAsli = BitmapFactory.decodeResource(context.resources, idLogo)
                            if (logoAsli != null) {
                                val logoLebar = (bitmapMutasi.width * 0.20f).toInt() // Ukuran 20% dari lebar foto
                                val rasioScale = logoLebar.toFloat() / logoAsli.width
                                val logoTinggi = (logoAsli.height * rasioScale).toInt()
                                val logoFinal = Bitmap.createScaledBitmap(logoAsli, logoLebar, logoTinggi, true)

                                val marginAtas = bitmapMutasi.height * 0.02f
                                val marginKanan = bitmapMutasi.width * 0.04f
                                canvas.drawBitmap(logoFinal, bitmapMutasi.width - logoLebar - marginKanan, marginAtas, null)
                            }
                        }
                    } catch (_: Exception) {}

                    // B. Menggambar Banner Hitam Transparan di Bawah
                    val tinggiBanner = (bitmapMutasi.height * 0.20f).toInt()
                    val catBanner = Paint().apply { color = Color.parseColor("#99000000"); style = Paint.Style.FILL } // Alpha 60%
                    val titikAwalBannerY = (bitmapMutasi.height - tinggiBanner).toFloat()
                    canvas.drawRect(0f, titikAwalBannerY, bitmapMutasi.width.toFloat(), bitmapMutasi.height.toFloat(), catBanner)

                    // C. Konfigurasi Kotak Peta (Map Box) di Kanan Bawah
                    val ukuranKotakPeta = tinggiBanner * 0.85f
                    val marginPeta = (tinggiBanner - ukuranKotakPeta) / 2f
                    val petaX = bitmapMutasi.width - ukuranKotakPeta - (bitmapMutasi.width * 0.04f)
                    val petaY = titikAwalBannerY + marginPeta

                    // D. Menggambar Peta atau Placeholder Error
                    val bingkaiPeta = Paint().apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 4f }
                    canvas.drawRect(petaX, petaY, petaX + ukuranKotakPeta, petaY + ukuranKotakPeta, bingkaiPeta)

                    if (mapBmp != null) {
                        val mapSkala = Bitmap.createScaledBitmap(mapBmp, ukuranKotakPeta.toInt(), ukuranKotakPeta.toInt(), true)
                        canvas.drawBitmap(mapSkala, petaX, petaY, null)
                    } else {
                        val catGagal = Paint().apply { color = Color.WHITE; textSize = ukuranKotakPeta * 0.15f; textAlign = Paint.Align.CENTER }
                        canvas.drawText("PETA OFF", petaX + (ukuranKotakPeta / 2), petaY + (ukuranKotakPeta / 2), catGagal)
                    }

                    // E. Menggambar Teks Informasi di Kiri (Batas lebar dibatasi agar tidak menabrak peta)
                    val ukuranFont = bitmapMutasi.width * 0.025f
                    val marginKiri = bitmapMutasi.width * 0.04f
                    val catTeks = Paint().apply {
                        color = Color.WHITE
                        textSize = ukuranFont
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                        setShadowLayer(3f, 1f, 1f, Color.BLACK)
                    }

                    var posisiY = titikAwalBannerY + (tinggiBanner * 0.25f)
                    canvas.drawText("PERSONIL : $namaPegawai", marginKiri, posisiY, catTeks)

                    posisiY += ukuranFont * 1.3f
                    catTeks.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    canvas.drawText("KORDINAT : $lat, $lon", marginKiri, posisiY, catTeks)

                    posisiY += ukuranFont * 1.3f
                    // Memotong teks alamat jika terlalu panjang agar tidak numpuk di peta
                    val maxPanjangTeks = 40
                    val alamatDipotong = if (alamatLengkap.length > maxPanjangTeks) alamatLengkap.substring(0, maxPanjangTeks) + "..." else alamatLengkap
                    canvas.drawText("LOKASI   : $alamatDipotong", marginKiri, posisiY, catTeks)

                    posisiY += ukuranFont * 1.3f
                    catTeks.color = Color.YELLOW
                    canvas.drawText("WAKTU    : $waktuCap", marginKiri, posisiY, catTeks)

                    // 5. Kembalikan Hasil ke Layar
                    withContext(Dispatchers.Main) { onSelesai(bitmapMutasi) }
                }
            }.addOnFailureListener {
                // Jika GPS Mati total
                CoroutineScope(Dispatchers.Main).launch { onSelesai(bmpAman) }
            }

        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onSelesai(null) }
        }
    }
}