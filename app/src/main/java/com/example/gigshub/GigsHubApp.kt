package com.example.gigshub

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.gigshub.core.navigation.GigsHubNavHost
import com.example.gigshub.core.ui.components.RequestLocalNetworkPermission
import com.example.gigshub.core.ui.theme.GigsHubTheme

@Composable
fun GigsHubApp() {
    GigsHubTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            RequestLocalNetworkPermission()
            GigsHubNavHost()
        }
    }
}
