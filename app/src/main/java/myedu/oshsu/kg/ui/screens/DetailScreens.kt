package myedu.oshsu.kg.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import myedu.oshsu.kg.MainViewModel
import myedu.oshsu.kg.R
import myedu.oshsu.kg.ScheduleItem
import myedu.oshsu.kg.ui.components.InfoSection
import myedu.oshsu.kg.ui.components.OshSuLogo
import myedu.oshsu.kg.ui.components.ScoreColumn
import myedu.oshsu.kg.ui.components.ThemedCard
import myedu.oshsu.kg.ui.theme.LocalSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun isValid(value: String?): Boolean {
    val s = value?.trim()
    return !s.isNullOrEmpty() && !s.equals("null", true) && s != "-" && s != "Unknown" && s != "?"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassDetailsSheet(vm: MainViewModel, item: ScheduleItem) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val lang = vm.language

    val typeResId = vm.getSubjectTypeResId(item)
    val typeName = if (typeResId != null) stringResource(typeResId) else item.subject_type?.get(lang) ?: stringResource(R.string.lesson_default)

    val groupLabel = if (item.subject_type?.name_en?.contains("Lection", true) == true) stringResource(R.string.stream) else stringResource(R.string.group)
    val groupValue = item.stream?.numeric?.toString() ?: "?"
    val timeString = vm.getTimeString(item.id_lesson)
    val activeSemester = vm.profileData?.active_semester
    val session = vm.sessionData
    val currentSemSession = session.find { it.semester?.id == activeSemester } ?: session.lastOrNull()
    val subjectGrades = currentSemSession?.subjects?.find { it.subject?.get(lang) == item.subject?.get(lang) }

    val copiedStr = stringResource(R.string.copied)
    val noMapAppStr = stringResource(R.string.no_map_app)
    val subjectDefaultStr = stringResource(R.string.subject_default)
    val descTimeStr = stringResource(R.string.desc_time)

    if (vm.showJournalSheet) {
        val journalSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { vm.showJournalSheet = false },
            sheetState = journalSheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
            windowInsets = WindowInsets.statusBars
        ) {
            JournalContent(vm)
        }
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Hero Class Header Card
            ThemedCard(
                modifier = Modifier.fillMaxWidth(),
                materialColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.glassmorphismEnabled) 0.55f else 0.72f),
                glassmorphismEnabled = vm.glassmorphismEnabled
            ) {
                Text(
                    text = item.subject?.get(lang) ?: subjectDefaultStr,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = descTimeStr,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeString,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(
                            text = typeName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    if (item.stream?.numeric != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Text(
                                text = "$groupLabel $groupValue",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            InfoSection(stringResource(R.string.current_performance), vm.themeMode)
            ThemedCard(
                modifier = Modifier.fillMaxWidth(),
                materialColor = MaterialTheme.colorScheme.surfaceContainer,
                glassmorphismEnabled = vm.glassmorphismEnabled
            ) {
                if (subjectGrades != null) {
                    val extraScore = subjectGrades.marklist?.getExtraTotal()?.takeIf { it > 0.0 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScoreColumn(stringResource(R.string.m1), subjectGrades.marklist?.point1)
                        ScoreColumn(stringResource(R.string.m2), subjectGrades.marklist?.point2)
                        ScoreColumn(stringResource(R.string.exam_short), subjectGrades.marklist?.finalScore)
                        if (extraScore != null) {
                            ScoreColumn("+", extraScore)
                        }
                        ScoreColumn(stringResource(R.string.total_short), subjectGrades.marklist?.total, true)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.no_grades),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val journalSubjectData = if (subjectGrades != null) {
                Pair(subjectGrades, currentSemSession?.semester?.id)
            } else {
                session.firstNotNullOfOrNull { sessionResp ->
                    sessionResp.subjects?.find { it.subject?.get(lang) == item.subject?.get(lang) }
                        ?.let { Pair(it, sessionResp.semester?.id) }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    journalSubjectData?.let { (subject, semesterId) ->
                        vm.openJournal(subject, semesterId)
                    }
                },
                enabled = journalSubjectData != null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("class_details_journal_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.journal),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            val teacherName = item.teacher?.get()
            if (isValid(teacherName)) {
                Spacer(Modifier.height(20.dp))
                InfoSection(stringResource(R.string.teacher), vm.themeMode)
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    materialColor = MaterialTheme.colorScheme.surfaceContainer,
                    glassmorphismEnabled = vm.glassmorphismEnabled
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = teacherName!!,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(teacherName))
                                Toast.makeText(context, copiedStr, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, stringResource(R.string.copy), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            val roomName = item.room?.name_en
            val bName = item.classroom?.building?.getName(lang)
            val bAddr = item.classroom?.building?.getAddress(lang)

            if (isValid(roomName) || isValid(bName) || isValid(bAddr)) {
                Spacer(Modifier.height(20.dp))
                InfoSection(stringResource(R.string.location), vm.themeMode)
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    materialColor = MaterialTheme.colorScheme.surfaceContainer,
                    glassmorphismEnabled = vm.glassmorphismEnabled
                ) {
                    Column {
                        if (isValid(roomName)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.MeetingRoom, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.room), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(roomName!!, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        if (isValid(roomName) && (isValid(bName) || isValid(bAddr))) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        }
                        if (isValid(bName) || isValid(bAddr)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Business, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    if (isValid(bAddr)) {
                                        Text(bAddr!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (isValid(bName)) {
                                        Text(bName!!, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                                if (isValid(bName)) {
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(bName!!))
                                            Toast.makeText(context, copiedStr, Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, stringResource(R.string.copy), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(bName)}"))
                                            try {
                                                context.startActivity(intent)
                                            } catch (e: Exception) {
                                                Toast.makeText(context, noMapAppStr, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Map, stringResource(R.string.map), tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
fun FloatingPdfBar(vm: MainViewModel, onGenerateRu: () -> Unit, onGenerateEn: () -> Unit) {
    if (vm.downloadMode == "WEBSITE") return
    val context = LocalContext.current
    val glassmorphismEnabled = vm.glassmorphismEnabled
    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val elevation = if (glassmorphismEnabled) 0.dp else 8.dp
    val shape = RoundedCornerShape(32.dp)

    Surface(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
            .defaultMinSize(minHeight = 68.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = elevation
    ) {
        AnimatedContent(
            targetState = when {
                vm.generatedPdfUri != null -> "SUCCESS"
                vm.isPdfGenerating -> "LOADING"
                else -> "DEFAULT"
            },
            label = "PdfBarAnimation",
            transitionSpec = {
                fadeIn(animationSpec = tween(220, delayMillis = 80)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220, delayMillis = 80)) togetherWith
                    fadeOut(animationSpec = tween(90))
            }
        ) { state ->
            when (state) {
                "SUCCESS" -> {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .height(IntrinsicSize.Max),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(vm.generatedPdfUri, "application/pdf")
                                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, context.getString(R.string.error_no_pdf_viewer), Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .fillMaxHeight()
                        ) {
                            Icon(Icons.Outlined.OpenInNew, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.open), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }

                        Spacer(Modifier.width(10.dp))

                        IconButton(
                            onClick = { vm.clearPdfState() },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.desc_close))
                        }
                    }
                }
                "LOADING" -> {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            Text(
                                text = vm.pdfStatusMessage ?: stringResource(R.string.generating_pdf),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        IconButton(
                            onClick = { vm.cancelPdfGeneration() },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .padding(8.dp)
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onGenerateRu,
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .fillMaxHeight()
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.pdf_ru), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }

                        FilledTonalButton(
                            onClick = onGenerateEn,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .fillMaxHeight()
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.pdf_en), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferenceView(vm: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val user = vm.userData
    val profile = vm.profileData
    val mov = profile?.studentMovement
    val activeSemester = profile?.active_semester ?: 1
    val course = (activeSemester + 1) / 2
    val lang = vm.language
    val isWebsiteMode = vm.downloadMode == "WEBSITE"
    val facultyName = mov?.faculty?.get(lang) ?: mov?.speciality?.faculty?.get(lang) ?: "-"

    LaunchedEffect(vm.pdfStatusMessage) {
        vm.pdfStatusMessage?.let { msg ->
            if (!vm.isPdfGenerating) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.reference_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.desc_back))
                    }
                },
                actions = {
                    if (isWebsiteMode) {
                        IconButton(onClick = { vm.webDocumentUrl = "https://myedu.oshsu.kg/#/studentCertificate" }) {
                            Icon(Icons.Default.Print, stringResource(R.string.print_download))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    glassmorphismEnabled = vm.glassmorphismEnabled
                ) {
                    Column(Modifier.padding(4.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OshSuLogo(modifier = Modifier.width(168.dp).height(56.dp), themeMode = vm.themeMode)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.cert_header),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(20.dp))

                        Text(
                            text = stringResource(R.string.cert_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${user?.last_name ?: ""} ${user?.name ?: ""}".trim(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(20.dp))

                        RefDetailRow(stringResource(R.string.student_id), "${user?.id}")
                        RefDetailRow(stringResource(R.string.faculty), facultyName)
                        RefDetailRow(stringResource(R.string.speciality), mov?.speciality?.get(lang) ?: "-")
                        RefDetailRow(stringResource(R.string.year_of_study), "$course ($activeSemester ${stringResource(R.string.sem_short)})")
                        RefDetailRow(stringResource(R.string.edu_form), mov?.edu_form?.get(lang) ?: "-")
                        RefDetailRow(stringResource(R.string.payment), if (mov?.id_payment_form == 2) stringResource(R.string.contract) else stringResource(R.string.budget))

                        Spacer(Modifier.height(16.dp))

                        val isActiveStudent = vm.isActiveStudent
                        val rawMovementName = mov?.movement_info?.getName(lang)
                        val isGraduated = vm.isGraduated
                        val statusLabel = when {
                            isActiveStudent -> stringResource(R.string.active_student)
                            isGraduated -> stringResource(R.string.status_graduated)
                            isValid(rawMovementName) -> rawMovementName!!
                            else -> stringResource(R.string.inactive_student)
                        }
                        val statusIcon = when {
                            isActiveStudent -> Icons.Default.Verified
                            isGraduated -> Icons.Default.School
                            else -> Icons.Outlined.Info
                        }
                        val statusBg = when {
                            isActiveStudent -> semantic.successContainer
                            isGraduated -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val statusFg = when {
                            isActiveStudent -> semantic.onSuccessContainer
                            isGraduated -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusBg,
                            contentColor = statusFg
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(statusIcon, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$statusLabel • ${SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date())}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.preview_msg),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.download_msg),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(120.dp))
            }
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                FloatingPdfBar(
                    vm = vm,
                    onGenerateRu = { vm.generateReferencePdf(context, "ru") },
                    onGenerateEn = { vm.generateReferencePdf(context, "en") }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranscriptView(vm: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val isWebsiteMode = vm.downloadMode == "WEBSITE"

    LaunchedEffect(vm.pdfStatusMessage) {
        vm.pdfStatusMessage?.let { msg ->
            if (!vm.isPdfGenerating) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.transcript_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.desc_back))
                    }
                },
                actions = {
                    if (isWebsiteMode) {
                        IconButton(onClick = { vm.webDocumentUrl = "https://myedu.oshsu.kg/#/Transcript" }) {
                            Icon(Icons.Default.Print, stringResource(R.string.print_download))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (vm.isTranscriptLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (vm.transcriptData.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_grades), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp)
                ) {
                    vm.transcriptData.forEach { yearData ->
                        item {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = yearData.eduYear ?: stringResource(R.string.unknown_year),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        yearData.semesters?.forEach { sem ->
                            item {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = sem.semesterName ?: stringResource(R.string.semester),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            items(sem.subjects ?: emptyList()) { sub ->
                                val total = sub.markList?.total?.toInt() ?: 0
                                val scoreColor = when {
                                    total >= 90 -> semantic.info
                                    total >= 70 -> semantic.success
                                    total >= 50 -> semantic.warning
                                    else -> MaterialTheme.colorScheme.error
                                }

                                ThemedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
                                    materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    glassmorphismEnabled = vm.glassmorphismEnabled
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp)
                                        ) {
                                            Text(
                                                text = sub.subjectName ?: stringResource(R.string.subject_default),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            val codeLabel = stringResource(R.string.code)
                                            val creditsLabel = stringResource(R.string.credits)
                                            Text(
                                                text = "$codeLabel: ${sub.code ?: "-"} • $creditsLabel: ${sub.credit?.toInt() ?: 0}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = scoreColor.copy(alpha = 0.14f)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "$total",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = scoreColor
                                                )
                                                Text(
                                                    text = sub.examRule?.alphabetic ?: "-",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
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
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                FloatingPdfBar(
                    vm = vm,
                    onGenerateRu = { vm.generateTranscriptPdf(context, "ru") },
                    onGenerateEn = { vm.generateTranscriptPdf(context, "en") }
                )
            }
        }
    }
}

@Composable
fun RefDetailRow(label: String, value: String?) {
    if (!isValid(value)) return
    Column(Modifier.padding(bottom = 14.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value!!,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
