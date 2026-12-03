package com.innovify.skillswap.shared.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.innovify.skillswap.R
import com.innovify.skillswap.shared.infrastructure.connectivity.ConnectivityObserver

// T49: franja que avisa que se están mostrando datos guardados. No se dibuja si hay conexión.
@Composable
fun OfflineBanner(connectivity: ConnectivityObserver, showingCache: Boolean) {
    val offline = !connectivity.isOnline
    if (offline || showingCache) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = stringResource(if (offline) R.string.offline_no_connection else R.string.offline_server_unreachable),
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
