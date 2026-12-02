package myedu.oshsu.kg.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import myedu.oshsu.kg.DebugLogger
import myedu.oshsu.kg.MainViewModel
import myedu.oshsu.kg.PaymentDetail
import myedu.oshsu.kg.PaymentTypeIds
import myedu.oshsu.kg.R
import myedu.oshsu.kg.SavedAccount
import myedu.oshsu.kg.secretDebugTrigger
import myedu.oshsu.kg.ui.components.*
import myedu.oshsu.kg.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val semantic = LocalSemanticColors.current
    val user = vm.userData
    val profile = vm.profileData
    val pay = vm.payStatus
    val lang = vm.language

    val displayPhoto = vm.customPhotoUri ?: vm.cachedAvatarUri ?: profile?.avatar
    val displayName = vm.customName ?: "${user?.last_name ?: ""} ${user?.name ?: ""}".trim().ifEmpty { stringResource(R.string.student_default) }

    val facultyName = profile?.studentMovement?.faculty?.get(lang) ?: profile?.studentMovement?.speciality?.faculty?.get(lang) ?: "-"
    val specialityName = profile?.studentMovement?.speciality?.get(lang) ?: "-"

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(16.dp))

            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profile),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val accounts = vm.savedAccounts
                    val hasMultiple = accounts.size > 1
                    Surface(
                        onClick = { vm.showAccountSwitcher = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (vm.glassmorphismEnabled) 0.55f else 0.9f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_account_switcher_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (hasMultiple) {
                                val activeId = vm.getActiveAccountId()
                                val active = accounts.find { it.id == activeId } ?: accounts.first()
                                val other = accounts.firstOrNull { it.id != activeId } ?: accounts.first()
                                val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                Box(modifier = Modifier.size(34.dp)) {
                                    AccountAvatarCircle(
                                        account = other,
                                        size = 21.dp,
                                        modifier = Modifier.align(Alignment.CenterStart)
                                    )
                                    AccountAvatarCircle(
                                        account = active,
                                        size = 21.dp,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .border(1.5.dp, surfaceColor, CircleShape)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = stringResource(R.string.desc_add_account),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { vm.showSettingsScreen = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (vm.glassmorphismEnabled) 0.55f else 0.9f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_settings_button")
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
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Expressive Profile Hero Card
            ThemedCard(
                modifier = Modifier.fillMaxWidth(),
                materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
                glassmorphismEnabled = vm.glassmorphismEnabled
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                    )
                                )
                            )
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        key(displayPhoto, vm.avatarRefreshTrigger) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(displayPhoto)
                                    .crossfade(true)
                                    .setParameter("retry_hash", vm.avatarRefreshTrigger)
                                    .build(),
                                contentDescription = stringResource(R.string.desc_profile_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    if (!user?.email.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = user?.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (vm.isGraduated) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.School, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.graduated_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Action pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileActionButton(
                            text = stringResource(R.string.personal),
                            icon = Icons.Default.Person,
                            onClick = { vm.showPersonalInfoScreen = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("profile_personal_info_button"),
                            glassmorphismEnabled = vm.glassmorphismEnabled
                        )

                        ProfileActionButton(
                            text = stringResource(R.string.edit_profile),
                            icon = Icons.Default.Edit,
                            onClick = { vm.showEditProfileScreen = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("profile_edit_button"),
                            glassmorphismEnabled = vm.glassmorphismEnabled
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Tuition Contract Card (hidden for graduated/inactive students with no active payStatus or debt)
            val isActiveStudent = vm.isActiveStudent
            val lsDebts = vm.lsDebt.filter { it.getDebt() > 0 }
            val hasActiveTuitionCard = (isActiveStudent && pay != null) || lsDebts.isNotEmpty()
            if (hasActiveTuitionCard) {
                ThemedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_tuition_card"),
                    materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    glassmorphismEnabled = vm.glassmorphismEnabled,
                    onClick = { vm.fetchTuitionDetails() }
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Payments,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.tuition_contract),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (pay != null) {
                            Spacer(Modifier.height(16.dp))
                            val contractDisplayedPaidAmount = vm.contractPaidAmount ?: pay.paid_summa ?: 0.0
                            val contractDisplayedTotalAmount = vm.contractTotalAmount ?: pay.need_summa ?: 0.0
                            val paidRatio = if (contractDisplayedTotalAmount > 0.0) {
                                (contractDisplayedPaidAmount / contractDisplayedTotalAmount).toFloat().coerceIn(0f, 1f)
                            } else 1f

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.paid),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${contractDisplayedPaidAmount.toInt()} ${stringResource(R.string.currency_kgs)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = semantic.success
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = stringResource(R.string.total),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${contractDisplayedTotalAmount.toInt()} ${stringResource(R.string.currency_kgs)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { paidRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = semantic.success,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )

                            val lsDebtTotal = lsDebts.sumOf { it.getDebt() }
                            val residualDebt = pay.getDebt() - lsDebtTotal
                            if (residualDebt > 0) {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.remaining, residualDebt.toInt()),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        if (lsDebts.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.height(10.dp))
                            lsDebts.forEach { item ->
                                val itemTitle = getPaymentTypeLabel(
                                    paymentTypeId = item.payment_type?.id,
                                    fallbackTitle = item.payment_type?.title
                                ) ?: stringResource(R.string.remaining, item.getDebt().toInt())
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = itemTitle,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )
                                    Text(
                                        text = "${item.getDebt().toInt()} ${stringResource(R.string.currency_kgs)}",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        val combinedWarnings = remember(pay, profile) {
                            val list = pay?.access_message?.toMutableList() ?: mutableListOf()
                            if (profile?.is_library_debt == true) {
                                if (list.none { it.contains("библиотек", true) }) {
                                    list.add("FORCE_LIB_DEBT")
                                }
                            }
                            if (!profile?.student_debt_transcript.isNullOrEmpty()) {
                                if (list.none { it.contains("академ", true) }) {
                                    list.add("FORCE_ACADEM_DEBT")
                                }
                            }
                            list
                        }

                        if (combinedWarnings.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    combinedWarnings.forEach { rawMsg ->
                                        val localizedMsg = remember(rawMsg, lang) {
                                            val lowerMsg = rawMsg.lowercase()
                                            when {
                                                rawMsg == "FORCE_ACADEM_DEBT" -> {
                                                    val count = profile?.student_debt_transcript?.size ?: 0
                                                    context.getString(R.string.access_msg_academic, count)
                                                }
                                                rawMsg == "FORCE_LIB_DEBT" -> {
                                                    val count = profile?.studentlibrary?.size ?: 0
                                                    if (count > 0) context.getString(R.string.access_msg_library, count)
                                                    else context.getString(R.string.access_msg_library, 1)
                                                }
                                                lowerMsg.contains("контракт") -> {
                                                    val percentage = Regex("""\(\d+%\)""").find(rawMsg)?.value ?: ""
                                                    val base = context.getString(R.string.access_msg_contract)
                                                    if (percentage.isNotEmpty()) "$base $percentage" else base
                                                }
                                                lowerMsg.contains("страховк") -> context.getString(R.string.access_msg_insurance)
                                                lowerMsg.contains("академ") -> {
                                                    val count = profile?.student_debt_transcript?.size ?: 0
                                                    if (count > 0) context.getString(R.string.access_msg_academic, count)
                                                    else context.getString(R.string.access_msg_academic, 1)
                                                }
                                                lowerMsg.contains("библиотек") -> {
                                                    val count = profile?.studentlibrary?.size ?: 0
                                                    if (count > 0) context.getString(R.string.access_msg_library, count)
                                                    else context.getString(R.string.access_msg_library, 1)
                                                }
                                                else -> rawMsg
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.Warning,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = localizedMsg,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }

            InfoSection(stringResource(R.string.documents), vm.themeMode)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BeautifulDocButton(
                    text = stringResource(R.string.reference),
                    icon = Icons.Default.Description,
                    themeMode = vm.themeMode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("profile_reference_button"),
                    glassmorphismEnabled = vm.glassmorphismEnabled,
                    onClick = { vm.showReferenceScreen = true }
                )
                BeautifulDocButton(
                    text = stringResource(R.string.transcript),
                    icon = Icons.Outlined.School,
                    themeMode = vm.themeMode,
                    isLoading = vm.isTranscriptLoading,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("profile_transcript_button"),
                    glassmorphismEnabled = vm.glassmorphismEnabled,
                    onClick = { vm.fetchTranscript() }
                )
            }

            Spacer(Modifier.height(24.dp))
            InfoSection(stringResource(R.string.academic), vm.themeMode)
            DetailCard(Icons.Outlined.School, stringResource(R.string.faculty), facultyName, vm.themeMode, vm.glassmorphismEnabled)
            DetailCard(Icons.Outlined.Book, stringResource(R.string.speciality), specialityName, vm.themeMode, vm.glassmorphismEnabled)

            Spacer(Modifier.height(16.dp))
            InfoSection(stringResource(R.string.personal), vm.themeMode)
            DetailCard(Icons.Outlined.Badge, stringResource(R.string.passport), profile?.pdsstudentinfo?.getFullPassport() ?: "-", vm.themeMode, vm.glassmorphismEnabled)
            DetailCard(Icons.Outlined.Phone, stringResource(R.string.phone), profile?.pdsstudentinfo?.phone ?: "-", vm.themeMode, vm.glassmorphismEnabled)

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { vm.logout() },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("profile_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.log_out),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(124.dp))
        }
    }

    // --- TUITION SHEET ---
    if (vm.showTuitionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { vm.showTuitionSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
            windowInsets = WindowInsets.statusBars
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.tuition_history),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )

                if (vm.isTuitionLoading) {
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val availablePaymentTypeIds = remember(vm.tuitionDetails) {
                        vm.tuitionDetails
                            .mapNotNull { it.sourcePaymentTypeId }
                            .filter { it in PaymentTypeIds.TUITION_HISTORY }
                            .distinct()
                    }
                    var selectedPaymentTypeId by remember(availablePaymentTypeIds) {
                        mutableStateOf(availablePaymentTypeIds.firstOrNull())
                    }
                    LaunchedEffect(availablePaymentTypeIds) {
                        if (selectedPaymentTypeId != null && selectedPaymentTypeId !in availablePaymentTypeIds) {
                            selectedPaymentTypeId = availablePaymentTypeIds.firstOrNull()
                        }
                    }
                    val filteredTuitionDetails = remember(vm.tuitionDetails, selectedPaymentTypeId) {
                        if (selectedPaymentTypeId == null) {
                            vm.tuitionDetails
                        } else {
                            vm.tuitionDetails.filter { it.sourcePaymentTypeId == selectedPaymentTypeId }
                        }
                    }

                    if (availablePaymentTypeIds.isNotEmpty()) {
                        val selectedTabIndex = availablePaymentTypeIds.indexOf(selectedPaymentTypeId).coerceAtLeast(0)
                        ScrollableTabRow(
                            selectedTabIndex = selectedTabIndex,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            edgePadding = 0.dp
                        ) {
                            availablePaymentTypeIds.forEach { paymentTypeId ->
                                Tab(
                                    selected = selectedPaymentTypeId == paymentTypeId,
                                    onClick = { selectedPaymentTypeId = paymentTypeId },
                                    text = {
                                        Text(
                                            text = getPaymentTypeLabel(paymentTypeId, null) ?: paymentTypeId.toString(),
                                            maxLines = 1,
                                            fontWeight = if (selectedPaymentTypeId == paymentTypeId) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredTuitionDetails) { item ->
                            TuitionDetailItem(item, context, clipboardManager, vm.glassmorphismEnabled)
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
fun TuitionDetailItem(
    item: PaymentDetail,
    context: android.content.Context,
    clipboardManager: androidx.compose.ui.platform.ClipboardManager,
    glassmorphismEnabled: Boolean
) {
    val semantic = LocalSemanticColors.current
    val remaining = item.getRemaining()
    val isFullyPaid = remaining <= 5.0

    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.52f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    val shape = RoundedCornerShape(20.dp)
    val copiedMsg = stringResource(R.string.ls_copied)

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = shape,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val semesterText = if (item.id_semester != null && item.id_semester != 0) {
                    stringResource(R.string.semester_format, item.id_semester)
                } else {
                    item.semester ?: "-"
                }

                Text(
                    text = semesterText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.edu_year ?: "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            if (item.ls != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.tuition_requisite),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    clipboardManager.setText(AnnotatedString("${item.ls}"))
                                    Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = "${item.ls}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.copy),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (isFullyPaid) {
                        Surface(
                            color = semantic.successContainer,
                            contentColor = semantic.onSuccessContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(R.string.paid),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(R.string.remaining, remaining.toInt()),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${item.total?.toInt() ?: 0}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.paid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${item.paid?.toInt() ?: 0}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = semantic.success
                    )
                }
            }
        }
    }
}

@Composable
private fun getPaymentTypeLabel(paymentTypeId: Int?, fallbackTitle: String?): String? {
    return when (paymentTypeId) {
        PaymentTypeIds.CONTRACT_TUITION -> stringResource(R.string.payment_type_contract_training)
        PaymentTypeIds.DIPLOMA_FEE -> stringResource(R.string.payment_type_diploma_fee)
        PaymentTypeIds.DIPLOMA_SUPPLEMENT -> stringResource(R.string.payment_type_diploma_supplement)
        PaymentTypeIds.ACADEMIC_DEBT_PAYMENT -> stringResource(R.string.payment_type_academic_debt_payment)
        else -> fallbackTitle
    }
}

@Composable
fun ProfileActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glassmorphismEnabled: Boolean = false
) {
    val shape = RoundedCornerShape(16.dp)
    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AccountAvatarCircle(
    account: SavedAccount,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val avatarData = account.cachedAvatarPath
        ?.let { java.io.File(it).takeIf { f -> f.exists() }?.let { f -> android.net.Uri.fromFile(f).toString() } }
        ?: account.avatarUrl

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (avatarData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(avatarData).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = account.displayName.take(1).uppercase(),
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
