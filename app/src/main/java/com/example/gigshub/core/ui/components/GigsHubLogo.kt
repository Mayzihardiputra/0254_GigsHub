package com.example.gigshub.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.example.gigshub.R

/** Logo Tiket G. Selalu didampingi tulisan "GigsHub", sehingga tidak dibacakan dua kali oleh TalkBack. */
@Composable
fun GigsHubLogo(width: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_gigshub_logo),
        contentDescription = null,
        modifier = modifier.width(width).aspectRatio(190f / 136f),
    )
}
