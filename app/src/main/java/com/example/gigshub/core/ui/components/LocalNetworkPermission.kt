package com.example.gigshub.core.ui.components

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** Nama izin ditulis sebagai teks agar tetap aman dikompilasi untuk SDK lama. */
private const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

/** Android 17 = API 37. */
private const val API_LOCAL_NETWORK_PROTECTION = 37

/**
 * Mulai Android 17, aplikasi butuh izin "Akses jaringan lokal" untuk menghubungi
 * server di jaringan lokal, termasuk backend Laravel di laptop (10.0.2.2 dari emulator).
 * Tanpa izin ini semua request ke backend lokal gagal (timeout).
 *
 * Composable ini meminta izin tersebut sekali saat aplikasi dibuka bila belum diberikan.
 */
@Composable
fun RequestLocalNetworkPermission() {
    if (Build.VERSION.SDK_INT < API_LOCAL_NETWORK_PROTECTION) return

    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, ACCESS_LOCAL_NETWORK) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(ACCESS_LOCAL_NETWORK)
    }
}
