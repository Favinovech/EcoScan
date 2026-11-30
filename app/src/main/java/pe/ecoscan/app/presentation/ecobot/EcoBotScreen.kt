package pe.ecoscan.app.presentation.ecobot

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.ecoscan.app.R
import pe.ecoscan.app.core.designsystem.component.EcoScanTopBar
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.ReplySource

// Punto de entrada con Hilt. Aquí vive el permiso del micrófono; EcoBotScreen queda sin
// dependencias de Android para poder previsualizarla.
// hiltViewModel() de androidx.hilt.navigation.compose está deprecado a favor de
// androidx.hilt.lifecycle.viewmodel.compose, pero ese artefacto sigue en alpha/beta;
// nos quedamos en la versión estable hasta que haya un release estable.
@Suppress("DEPRECATION")
@Composable
fun EcoBotRoute(
    modifier: Modifier = Modifier,
    viewModel: EcoBotViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.onMicClicked() else viewModel.onMicPermissionDenied()
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    EcoBotScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onInputChange = viewModel::onInputChange,
        onSend = viewModel::onSendClicked,
        onMicClick = {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            // Detener la escucha no necesita permiso; empezarla sí.
            if (uiState.isListening || hasPermission) {
                viewModel.onMicClicked()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onSuggestionClick = viewModel::onSuggestionClicked,
        onSpeakClick = viewModel::onSpeakClicked,
        onToggleSpeakReplies = viewModel::onToggleSpeakReplies,
        onClearConversation = viewModel::onClearConversation,
        modifier = modifier
    )
}

@Composable
fun EcoBotScreen(
    uiState: EcoBotUiState,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onInputChange: (String) -> Unit = {},
    onSend: () -> Unit = {},
    onMicClick: () -> Unit = {},
    onSuggestionClick: (String) -> Unit = {},
    onSpeakClick: (ChatMessage) -> Unit = {},
    onToggleSpeakReplies: () -> Unit = {},
    onClearConversation: () -> Unit = {}
) {
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Baja hasta el último mensaje cuando llega uno nuevo o aparece "EcoBot está escribiendo".
    LaunchedEffect(uiState.messages.size, uiState.isThinking) {
        val lastIndex = uiState.messages.size + (if (uiState.isThinking) 1 else 0) - 1
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }

    Scaffold(
        modifier = modifier,
        topBar = { EcoScanTopBar(title = stringResource(R.string.ecobot_title)) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
        ) {
            ChatControls(
                speakReplies = uiState.speakReplies,
                canClear = uiState.messages.isNotEmpty(),
                onToggleSpeakReplies = onToggleSpeakReplies,
                onClearClick = { showClearDialog = true }
            )

            if (uiState.messages.isEmpty() && !uiState.isThinking) {
                Box(modifier = Modifier.weight(1f)) {
                    WelcomeContent(onSuggestionClick = onSuggestionClick)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = uiState.messages, key = { it.id }) { message ->
                        MessageBubble(
                            message = message,
                            isSpeaking = uiState.isSpeaking,
                            onSpeakClick = { onSpeakClick(message) }
                        )
                    }
                    if (uiState.isThinking) {
                        item(key = "thinking") { ThinkingBubble() }
                    }
                }
            }

            InputBar(
                input = uiState.input,
                partialSpeech = uiState.partialSpeech,
                isListening = uiState.isListening,
                isThinking = uiState.isThinking,
                onInputChange = onInputChange,
                onSend = onSend,
                onMicClick = onMicClick
            )
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.ecobot_clear_title)) },
            text = { Text(stringResource(R.string.ecobot_clear_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearConversation()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.ecobot_clear_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ChatControls(
    speakReplies: Boolean,
    canClear: Boolean,
    onToggleSpeakReplies: () -> Unit,
    onClearClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.ecobot_speak_replies),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = speakReplies, onCheckedChange = { onToggleSpeakReplies() })
        IconButton(onClick = onClearClick, enabled = canClear) {
            Icon(
                imageVector = Icons.Filled.DeleteSweep,
                contentDescription = stringResource(R.string.ecobot_clear)
            )
        }
    }
}

@Composable
private fun WelcomeContent(onSuggestionClick: (String) -> Unit) {
    val suggestions = listOf(
        stringResource(R.string.ecobot_suggestion_1),
        stringResource(R.string.ecobot_suggestion_2),
        stringResource(R.string.ecobot_suggestion_3),
        stringResource(R.string.ecobot_suggestion_4)
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.ecobot_greeting_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.ecobot_greeting_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
        )
        suggestions.forEach { suggestion ->
            SuggestionChip(
                onClick = { onSuggestionClick(suggestion) },
                label = { Text(suggestion) },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit
) {
    val isUser = message.role == ChatRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
                if (!isUser) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (message.source == ReplySource.LOCAL) {
                            Text(
                                text = stringResource(R.string.ecobot_local_reply),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Box(modifier = Modifier.weight(1f))
                        }
                        IconButton(onClick = onSpeakClick) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(
                                    if (isSpeaking) R.string.ecobot_stop_speaking else R.string.ecobot_speak
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingBubble() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = stringResource(R.string.ecobot_thinking),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun InputBar(
    input: String,
    partialSpeech: String,
    isListening: Boolean,
    isThinking: Boolean,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            // Mientras habla, el cuadro muestra lo que el reconocimiento va entendiendo.
            value = if (isListening) partialSpeech else input,
            onValueChange = onInputChange,
            placeholder = {
                Text(
                    stringResource(
                        if (isListening) R.string.ecobot_listening_hint else R.string.ecobot_input_hint
                    )
                )
            },
            enabled = !isListening,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onMicClick, enabled = !isThinking) {
            Icon(
                imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = stringResource(
                    if (isListening) R.string.ecobot_mic_stop else R.string.ecobot_mic_start
                ),
                tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
        FilledIconButton(
            onClick = onSend,
            enabled = input.isNotBlank() && !isThinking && !isListening
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(R.string.ecobot_send)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun EcoBotWelcomePreview() {
    EcoScanTheme {
        EcoBotScreen(uiState = EcoBotUiState())
    }
}

@PreviewLightDark
@Composable
private fun EcoBotConversationPreview() {
    EcoScanTheme {
        EcoBotScreen(
            uiState = EcoBotUiState(
                messages = listOf(
                    ChatMessage(1, ChatRole.USER, "¿Cómo reciclo una botella de plástico?", 1L),
                    ChatMessage(
                        2, ChatRole.BOT,
                        "Enjuágala, déjala secar y aplástala. Deposítala en el contenedor blanco.",
                        2L, ReplySource.AI
                    ),
                    ChatMessage(3, ChatRole.USER, "¿Dónde dejo mis pilas?", 3L),
                    ChatMessage(
                        4, ChatRole.BOT,
                        "Peligroso: No las botes al tacho común. Llévalas a un punto de acopio autorizado.",
                        4L, ReplySource.LOCAL
                    )
                )
            )
        )
    }
}

@PreviewLightDark
@Composable
private fun EcoBotListeningPreview() {
    EcoScanTheme {
        EcoBotScreen(uiState = EcoBotUiState(isListening = true, partialSpeech = "cómo reciclo el vid"))
    }
}