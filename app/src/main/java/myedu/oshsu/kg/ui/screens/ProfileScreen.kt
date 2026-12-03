package myedu.oshsu.kg.ui.screens

import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import myedu.oshsu.kg.DebugLogger
import myedu.oshsu.kg.MainViewModel
import myedu.oshsu.kg.PaymentDetail
import myedu.oshsu.kg.PaymentTypeIds
import myedu.oshsu.kg.SavedAccount
import myedu.oshsu.kg.R
import myedu.oshsu.kg.secretDebugTrigger
import myedu.oshsu.kg.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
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
            Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.profile), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Account-switcher: overlapping avatars when ≥2 accounts, + icon otherwise
                    val accounts = vm.savedAccounts
                    val hasMultiple = accounts.size > 1
                    IconButton(onClick = { vm.showAccountSwitcher = true }) {
                        if (hasMultiple) {
                            val activeId = vm.getActiveAccountId()
                            val active = accounts.find { it.id == activeId } ?: accounts.first()
                            val other = accounts.firstOrNull { it.id != activeId } ?: accounts.first()
                            val surfaceColor = MaterialTheme.colorScheme.surface
                            // Two overlapping circles: other account behind, active on top
                            Box(modifier = Modifier.size(36.dp)) {
                                AccountAvatarCircle(
                                    account = other,
                                    size = 22.dp,
                                    modifier = Modifier.align(Alignment.CenterStart)
                                )
                                AccountAvatarCircle(
                                    account = active,
                                    size = 22.dp,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .border(1.5.dp, surfaceColor, CircleShape)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = stringResource(R.string.desc_add_account),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = { vm.showSettingsScreen = true },
                        modifier = Modifier.secretDebugTrigger {
                            vm.isDebugPipVisible = !vm.isDebugPipVisible
                            val msg = if (vm.isDebugPipVisible) context.getString(R.string.debug_enabled) else context.getString(R.string.debug_disabled)
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            DebugLogger.log("UI", msg)
                        }
                    ) { Icon(Icons.Outlined.Settings, stringResource(R.string.desc_settings), tint = MaterialTheme.colorScheme.onSurface) }
                }
            }

            Spacer(Modifier.height(24.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(128.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                key(displayPhoto, vm.avatarRefreshTrigger) {
                        AsyncImage(
                        model = ImageRequest.Builder(context).data(displayPhoto).crossfade(true).setParameter("retry_hash", vm.avatarRefreshTrigger).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Text(user?.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(24.dp))

            // --- ACTION BUTTONS (Personal Info / Edit Profile) ---
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.Center, 
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileActionButton(
                    text = stringResource(R.string.personal),
                    icon = Icons.Default.Person,
                    onClick = { vm.showPersonalInfoScreen = true },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    glassmorphismEnabled = vm.glassmorphismEnabled
                )
                
                Spacer(Modifier.width(16.dp))
                
                ProfileActionButton(
                    text = stringResource(R.string.edit_profile),
                    icon = Icons.Default.Edit,
                    onClick = { vm.showEditProfileScreen = true },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    glassmorphismEnabled = vm.glassmorphismEnabled
                )
            }

            Spacer(Modifier.height(32.dp))

            val isActiveStudent = vm.isActiveStudent
            val lsDebts = vm.lsDebt.filter { it.getDebt() > 0 }
            val hasActiveTuitionCard = (isActiveStudent && pay != null) || lsDebts.isNotEmpty()
            if (hasActiveTuitionCard) {
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(), 
                    glassmorphismEnabled = vm.glassmorphismEnabled,
                    onClick = { vm.fetchTuitionDetails() }
                ) {
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { 
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.tuition_contract), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                            Icon(Icons.Outlined.Payments, null, tint = MaterialTheme.colorScheme.primary) 
                        }
                        if (pay != null) {
                            Spacer(Modifier.height(12.dp))
                            val contractDisplayedPaidAmount = vm.contractPaidAmount ?: pay.paid_summa ?: 0.0
                            val contractDisplayedTotalAmount = vm.contractTotalAmount ?: pay.need_summa ?: 0.0
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Column { Text(stringResource(R.string.paid), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Text("${contractDisplayedPaidAmount.toInt()} ${stringResource(R.string.currency_kgs)}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF00FF88)) }; Column(horizontalAlignment = Alignment.End) { Text(stringResource(R.string.total), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Text("${contractDisplayedTotalAmount.toInt()} ${stringResource(R.string.currency_kgs)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) } }
                            val lsDebtTotal = lsDebts.sumOf { it.getDebt() }
                            val residualDebt = pay.getDebt() - lsDebtTotal
                            if (residualDebt > 0) { Spacer(Modifier.height(8.dp)); HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.remaining, residualDebt.toInt()), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
                        }
                        
                        if (lsDebts.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(8.dp))
                            lsDebts.forEach { item ->
                                val itemTitle = getPaymentTypeLabel(
                                    paymentTypeId = item.payment_type?.id,
                                    fallbackTitle = item.payment_type?.title
                                ) ?: stringResource(R.string.remaining, item.getDebt().toInt())
                                Row(
                                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = itemTitle,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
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
                        
                        // Combine warnings from Pay API and Profile Data
                        val combinedWarnings = remember(pay, profile) {
                            val list = pay?.access_message?.toMutableList() ?: mutableListOf()
                            
                            // Check Library Debt from Profile (if not already reported by API)
                            if (profile?.is_library_debt == true) {
                                if (list.none { it.contains("библиотек", true) }) {
                                    list.add("FORCE_LIB_DEBT")
                                }
                            }
                            
                            // Check Academic Debt from Profile (if not already reported by API)
                            if (!profile?.student_debt_transcript.isNullOrEmpty()) {
                                if (list.none { it.contains("академ", true) }) {
                                    list.add("FORCE_ACADEM_DEBT")
                                }
                            }
                            list
                        }

                        if (combinedWarnings.isNotEmpty()) { 
                            Spacer(Modifier.height(12.dp)); 
                            HorizontalDivider(Modifier.padding(bottom=8.dp), color=MaterialTheme.colorScheme.outlineVariant); 
                            
                            combinedWarnings.forEach { rawMsg ->
                                // TRANSLATION LOGIC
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

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) { 
                                    Icon(Icons.Outlined.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)); 
                                    Spacer(Modifier.width(8.dp)); 
                                    Text(localizedMsg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium) 
                                } 
                            } 
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }

            InfoSection(stringResource(R.string.documents), vm.themeMode)
            
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max), 
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BeautifulDocButton(
                    text = stringResource(R.string.reference), 
                    icon = Icons.Default.Description, 
                    themeMode = vm.themeMode, 
                    modifier = Modifier.weight(1f).fillMaxHeight(), 
                    glassmorphismEnabled = vm.glassmorphismEnabled,
                    onClick = { vm.showReferenceScreen = true }
                )
                BeautifulDocButton(
                    text = stringResource(R.string.transcript), 
                    icon = Icons.Outlined.School, 
                    themeMode = vm.themeMode, 
                    isLoading = vm.isTranscriptLoading, 
                    modifier = Modifier.weight(1f).fillMaxHeight(), 
                    glassmorphismEnabled = vm.glassmorphismEnabled,
                    onClick = { vm.fetchTranscript() }
                )
            }
            
            Spacer(Modifier.height(24.dp)); InfoSection(stringResource(R.string.academic), vm.themeMode)
            DetailCard(Icons.Outlined.School, stringResource(R.string.faculty), facultyName, vm.themeMode, vm.glassmorphismEnabled); DetailCard(Icons.Outlined.Book, stringResource(R.string.speciality), specialityName, vm.themeMode, vm.glassmorphismEnabled)
            Spacer(Modifier.height(24.dp)); InfoSection(stringResource(R.string.personal), vm.themeMode)
            DetailCard(Icons.Outlined.Badge, stringResource(R.string.passport), profile?.pdsstudentinfo?.getFullPassport() ?: "-", vm.themeMode, vm.glassmorphismEnabled); DetailCard(Icons.Outlined.Phone, stringResource(R.string.phone), profile?.pdsstudentinfo?.phone ?: "-", vm.themeMode, vm.glassmorphismEnabled)
            Spacer(Modifier.height(32.dp)); Button(onClick = { vm.logout() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer), modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.log_out)) }; Spacer(Modifier.height(130.dp))
        }
    }

    // --- TUITION SHEET ---
    if (vm.showTuitionSheet) {
        ModalBottomSheet(
            onDismissRequest = { vm.showTuitionSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.statusBars
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = stringResource(R.string.tuition_history), 
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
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
                        if (
                            selectedPaymentTypeId != null &&
                            selectedPaymentTypeId !in availablePaymentTypeIds
                        ) {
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
                            edgePadding = 0.dp
                        ) {
                            availablePaymentTypeIds.forEach { paymentTypeId ->
                                Tab(
                                    selected = selectedPaymentTypeId == paymentTypeId,
                                    onClick = { selectedPaymentTypeId = paymentTypeId },
                                    text = {
                                        Text(
                                            text = getPaymentTypeLabel(paymentTypeId, null)
                                                ?: paymentTypeId.toString(),
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredTuitionDetails) { item ->
                            TuitionDetailItem(item, context, clipboardManager, vm.glassmorphismEnabled)
                        }
                        item { Spacer(Modifier.height(32.dp)) }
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
    val remaining = item.getRemaining()
    val isFullyPaid = remaining <= 5.0 
    
    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    
    val shape = RoundedCornerShape(12.dp)
    val copiedMsg = stringResource(R.string.ls_copied)

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = shape,
        modifier = Modifier.fillMaxWidth().then(if(glassmorphismEnabled) Modifier.border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha=0.2f), shape) else Modifier)
    ) {
        Column(Modifier.padding(16.dp)) {
            // Header: Semester & Year
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

            // LS (Requisite) - Highlighted if debt exists
            if (item.ls != null) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp), 
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.tuition_requisite),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        clipboardManager.setText(AnnotatedString("${item.ls}"))
                                        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                                    },
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    
                    // Status Badge
                    if (isFullyPaid) {
                        Surface(
                            color = Color(0xFFE8F5E9),
                            contentColor = Color(0xFF2E7D32),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.paid),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.remaining, remaining.toInt()),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Financials
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(text = stringResource(R.string.total), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = "${item.total?.toInt() ?: 0}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = stringResource(R.string.paid), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = "${item.paid?.toInt() ?: 0}", fontWeight = FontWeight.SemiBold, color = Color(0xFF4CAF50))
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
    val sizeModifier = modifier.defaultMinSize(minHeight = 48.dp)
    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.3f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = shape,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (glassmorphismEnabled) 0.dp else 2.dp),
        modifier = sizeModifier
            .then(
                if (glassmorphismEnabled) {
                    Modifier.border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), shape)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize() 
        ) {
            Icon(icon, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }
    }
}

/** Single circular avatar for an account. Shows the cached/remote image, or the first
 *  letter of the display name as a fallback. Used by the overlapping-avatars indicator
 *  in the Profile screen top bar. */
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
