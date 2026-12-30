package com.example.gigshub.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gigshub.R

/** Logo utama: ikon tiket di kiri, tulisan GigsHub di kanan. Lebar minimal 120 dp sesuai panduan logo. */
@Composable
fun GigsHubLogo(modifier: Modifier = Modifier, width: Dp = 220.dp) =
    LogoImage(R.drawable.ic_logo_primary, 1278f / 290f, width, modifier)

/** Logo bertumpuk: ikon tiket di atas, tulisan GigsHub di bawah. */
@Composable
fun GigsHubStackedLogo(modifier: Modifier = Modifier, width: Dp = 220.dp) =
    LogoImage(R.drawable.ic_logo_stacked, 591f / 453f, width, modifier)

@Composable
private fun LogoImage(@DrawableRes logo: Int, aspectRatio: Float, width: Dp, modifier: Modifier) {
    Image(
        painter = painterResource(logo),
        contentDescription = "GigsHub",
        modifier = modifier.width(width).aspectRatio(aspectRatio),
    )
}
