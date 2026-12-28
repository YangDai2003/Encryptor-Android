package com.yangdai.encryptor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import encryptor.shared.generated.resources.Res
import encryptor.shared.generated.resources.algorithm_aes
import encryptor.shared.generated.resources.app_name
import encryptor.shared.generated.resources.choose_role
import encryptor.shared.generated.resources.clear
import encryptor.shared.generated.resources.compatibility_notice
import encryptor.shared.generated.resources.copied
import encryptor.shared.generated.resources.copy
import encryptor.shared.generated.resources.copy_ciphertext
import encryptor.shared.generated.resources.copy_public_key
import encryptor.shared.generated.resources.copy_shared_key
import encryptor.shared.generated.resources.decrypt
import encryptor.shared.generated.resources.decrypt_and_save
import encryptor.shared.generated.resources.decrypted_image_ready
import encryptor.shared.generated.resources.encrypt
import encryptor.shared.generated.resources.encrypt_shared_key
import encryptor.shared.generated.resources.encrypted_file_ready
import encryptor.shared.generated.resources.encrypted_file_selected
import encryptor.shared.generated.resources.encrypted_shared_key
import encryptor.shared.generated.resources.error_invalid_key
import encryptor.shared.generated.resources.error_not_shared_key
import encryptor.shared.generated.resources.generate_id
import encryptor.shared.generated.resources.generate_rsa
import encryptor.shared.generated.resources.hide_key
import encryptor.shared.generated.resources.icon
import encryptor.shared.generated.resources.image_hint
import encryptor.shared.generated.resources.image_selected
import encryptor.shared.generated.resources.input
import encryptor.shared.generated.resources.input_section
import encryptor.shared.generated.resources.key_section
import encryptor.shared.generated.resources.keys_intro
import encryptor.shared.generated.resources.manage_keys
import encryptor.shared.generated.resources.open_encrypted_file
import encryptor.shared.generated.resources.output
import encryptor.shared.generated.resources.output_section
import encryptor.shared.generated.resources.pick_image
import encryptor.shared.generated.resources.private_key
import encryptor.shared.generated.resources.private_key_hint
import encryptor.shared.generated.resources.public_key
import encryptor.shared.generated.resources.receiver_done
import encryptor.shared.generated.resources.receiver_key_missing
import encryptor.shared.generated.resources.receiver_key_ready
import encryptor.shared.generated.resources.receiver_pair_missing
import encryptor.shared.generated.resources.receiver_pair_ready
import encryptor.shared.generated.resources.receiver_public_key
import encryptor.shared.generated.resources.receiver_step1_desc
import encryptor.shared.generated.resources.receiver_step1_title
import encryptor.shared.generated.resources.receiver_step2_desc
import encryptor.shared.generated.resources.receiver_step2_title
import encryptor.shared.generated.resources.receiver_step3_desc
import encryptor.shared.generated.resources.receiver_step3_title
import encryptor.shared.generated.resources.role_receiver
import encryptor.shared.generated.resources.role_sender
import encryptor.shared.generated.resources.save_decrypted_image
import encryptor.shared.generated.resources.save_encrypted_file
import encryptor.shared.generated.resources.sender_done
import encryptor.shared.generated.resources.sender_not_ready_keys
import encryptor.shared.generated.resources.sender_ready
import encryptor.shared.generated.resources.sender_step1_desc
import encryptor.shared.generated.resources.sender_step1_title
import encryptor.shared.generated.resources.sender_step2_desc
import encryptor.shared.generated.resources.sender_step2_title
import encryptor.shared.generated.resources.sender_step3_desc
import encryptor.shared.generated.resources.sender_step3_title
import encryptor.shared.generated.resources.share
import encryptor.shared.generated.resources.share_ciphertext
import encryptor.shared.generated.resources.share_encrypted_file
import encryptor.shared.generated.resources.share_public_key
import encryptor.shared.generated.resources.shared_key
import encryptor.shared.generated.resources.shared_key_saved
import encryptor.shared.generated.resources.show_key
import encryptor.shared.generated.resources.tab_image
import encryptor.shared.generated.resources.tab_keys
import encryptor.shared.generated.resources.tab_text
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private enum class AppTab { Keys, Text, Image }
private enum class Operation { Encrypt, Decrypt }
private enum class ExchangeRole { Receiver, Sender }


@Composable
private fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != latestValue) {
                latestOnValueChange(text)
            }
        }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    return state
}

private fun TextFieldState.setTextIfChanged(value: String) {
    if (text.toString() != value) {
        setTextAndPlaceCursorAtEnd(value)
    }
}

private fun TextFieldState.clearTextIfNotEmpty() {
    if (text.isNotEmpty()) {
        clearText()
    }
}

@Composable
fun EncryptorApp(
    engine: CryptoEngine,
    imageFiles: ImageFileActions,
    incomingText: String? = null,
) {
    EncryptorTheme {
        var tab by remember { mutableStateOf(AppTab.Keys) }
        var sharedKey by remember(engine) { mutableStateOf("") }
        var rsaKeyPair by remember(engine) { mutableStateOf<RsaKeyPair?>(null) }
        var storageError by remember(engine) { mutableStateOf("") }
        val snackbarHostState = remember { SnackbarHostState() }
        val tabStateHolder = rememberSaveableStateHolder()
        val scope = rememberCoroutineScope()
        val copiedMessage = stringResource(Res.string.copied)
        val sharedKeySavedMessage = stringResource(Res.string.shared_key_saved)

        LaunchedEffect(engine) {
            try {
                sharedKey = engine.loadSharedKey().orEmpty()
                rsaKeyPair = engine.loadRsaKeyPair()
                storageError = ""
            } catch (failure: Exception) {
                storageError = failure.message ?: "Unable to load saved key"
            }
        }

        fun updateSharedKey(value: String) {
            sharedKey = value
            try {
                engine.saveSharedKey(value)
                storageError = ""
            } catch (failure: Exception) {
                storageError = failure.message ?: "Unable to save key"
            }
        }

        fun updateRsaKeyPair(value: RsaKeyPair) {
            rsaKeyPair = value
            try {
                engine.saveRsaKeyPair(value)
                storageError = ""
            } catch (failure: Exception) {
                storageError = failure.message ?: "Unable to save RSA keys"
            }
        }

        val onCopied: () -> Unit = {
            scope.launch {
                snackbarHostState.showSnackbar(copiedMessage)
            }
        }
        val onSharedKeySaved: () -> Unit = {
            scope.launch {
                snackbarHostState.showSnackbar(sharedKeySavedMessage)
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.icon),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Text(
                                text = stringResource(Res.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            floatingActionButtonPosition = FabPosition.Center,
            floatingActionButton = {
                HorizontalFloatingToolbar(
                    expanded = true,
                    expandedShadowElevation = 8.dp,
                    collapsedShadowElevation = 8.dp,
                ) {
                    FloatingToolbarItem(
                        selected = tab == AppTab.Keys,
                        icon = EncryptorIcons.Key,
                        label = stringResource(Res.string.tab_keys),
                        onClick = { tab = AppTab.Keys },
                    )
                    FloatingToolbarItem(
                        selected = tab == AppTab.Text,
                        icon = EncryptorIcons.TextFields,
                        label = stringResource(Res.string.tab_text),
                        onClick = { tab = AppTab.Text },
                    )
                    FloatingToolbarItem(
                        selected = tab == AppTab.Image,
                        icon = EncryptorIcons.Image,
                        label = stringResource(Res.string.tab_image),
                        onClick = { tab = AppTab.Image },
                    )
                }
            },
        ) { contentPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                if (storageError.isNotEmpty()) {
                    ErrorBanner(
                        message = storageError,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    tabStateHolder.SaveableStateProvider(tab.name) {
                        when (tab) {
                            AppTab.Keys -> KeysScreen(
                                engine = engine,
                                platformActions = imageFiles,
                                sharedKey = sharedKey,
                                keyPair = rsaKeyPair,
                                onSharedKeyChanged = ::updateSharedKey,
                                onRsaKeyPairChanged = ::updateRsaKeyPair,
                                onCopied = onCopied,
                                onSharedKeySaved = onSharedKeySaved,
                                modifier = Modifier.fillMaxSize(),
                            )

                            AppTab.Text -> TextEncryptionScreen(
                                engine = engine,
                                platformActions = imageFiles,
                                sharedKey = sharedKey,
                                incomingText = incomingText,
                                onCopied = onCopied,
                                onOpenKeys = { tab = AppTab.Keys },
                                modifier = Modifier.fillMaxSize(),
                            )

                            AppTab.Image -> ImageEncryptionScreen(
                                engine = engine,
                                imageFiles = imageFiles,
                                sharedKey = sharedKey,
                                onOpenKeys = { tab = AppTab.Keys },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingToolbarItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    if (selected) {
        FilledTonalButton(
            onClick = onClick,
            contentPadding = contentPadding,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label)
        }
    } else {
        TextButton(
            onClick = onClick,
            contentPadding = contentPadding,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label)
        }
    }
}

@Composable
private fun EncryptorScreenContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.padding(7.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            content()
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = EncryptorIcons.Warning,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatusBanner(
    text: String,
    icon: ImageVector = EncryptorIcons.CheckCircle,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
) {
    val clearLabel = stringResource(Res.string.clear)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(
                start = 12.dp,
                end = if (onClear != null) 4.dp else 12.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (onClear != null) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = EncryptorIcons.Close,
                        contentDescription = clearLabel,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompatibilityNotice(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = EncryptorIcons.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.compatibility_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StepCard(
    step: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = step.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun KeyStatusStrip(
    ready: Boolean,
    readyText: String,
    notReadyText: String,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (ready) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (ready) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (ready) EncryptorIcons.CheckCircle else EncryptorIcons.Info,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor,
            )
            Text(
                text = if (ready) readyText else notReadyText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ActiveKeyCard(
    label: String,
    detail: String,
    ready: Boolean,
    onOpenKeys: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (ready) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (ready) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    SectionCard(
        title = stringResource(Res.string.key_section),
        icon = EncryptorIcons.Key,
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            contentColor = contentColor,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (ready) EncryptorIcons.CheckCircle else EncryptorIcons.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = contentColor,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        OutlinedButton(
            onClick = onOpenKeys,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(EncryptorIcons.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.manage_keys))
        }
    }
}

@Composable
private fun SharedKeyFields(
    engine: CryptoEngine,
    state: TextFieldState,
    onSharedKeyChanged: (String) -> Unit,
    onCopied: () -> Unit,
    onError: (String) -> Unit,
    showGenerate: Boolean,
    modifier: Modifier = Modifier,
) {
    var keyVisible by remember { mutableStateOf(false) }
    val fallbackError = stringResource(Res.string.error_invalid_key)
    val showKeyLabel = stringResource(Res.string.show_key)
    val hideKeyLabel = stringResource(Res.string.hide_key)
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedSecureTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.shared_key)) },
            shape = MaterialTheme.shapes.medium,
            leadingIcon = { Icon(EncryptorIcons.Key, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        imageVector = if (keyVisible) EncryptorIcons.VisibilityOff else EncryptorIcons.Visibility,
                        contentDescription = if (keyVisible) hideKeyLabel else showKeyLabel,
                    )
                }
            },
            textObfuscationMode = if (keyVisible) {
                TextObfuscationMode.Visible
            } else {
                TextObfuscationMode.Hidden
            },
            supportingText = {
                Text("${state.text.length}/32")
            },
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showGenerate) {
                FilledTonalButton(
                    onClick = {
                        try {
                            onSharedKeyChanged(engine.generateSharedKey())
                            onError("")
                        } catch (failure: Exception) {
                            onError(failure.message ?: fallbackError)
                        }
                    },
                ) {
                    Icon(
                        EncryptorIcons.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.generate_id))
                }
            }
            OutlinedButton(
                onClick = {
                    if (state.text.isNotEmpty()) {
                        scope.launch {
                            clipboard.setClipEntry(plainTextClipEntry(state.text.toString()))
                            onCopied()
                        }
                    }
                },
                enabled = state.text.isNotEmpty(),
            ) {
                Icon(
                    EncryptorIcons.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.copy_shared_key))
            }
        }
    }
}

@Composable
private fun KeysScreen(
    engine: CryptoEngine,
    platformActions: ImageFileActions,
    sharedKey: String,
    keyPair: RsaKeyPair?,
    onSharedKeyChanged: (String) -> Unit,
    onRsaKeyPairChanged: (RsaKeyPair) -> Unit,
    onCopied: () -> Unit,
    onSharedKeySaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var role by remember { mutableStateOf(ExchangeRole.Receiver) }
    var publicKey by remember { mutableStateOf(keyPair?.publicKey.orEmpty()) }
    var privateKey by remember { mutableStateOf(keyPair?.privateKey.orEmpty()) }
    var receiverDone by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val fallbackError = stringResource(Res.string.error_invalid_key)
    val notSharedKeyError = stringResource(Res.string.error_not_shared_key)

    val receivedCiphertextState = rememberTextFieldState()
    val sentCiphertextState = rememberTextFieldState()

    fun updateSharedKey(value: String) {
        onSharedKeyChanged(value)
        sentCiphertextState.clearTextIfNotEmpty()
        receiverDone = false
    }

    val sharedKeyState = rememberSyncedTextFieldState(sharedKey) { value -> updateSharedKey(value) }
    val publicKeyState = rememberSyncedTextFieldState(publicKey) { value ->
        publicKey = value
        sentCiphertextState.clearTextIfNotEmpty()
        onRsaKeyPairChanged(RsaKeyPair(value, privateKey))
    }
    val privateKeyState = rememberSyncedTextFieldState(privateKey) { value ->
        privateKey = value
        onRsaKeyPairChanged(RsaKeyPair(publicKey, value))
    }

    LaunchedEffect(keyPair) {
        val pair = keyPair ?: return@LaunchedEffect
        if (publicKey != pair.publicKey) publicKey = pair.publicKey
        if (privateKey != pair.privateKey) privateKey = pair.privateKey
    }

    EncryptorScreenContainer(modifier = modifier) {
        Text(
            text = stringResource(Res.string.keys_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.choose_role),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = role == ExchangeRole.Receiver,
                    onClick = { role = ExchangeRole.Receiver; error = "" },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = { Text(stringResource(Res.string.role_receiver)) },
                )
                SegmentedButton(
                    selected = role == ExchangeRole.Sender,
                    onClick = { role = ExchangeRole.Sender; error = "" },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text(stringResource(Res.string.role_sender)) },
                )
            }
        }

        when (role) {
            ExchangeRole.Receiver -> {
                StepCard(
                    step = 1,
                    title = stringResource(Res.string.receiver_step1_title),
                    description = stringResource(Res.string.receiver_step1_desc),
                ) {
                    KeyStatusStrip(
                        ready = publicKey.isNotEmpty() && privateKey.isNotEmpty(),
                        readyText = stringResource(Res.string.receiver_pair_ready),
                        notReadyText = stringResource(Res.string.receiver_pair_missing),
                    )
                    FilledTonalButton(
                        onClick = {
                            try {
                                val pair = engine.generateRsaKeyPair()
                                publicKey = pair.publicKey
                                privateKey = pair.privateKey
                                onRsaKeyPairChanged(pair)
                                error = ""
                            } catch (failure: Exception) {
                                error = failure.message ?: fallbackError
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(
                            EncryptorIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.generate_rsa))
                    }
                }

                StepCard(
                    step = 2,
                    title = stringResource(Res.string.receiver_step2_title),
                    description = stringResource(Res.string.receiver_step2_desc),
                ) {
                    OutlinedTextField(
                        state = publicKeyState,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.public_key)) },
                        lineLimits = TextFieldLineLimits.MultiLine(
                            minHeightInLines = 3,
                            maxHeightInLines = 5,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        leadingIcon = { Icon(EncryptorIcons.Key, contentDescription = null) },
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (publicKeyState.text.isNotEmpty()) {
                                    scope.launch {
                                        clipboard.setClipEntry(
                                            plainTextClipEntry(publicKeyState.text.toString()),
                                        )
                                        onCopied()
                                    }
                                }
                            },
                            enabled = publicKeyState.text.isNotEmpty(),
                        ) {
                            Icon(
                                EncryptorIcons.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.copy_public_key))
                        }
                        OutlinedButton(
                            onClick = {
                                if (publicKeyState.text.isNotEmpty()) {
                                    platformActions.shareText(publicKeyState.text.toString()) {
                                        error = it
                                    }
                                }
                            },
                            enabled = publicKeyState.text.isNotEmpty(),
                        ) {
                            Icon(
                                EncryptorIcons.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.share_public_key))
                        }
                    }
                }

                StepCard(
                    step = 3,
                    title = stringResource(Res.string.receiver_step3_title),
                    description = stringResource(Res.string.receiver_step3_desc),
                ) {
                    OutlinedTextField(
                        state = privateKeyState,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.private_key)) },
                        lineLimits = TextFieldLineLimits.MultiLine(
                            minHeightInLines = 2,
                            maxHeightInLines = 4,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        leadingIcon = { Icon(EncryptorIcons.Key, contentDescription = null) },
                        supportingText = { Text(stringResource(Res.string.private_key_hint)) },
                    )
                    OutlinedTextField(
                        state = receivedCiphertextState,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.encrypted_shared_key)) },
                        lineLimits = TextFieldLineLimits.MultiLine(
                            minHeightInLines = 3,
                            maxHeightInLines = 6,
                        ),
                        shape = MaterialTheme.shapes.medium,
                    )
                    Button(
                        onClick = {
                            try {
                                val decrypted = engine.decryptRsa(
                                    receivedCiphertextState.text.toString().trim(),
                                    privateKeyState.text.toString(),
                                )
                                if (isSharedKey(decrypted)) {
                                    updateSharedKey(decrypted)
                                    receivedCiphertextState.clearTextIfNotEmpty()
                                    sentCiphertextState.clearTextIfNotEmpty()
                                    receiverDone = true
                                    error = ""
                                    onSharedKeySaved()
                                } else {
                                    receiverDone = false
                                    error = notSharedKeyError
                                }
                            } catch (failure: Exception) {
                                receiverDone = false
                                error = failure.message ?: fallbackError
                            }
                        },
                        enabled = receivedCiphertextState.text.isNotBlank() && privateKeyState.text.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(
                            EncryptorIcons.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.decrypt_and_save))
                    }
                    if (receiverDone) {
                        StatusBanner(text = stringResource(Res.string.receiver_done))
                    }
                }

                SectionCard(
                    title = stringResource(Res.string.algorithm_aes),
                    icon = EncryptorIcons.Key,
                ) {
                    SharedKeyFields(
                        engine = engine,
                        state = sharedKeyState,
                        onSharedKeyChanged = { value -> updateSharedKey(value) },
                        onCopied = onCopied,
                        onError = { error = it },
                        showGenerate = false,
                    )
                }
            }

            ExchangeRole.Sender -> {
                StepCard(
                    step = 1,
                    title = stringResource(Res.string.sender_step1_title),
                    description = stringResource(Res.string.sender_step1_desc),
                ) {
                    KeyStatusStrip(
                        ready = publicKeyState.text.isNotEmpty(),
                        readyText = stringResource(Res.string.receiver_key_ready),
                        notReadyText = stringResource(Res.string.receiver_key_missing),
                    )
                    OutlinedTextField(
                        state = publicKeyState,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.receiver_public_key)) },
                        lineLimits = TextFieldLineLimits.MultiLine(
                            minHeightInLines = 3,
                            maxHeightInLines = 5,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        leadingIcon = { Icon(EncryptorIcons.Key, contentDescription = null) },
                    )
                }

                StepCard(
                    step = 2,
                    title = stringResource(Res.string.sender_step2_title),
                    description = stringResource(Res.string.sender_step2_desc),
                ) {
                    SharedKeyFields(
                        engine = engine,
                        state = sharedKeyState,
                        onSharedKeyChanged = { value -> updateSharedKey(value) },
                        onCopied = onCopied,
                        onError = { error = it },
                        showGenerate = true,
                    )
                }

                StepCard(
                    step = 3,
                    title = stringResource(Res.string.sender_step3_title),
                    description = stringResource(Res.string.sender_step3_desc),
                ) {
                    val readyToEncrypt =
                        publicKeyState.text.isNotEmpty() && sharedKeyState.text.toString().length == 32
                    KeyStatusStrip(
                        ready = readyToEncrypt,
                        readyText = stringResource(Res.string.sender_ready),
                        notReadyText = stringResource(Res.string.sender_not_ready_keys),
                    )
                    Button(
                        onClick = {
                            try {
                                sentCiphertextState.setTextAndPlaceCursorAtEnd(
                                    engine.encryptRsa(
                                        sharedKeyState.text.toString(),
                                        publicKeyState.text.toString(),
                                    ),
                                )
                                error = ""
                            } catch (failure: Exception) {
                                sentCiphertextState.clearTextIfNotEmpty()
                                error = failure.message ?: fallbackError
                            }
                        },
                        enabled = readyToEncrypt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(
                            EncryptorIcons.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.encrypt_shared_key))
                    }
                    if (sentCiphertextState.text.isNotEmpty()) {
                        OutlinedTextField(
                            state = sentCiphertextState,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(Res.string.encrypted_shared_key)) },
                            lineLimits = TextFieldLineLimits.MultiLine(
                                minHeightInLines = 3,
                                maxHeightInLines = 6,
                            ),
                            readOnly = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (sentCiphertextState.text.isNotEmpty()) {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                plainTextClipEntry(sentCiphertextState.text.toString()),
                                            )
                                            onCopied()
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    EncryptorIcons.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(Res.string.copy_ciphertext))
                            }
                            OutlinedButton(
                                onClick = {
                                    if (sentCiphertextState.text.isNotEmpty()) {
                                        platformActions.shareText(sentCiphertextState.text.toString()) {
                                            error = it
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    EncryptorIcons.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(Res.string.share_ciphertext))
                            }
                        }
                        StatusBanner(text = stringResource(Res.string.sender_done))
                    }
                }
            }
        }

        if (error.isNotEmpty()) {
            ErrorBanner(message = error)
        }

        CompatibilityNotice()
    }
}

@Composable
private fun OperationSelector(
    operation: Operation,
    onOperationChange: (Operation) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = operation == Operation.Encrypt,
            onClick = { onOperationChange(Operation.Encrypt) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            label = { Text(stringResource(Res.string.encrypt)) },
        )
        SegmentedButton(
            selected = operation == Operation.Decrypt,
            onClick = { onOperationChange(Operation.Decrypt) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            label = { Text(stringResource(Res.string.decrypt)) },
        )
    }
}

@Composable
private fun TextEncryptionScreen(
    engine: CryptoEngine,
    platformActions: ImageFileActions,
    sharedKey: String,
    incomingText: String?,
    onCopied: () -> Unit,
    onOpenKeys: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var operation by remember { mutableStateOf(Operation.Encrypt) }
    var error by remember { mutableStateOf("") }
    val inputState = rememberTextFieldState(initialText = incomingText.orEmpty())
    val outputState = rememberTextFieldState()
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val fallbackError = stringResource(Res.string.error_invalid_key)

    LaunchedEffect(incomingText) {
        if (incomingText != null) {
            inputState.setTextIfChanged(incomingText)
        }
    }

    EncryptorScreenContainer(modifier = modifier) {
        OperationSelector(
            operation = operation,
            onOperationChange = { newOperation ->
                operation = newOperation
                outputState.clearTextIfNotEmpty()
                error = ""
            },
        )

        ActiveKeyCard(
            label = stringResource(Res.string.shared_key),
            detail = "${sharedKey.length}/32",
            ready = sharedKey.length == 32,
            onOpenKeys = onOpenKeys,
        )

        SectionCard(
            title = stringResource(Res.string.input_section),
            icon = EncryptorIcons.TextFields,
        ) {
            OutlinedTextField(
                state = inputState,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.input)) },
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = 5,
                    maxHeightInLines = 10,
                ),
                shape = MaterialTheme.shapes.medium,
            )
            Button(
                onClick = {
                    try {
                        val input = inputState.text.toString()
                        val result = if (operation == Operation.Encrypt) {
                            engine.encryptAes(input, sharedKey)
                        } else {
                            engine.decryptAes(input, sharedKey)
                        }
                        outputState.setTextAndPlaceCursorAtEnd(result)
                        error = ""
                    } catch (failure: Exception) {
                        outputState.clearTextIfNotEmpty()
                        error = failure.message ?: fallbackError
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = if (operation == Operation.Encrypt) EncryptorIcons.Lock else EncryptorIcons.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(
                        if (operation == Operation.Encrypt) Res.string.encrypt else Res.string.decrypt,
                    ),
                )
            }
        }

        if (error.isNotEmpty()) {
            ErrorBanner(message = error)
        }

        SectionCard(
            title = stringResource(Res.string.output_section),
            icon = EncryptorIcons.CheckCircle,
        ) {
            OutlinedTextField(
                state = outputState,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.output)) },
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = 5,
                    maxHeightInLines = 10,
                ),
                readOnly = true,
                shape = MaterialTheme.shapes.medium,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        if (outputState.text.isNotEmpty()) {
                            scope.launch {
                                clipboard.setClipEntry(plainTextClipEntry(outputState.text.toString()))
                                onCopied()
                            }
                        }
                    },
                    enabled = outputState.text.isNotEmpty(),
                ) {
                    Icon(
                        EncryptorIcons.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.copy))
                }
                OutlinedButton(
                    onClick = {
                        if (outputState.text.isNotEmpty()) {
                            platformActions.shareText(outputState.text.toString()) { error = it }
                        }
                    },
                    enabled = outputState.text.isNotEmpty(),
                ) {
                    Icon(
                        EncryptorIcons.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.share))
                }
            }
        }

        CompatibilityNotice()
    }
}

private fun isSharedKey(value: String): Boolean =
    value.length == 32 && value.all { it in "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789" }

@Composable
private fun ImageEncryptionScreen(
    engine: CryptoEngine,
    imageFiles: ImageFileActions,
    sharedKey: String,
    onOpenKeys: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputState = rememberTextFieldState()
    var operation by remember { mutableStateOf(Operation.Encrypt) }
    var inputIsImage by remember { mutableStateOf(false) }
    var inputIsEncryptedFile by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf("") }
    var outputIsEncrypted by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val fallbackError = stringResource(Res.string.error_invalid_key)

    fun clearInput() {
        inputState.clearTextIfNotEmpty()
        inputIsImage = false
        inputIsEncryptedFile = false
        output = ""
        outputIsEncrypted = false
        error = ""
    }

    EncryptorScreenContainer(modifier = modifier) {
        OperationSelector(
            operation = operation,
            onOperationChange = { newOperation ->
                operation = newOperation
                output = ""
                outputIsEncrypted = false
                error = ""
            },
        )
        ActiveKeyCard(
            label = stringResource(Res.string.shared_key),
            detail = "${sharedKey.length}/32",
            ready = sharedKey.length == 32,
            onOpenKeys = onOpenKeys,
        )

        SectionCard(
            title = stringResource(Res.string.input_section),
            icon = EncryptorIcons.Image,
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = {
                    imageFiles.pickImage(
                        onSelected = {
                            if (it != null) {
                                inputState.setTextAndPlaceCursorAtEnd(it)
                                inputIsImage = true
                                inputIsEncryptedFile = false
                                output = ""
                                outputIsEncrypted = false
                                error = ""
                            }
                        },
                        onFailure = { error = it },
                    )
                }) {
                    Icon(
                        EncryptorIcons.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.pick_image))
                }
                OutlinedButton(onClick = {
                    imageFiles.pickEncryptedFile(
                        onSelected = {
                            if (it != null) {
                                inputState.setTextAndPlaceCursorAtEnd(it)
                                inputIsImage = false
                                inputIsEncryptedFile = true
                                output = ""
                                outputIsEncrypted = false
                                error = ""
                            }
                        },
                        onFailure = { error = it },
                    )
                }) {
                    Icon(
                        EncryptorIcons.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.open_encrypted_file))
                }
            }
            when {
                inputIsImage -> StatusBanner(
                    text = stringResource(Res.string.image_selected),
                    icon = EncryptorIcons.Image,
                    onClear = ::clearInput,
                )

                inputIsEncryptedFile -> StatusBanner(
                    text = stringResource(Res.string.encrypted_file_selected),
                    icon = EncryptorIcons.FolderOpen,
                    onClear = ::clearInput,
                )

                else -> OutlinedTextField(
                    state = inputState,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.input)) },
                    lineLimits = TextFieldLineLimits.MultiLine(
                        minHeightInLines = 5,
                        maxHeightInLines = 10,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    supportingText = { Text(stringResource(Res.string.image_hint)) },
                )
            }
            Button(
                onClick = {
                    try {
                        val input = inputState.text.toString()
                        if (operation == Operation.Encrypt) {
                            output = engine.encryptImageData(input, sharedKey)
                            outputIsEncrypted = true
                        } else {
                            output = engine.decryptImageData(input, sharedKey)
                            outputIsEncrypted = false
                        }
                        error = ""
                    } catch (failure: Exception) {
                        output = ""
                        outputIsEncrypted = false
                        error = failure.message ?: fallbackError
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = if (operation == Operation.Encrypt) EncryptorIcons.Lock else EncryptorIcons.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(
                        if (operation == Operation.Encrypt) Res.string.encrypt else Res.string.decrypt,
                    ),
                )
            }
        }

        if (error.isNotEmpty()) {
            ErrorBanner(message = error)
        }

        AnimatedVisibility(visible = output.isNotEmpty()) {
            SectionCard(
                title = stringResource(Res.string.output_section),
                icon = EncryptorIcons.CheckCircle,
            ) {
                StatusBanner(
                    text = stringResource(
                        if (outputIsEncrypted) {
                            Res.string.encrypted_file_ready
                        } else {
                            Res.string.decrypted_image_ready
                        },
                    ),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (outputIsEncrypted) {
                        FilledTonalButton(onClick = {
                            imageFiles.saveEncryptedFile(output) { error = it }
                        }) {
                            Icon(
                                EncryptorIcons.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.save_encrypted_file))
                        }
                        OutlinedButton(onClick = {
                            imageFiles.shareEncryptedFile(output) { error = it }
                        }) {
                            Icon(
                                EncryptorIcons.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.share_encrypted_file))
                        }
                    } else {
                        FilledTonalButton(onClick = {
                            imageFiles.saveDecryptedImage(output) { error = it }
                        }) {
                            Icon(
                                EncryptorIcons.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.save_decrypted_image))
                        }
                    }
                }
            }
        }

        CompatibilityNotice()
    }
}
