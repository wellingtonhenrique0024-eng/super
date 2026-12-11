package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SavedSessionEntity
import com.example.ui.theme.SuperObsidian
import com.example.ui.theme.SuperOutline
import com.example.ui.theme.SuperRed
import com.example.ui.theme.SuperRedContainer
import com.example.ui.theme.SuperSurface
import com.example.ui.theme.SuperSurfaceElevated
import com.example.ui.theme.SuperTextMuted
import com.example.ui.theme.SuperTextPrimary
import com.example.ui.theme.SuperTextSecondary
import com.example.ui.theme.SuperYellow
import com.example.ui.theme.SuperYellowContainer

@Composable
fun LoginScreen(
    savedSessions: List<SavedSessionEntity>,
    isLoading: Boolean,
    errorMessage: String?,
    onLoginXuiOne: (profileName: String, serverUrl: String, username: String, password: String) -> Unit,
    onLoginM3uUrl: (profileName: String, m3uUrl: String) -> Unit,
    onLoginInlineM3u: (profileName: String, m3uText: String) -> Unit,
    onSelectSavedSession: (SavedSessionEntity) -> Unit,
    onDeleteSavedSession: (String) -> Unit,
    onClearError: () -> Unit
) {
    var mode by remember { mutableStateOf("xui_one") } // "xui_one" | "m3u_url" | "m3u_text"
    var profileName by remember { mutableStateOf("") }
    var serverUrl by remember {
        mutableStateOf(savedSessions.firstOrNull { it.serverUrl.isNotBlank() }?.serverUrl.orEmpty())
    }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var m3uUrl by remember { mutableStateOf("") }
    var m3uInline by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SuperSurfaceElevated,
        unfocusedContainerColor = SuperObsidian,
        focusedBorderColor = SuperYellow,
        unfocusedBorderColor = SuperOutline,
        focusedTextColor = SuperTextPrimary,
        unfocusedTextColor = SuperTextPrimary,
        focusedLabelColor = SuperYellow,
        unfocusedLabelColor = SuperTextSecondary,
        cursorColor = SuperYellow
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SuperObsidian)
            .testTag("login_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_cinema_1796952679132),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.32f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            SuperObsidian.copy(alpha = 0.65f),
                            SuperObsidian.copy(alpha = 0.94f),
                            SuperObsidian
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SuperSurface.copy(alpha = 0.95f)),
                border = BorderStroke(1.dp, SuperOutline),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = SuperYellowContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SuperYellow.copy(alpha = 0.5f)),
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "SuperPlay",
                                tint = SuperYellow,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "SUPERPLAY",
                        style = MaterialTheme.typography.displaySmall,
                        color = SuperYellow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Acesse TV ao Vivo, Filmes e Séries com seu login e senha",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SuperTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            "xui_one" to "Login e Senha",
                            "m3u_url" to "Link M3U",
                            "m3u_text" to "Colar M3U"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = mode == key,
                                onClick = { mode = key; onClearError() },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SuperYellow,
                                    selectedLabelColor = Color(0xFF171300),
                                    containerColor = SuperSurfaceElevated,
                                    labelColor = SuperTextSecondary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("Nome do perfil (opcional)") },
                        placeholder = { Text("Ex: Sala, Quarto, Meu Acesso", color = SuperTextMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    when (mode) {
                        "xui_one" -> {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it; onClearError() },
                                label = { Text("Usuário (Login)") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = SuperYellow) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_username_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; onClearError() },
                                label = { Text("Senha") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = SuperYellow) },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Mostrar ou ocultar senha",
                                            tint = SuperTextSecondary
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = serverUrl,
                                onValueChange = { serverUrl = it; onClearError() },
                                label = { Text("URL do Servidor XUI.one") },
                                placeholder = { Text("http://painel.seudominio.com:8080", color = SuperTextMuted) },
                                leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null, tint = SuperYellow) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_server_input")
                            )
                        }

                        "m3u_url" -> {
                            OutlinedTextField(
                                value = m3uUrl,
                                onValueChange = { m3uUrl = it; onClearError() },
                                label = { Text("URL da Lista M3U / M3U8") },
                                placeholder = { Text("https://.../get.php?username=...&type=m3u_plus", color = SuperTextMuted) },
                                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = SuperYellow) },
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_m3u_url_input")
                            )
                        }

                        "m3u_text" -> {
                            OutlinedTextField(
                                value = m3uInline,
                                onValueChange = { m3uInline = it; onClearError() },
                                label = { Text("Conteúdo da Lista #EXTM3U") },
                                minLines = 4,
                                maxLines = 7,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = SuperRedContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SuperRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = SuperRed,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            when (mode) {
                                "xui_one" -> onLoginXuiOne(profileName, serverUrl, username, password)
                                "m3u_url" -> onLoginM3uUrl(profileName, m3uUrl)
                                "m3u_text" -> onLoginInlineM3u(profileName, m3uInline)
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuperYellow,
                            contentColor = Color(0xFF171300)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF171300),
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Carregando catálogo...")
                        } else {
                            Text("Entrar e Assistir", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (savedSessions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Card(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SuperSurface.copy(alpha = 0.92f)),
                    border = BorderStroke(1.dp, SuperOutline),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Acessos Salvos",
                            style = MaterialTheme.typography.titleMedium,
                            color = SuperYellow
                        )
                        savedSessions.forEach { session ->
                            Surface(
                                color = SuperSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SuperOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isLoading) { onSelectSavedSession(session) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.profileName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SuperTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (session.authMode == "xui_one") {
                                                "XUI.one • ${session.username}"
                                            } else {
                                                "Lista M3U"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SuperTextSecondary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSavedSession(session.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Remover acesso salvo",
                                            tint = SuperRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
