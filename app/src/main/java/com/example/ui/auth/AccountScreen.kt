package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedSessionEntity
import com.example.ui.theme.SuperGreen
import com.example.ui.theme.SuperGreenContainer
import com.example.ui.theme.SuperObsidian
import com.example.ui.theme.SuperOutline
import com.example.ui.theme.SuperRed
import com.example.ui.theme.SuperSurface
import com.example.ui.theme.SuperTextPrimary
import com.example.ui.theme.SuperTextSecondary
import com.example.ui.theme.SuperYellow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountScreen(
    session: SavedSessionEntity,
    liveCount: Int,
    movieCount: Int,
    seriesCount: Int,
    isLoading: Boolean,
    onRefreshCatalog: () -> Unit,
    onLogout: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }
    val expText = if (session.expiresAtEpochSec > 0L) {
        dateFmt.format(Date(session.expiresAtEpochSec * 1000L))
    } else {
        "Ilimitado / M3U"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SuperObsidian)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("account_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SuperSurface),
            border = BorderStroke(1.dp, SuperOutline),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = SuperYellow,
                        modifier = Modifier.size(46.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(session.profileName, style = MaterialTheme.typography.headlineSmall, color = SuperTextPrimary)
                        Text(
                            text = if (session.authMode == "xui_one") "Usuário: ${session.username}" else "Lista M3U",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SuperTextSecondary
                        )
                    }
                    Surface(
                        color = SuperGreenContainer,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SuperGreen.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = session.accountStatus.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = SuperGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                AccountDetailRow("Validade da conta", expText)
                if (session.authMode == "xui_one") {
                    AccountDetailRow("Telas simultâneas", "${session.activeConnections} / ${session.maxConnections}")
                    AccountDetailRow("Servidor", session.serverUrl)
                } else if (session.m3uUrl.isNotBlank()) {
                    AccountDetailRow("Fonte M3U", session.m3uUrl)
                }
                AccountDetailRow("Catálogo carregado", "$liveCount canais • $movieCount filmes • $seriesCount séries")

                Spacer(modifier = Modifier.height(20.dp))

                if (session.authMode != "m3u_text") {
                    Button(
                        onClick = onRefreshCatalog,
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuperYellow,
                            contentColor = Color(0xFF171300)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("refresh_catalog_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF171300),
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Atualizando...")
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Atualizar Canais, Filmes e Séries")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = onLogout,
                    border = BorderStroke(1.dp, SuperRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SuperRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sair / Trocar Login", color = SuperRed)
                }
            }
        }
    }
}

@Composable
private fun AccountDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SuperTextSecondary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = SuperTextPrimary)
    }
}
