package myedu.oshsu.kg.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import myedu.oshsu.kg.DebugLogger
import myedu.oshsu.kg.MainActivity
import myedu.oshsu.kg.MainViewModel
import myedu.oshsu.kg.R
import myedu.oshsu.kg.secretDebugTrigger
import myedu.oshsu.kg.ui.components.OshSuLogo
import myedu.oshsu.kg.ui.components.SettingsDropdown
import myedu.oshsu.kg.ui.components.ThemedCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(vm: MainViewModel) {
    var showSettingsSheet by remember { mutableStateOf(false) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val fieldContainerColor = if (vm.glassmorphismEnabled) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = fieldContainerColor,
        unfocusedContainerColor = fieldContainerColor,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )

    BackHandler(enabled = vm.isAddingAccount) { vm.cancelAddAccount() }

    Box(modifier = Modifier.fillMaxSize()) {
        // Top bar actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (vm.isAddingAccount) {
                Surface(
                    onClick = { vm.cancelAddAccount() },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (vm.glassmorphismEnabled) 0.55f else 0.9f),
                    modifier = Modifier.size(48.dp).testTag("login_cancel_add_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cancel_add_account),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }

            Surface(
                onClick = { showSettingsSheet = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (vm.glassmorphismEnabled) 0.55f else 0.9f),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("login_settings_button")
                    .secretDebugTrigger {
                        vm.isDebugPipVisible = !vm.isDebugPipVisible
                        val msg = if (vm.isDebugPipVisible) context.getString(R.string.debug_enabled) else context.getString(R.string.debug_disabled)
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        DebugLogger.log("UI", msg)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.desc_settings),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Centered expressive sign-in content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OshSuLogo(
                    modifier = Modifier
                        .width(220.dp)
                        .height(84.dp),
                    themeMode = vm.themeMode
                )

                Spacer(Modifier.height(12.dp))

                if (vm.isAddingAccount) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.signing_in_as),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                } else {
                    Text(
                        text = stringResource(R.string.app_name_display),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(28.dp))
                }

                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    glassmorphismEnabled = vm.glassmorphismEnabled
                ) {
                    Text(
                        text = stringResource(R.string.sign_in),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(20.dp))

                    OutlinedTextField(
                        value = vm.loginEmail,
                        onValueChange = { vm.loginEmail = it },
                        label = { Text(stringResource(R.string.email)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AlternateEmail,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input"),
                        singleLine = true,
                        colors = inputColors,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        )
                    )

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = vm.loginPass,
                        onValueChange = { vm.loginPass = it },
                        label = { Text(stringResource(R.string.password)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!vm.isLoading) vm.login(vm.loginEmail, vm.loginPass)
                            }
                        ),
                        trailingIcon = {
                            val image = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                            val description = if (isPasswordVisible) stringResource(R.string.desc_hide_password) else stringResource(R.string.desc_show_password)
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(imageVector = image, contentDescription = description)
                            }
                        },
                        colors = inputColors,
                        shape = RoundedCornerShape(18.dp)
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { vm.rememberMe = !vm.rememberMe }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = vm.rememberMe,
                            onCheckedChange = { vm.rememberMe = it },
                            modifier = Modifier.testTag("login_remember_checkbox")
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.remember_me),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    AnimatedVisibility(visible = vm.errorMsg != null) {
                        vm.errorMsg?.let { msg ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = { vm.login(vm.loginEmail, vm.loginPass) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("login_submit_button"),
                        enabled = !vm.isLoading,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        if (vm.isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.sign_in),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        if (showSettingsSheet) {
            val glassmorphismEnabled = vm.glassmorphismEnabled
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) }
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 24.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SettingsDropdown(
                        label = stringResource(R.string.appearance),
                        options = listOf(
                            stringResource(R.string.follow_system) to "SYSTEM",
                            stringResource(R.string.light_mode) to "LIGHT",
                            stringResource(R.string.dark_mode) to "DARK",
                            stringResource(R.string.glass_mode) to "GLASS",
                            stringResource(R.string.glass_dark_mode) to "GLASS_DARK"
                        ),
                        currentValue = vm.themeMode,
                        onOptionSelected = { vm.setTheme(it) },
                        themeMode = vm.themeMode,
                        glassmorphismEnabled = glassmorphismEnabled
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    SettingsDropdown(
                        label = stringResource(R.string.language),
                        options = listOf("English" to "en", "Русский" to "ru", "Кыргызча" to "ky"),
                        currentValue = vm.language,
                        onOptionSelected = { selectedLang ->
                            if (vm.language != selectedLang) {
                                vm.setAppLanguage(selectedLang)
                                (context as? MainActivity)?.restartApp()
                            }
                        },
                        themeMode = vm.themeMode,
                        glassmorphismEnabled = glassmorphismEnabled
                    )
                }
            }
        }
    }
}
