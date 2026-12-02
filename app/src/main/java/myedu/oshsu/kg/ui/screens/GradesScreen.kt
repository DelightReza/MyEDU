package myedu.oshsu.kg.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import myedu.oshsu.kg.GraphicInfo
import myedu.oshsu.kg.JournalItem
import myedu.oshsu.kg.MainViewModel
import myedu.oshsu.kg.R
import myedu.oshsu.kg.SortOption
import myedu.oshsu.kg.ui.components.OshSuLogo
import myedu.oshsu.kg.ui.components.ScoreColumn
import myedu.oshsu.kg.ui.components.ThemedCard
import myedu.oshsu.kg.ui.theme.LocalSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradesScreen(vm: MainViewModel) {
    val session = vm.sessionData
    val activeSemId = vm.profileData?.active_semester

    LaunchedEffect(session, activeSemId) {
        if (vm.selectedSemesterId == null && session.isNotEmpty()) {
            vm.selectedSemesterId = activeSemId ?: session.lastOrNull()?.semester?.id
        }
    }

    val currentSem = session.find { it.semester?.id == vm.selectedSemesterId }
        ?: session.find { it.semester?.id == activeSemId }
        ?: session.lastOrNull()

    val rawSubjects = currentSem?.subjects ?: emptyList()

    val sortedSubjects = remember(rawSubjects, vm.gradesSortOption) {
        when (vm.gradesSortOption) {
            SortOption.DEFAULT -> rawSubjects
            SortOption.ALPHABETICAL -> rawSubjects.sortedBy { it.subject?.get(vm.language) ?: "" }
            SortOption.LOWEST_FIRST -> rawSubjects.sortedBy { it.marklist?.total ?: 0.0 }
            SortOption.HIGHEST_FIRST -> rawSubjects.sortedByDescending { it.marklist?.total ?: 0.0 }
            SortOption.UPDATED_TIME -> rawSubjects.sortedByDescending { it.marklist?.updated_at ?: "" }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_grades),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                actions = {
                    OshSuLogo(
                        modifier = Modifier
                            .width(84.dp)
                            .height(32.dp),
                        themeMode = vm.themeMode
                    )
                    Spacer(Modifier.width(16.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(top = 136.dp, bottom = 112.dp, start = 16.dp, end = 16.dp)
            ) {
                if (vm.isGradesLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (session.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.no_grades),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (sortedSubjects.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.semester_not_found),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(sortedSubjects) { sub ->
                        GradeItemCard(
                            subjectName = sub.subject?.get(vm.language) ?: stringResource(R.string.subject_default),
                            p1 = sub.marklist?.point1,
                            p2 = sub.marklist?.point2,
                            exam = sub.marklist?.finalScore,
                            extra = sub.marklist?.getExtraTotal()?.takeIf { it > 0.0 },
                            total = sub.marklist?.total,
                            updatedAt = sub.marklist?.updated_at,
                            graphic = sub.graphic,
                            themeMode = vm.themeMode,
                            glassmorphismEnabled = vm.glassmorphismEnabled,
                            onClick = { vm.openJournal(sub) }
                        )
                    }
                }
            }

            FloatingGradeHeader(
                vm = vm,
                session = session,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }

    if (vm.showJournalSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { vm.showJournalSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
            windowInsets = WindowInsets.statusBars
        ) {
            JournalContent(vm)
        }
    }
}

@Composable
fun FloatingGradeHeader(
    vm: MainViewModel,
    session: List<myedu.oshsu.kg.SessionResponse>,
    modifier: Modifier = Modifier
) {
    val glassmorphismEnabled = vm.glassmorphismEnabled
    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
    }
    val activeSemId = vm.profileData?.active_semester
    val sortedSession = remember(session, activeSemId) {
        session.sortedWith(
            compareByDescending<myedu.oshsu.kg.SessionResponse> {
                it.semester?.id == activeSemId
            }.thenByDescending {
                it.semester?.id
            }
        )
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (glassmorphismEnabled) 0.45f else 0.9f),
        labelColor = MaterialTheme.colorScheme.onSurface
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        borderWidth = 0.75.dp
    )

    Surface(
        modifier = modifier
            .wrapContentHeight()
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (glassmorphismEnabled) 0.75.dp else 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glassmorphismEnabled) 0.5f else 0.3f)
        ),
        shadowElevation = if (glassmorphismEnabled) 0.dp else 4.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(sortedSession) { item ->
                    val semId = item.semester?.id ?: 0
                    val isSelected = semId == (vm.selectedSemesterId ?: 0)

                    FilterChip(
                        selected = isSelected,
                        onClick = { vm.selectedSemesterId = semId },
                        label = {
                            Text(
                                text = stringResource(R.string.semester_format, semId),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = chipColors,
                        border = if (isSelected) null else chipBorder,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("grades_semester_chip_$semId")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val options = listOf(
                    SortOption.DEFAULT to R.string.sort_default,
                    SortOption.ALPHABETICAL to R.string.sort_az,
                    SortOption.UPDATED_TIME to R.string.sort_date,
                    SortOption.LOWEST_FIRST to R.string.sort_low,
                    SortOption.HIGHEST_FIRST to R.string.sort_high
                )
                items(options) { (option, labelRes) ->
                    val isSelected = vm.gradesSortOption == option
                    FilterChip(
                        selected = isSelected,
                        onClick = { vm.gradesSortOption = option },
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = chipColors,
                        border = if (isSelected) null else chipBorder,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("grades_sort_${option.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
fun GradeItemCard(
    subjectName: String,
    p1: Double?,
    p2: Double?,
    exam: Double?,
    extra: Double? = null,
    total: Double?,
    updatedAt: String?,
    graphic: GraphicInfo?,
    themeMode: String,
    glassmorphismEnabled: Boolean = false,
    onClick: () -> Unit = {}
) {
    val isUploadActive = remember(graphic) {
        try {
            if (graphic?.begin != null && graphic.end != null) {
                val p = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                p.timeZone = TimeZone.getTimeZone("UTC")
                val s = p.parse(graphic.begin)
                val e = p.parse(graphic.end)
                val n = Date()
                n.after(s) && n.before(e)
            } else false
        } catch (e: Exception) {
            false
        }
    }

    val gradeColor = getGradeColor(total)
    val totalValue = total?.toInt() ?: 0

    ThemedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .animateContentSize(spring(stiffness = Spring.StiffnessLow)),
        materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
        glassmorphismEnabled = glassmorphismEnabled
    ) {
        // Title + Total Badge Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = subjectName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gradeColor.copy(alpha = 0.14f),
                border = BorderStroke(0.75.dp, gradeColor.copy(alpha = 0.30f))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$totalValue",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = gradeColor
                    )
                    Text(
                        text = stringResource(R.string.total_short),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = gradeColor.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Module scores inset strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(
                alpha = if (glassmorphismEnabled) 0.45f else 0.85f
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreColumn(stringResource(R.string.m1), p1)
                ScoreColumn(stringResource(R.string.m2), p2)
                ScoreColumn(stringResource(R.string.exam_short), exam)
                if (extra != null && extra > 0.0) {
                    ScoreColumn("+", extra)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Footer: Portal Window + Journal Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                if (isUploadActive && graphic != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${formatDateShort(graphic.begin)} - ${formatDateShort(graphic.end)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.EventBusy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.status_not_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
                if (updatedAt != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatDateFull(updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = stringResource(R.string.journal),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.journal),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun getGradeColor(s: Double?): Color {
    val score = s ?: 0.0
    val semantic = LocalSemanticColors.current
    return when {
        score >= 90 -> semantic.info
        score >= 70 -> semantic.success
        score >= 60 -> semantic.warning
        else -> MaterialTheme.colorScheme.error
    }
}

private fun formatDateShort(d: String?) = try {
    SimpleDateFormat("dd MMM", Locale.getDefault()).format(
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(d!!)!!
    )
} catch (e: Exception) {
    ""
}

private fun formatDateFull(d: String?) = try {
    val cleanDate = d!!.replace("T", " ").substringBefore(".")
    val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(cleanDate)!!
    SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(date)
} catch (e: Exception) {
    d ?: ""
}

@Composable
fun JournalContent(vm: MainViewModel) {
    val subject = vm.selectedJournalSubject
    val subjectName = subject?.subject?.get(vm.language) ?: stringResource(R.string.subject_default)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = subjectName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        val lectureLabel = stringResource(R.string.type_lecture)
        val practiceLabel = stringResource(R.string.type_practice)
        val labLabel = stringResource(R.string.type_lab)
        val defaultTypes = listOf(
            1 to lectureLabel,
            2 to practiceLabel,
            3 to labLabel
        )
        val availableTypes = subject?.curricula?.conn_curricula_subjects_list
            ?.mapNotNull { conn ->
                val typeId = conn.id_subject_type ?: return@mapNotNull null
                val label = when (typeId) {
                    1 -> lectureLabel
                    2 -> practiceLabel
                    3 -> labLabel
                    else -> conn.name_subject_type?.get(vm.language)
                        ?.takeIf { it.isNotBlank() && it != "Unknown" }
                        ?: "#$typeId"
                }
                typeId to label
            }
            ?.distinctBy { it.first }
            .orEmpty()
        val types = availableTypes.ifEmpty { defaultTypes }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(types) { (typeId, label) ->
                val isSelected = vm.selectedJournalType == typeId
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.changeJournalType(typeId) },
                    label = {
                        Text(
                            text = label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        if (vm.isJournalLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (vm.isJournalOffline) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.journal_offline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (vm.journalList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.journal_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(vm.journalList) { item ->
                    JournalRow(item)
                }
            }
        }
    }
}

@Composable
fun JournalRow(item: JournalItem) {
    val semantic = LocalSemanticColors.current
    val dateComponents = remember(item.date) {
        try {
            val date = item.date ?: return@remember Pair("?", "?")
            val parsedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)
            if (parsedDate != null) {
                val day = SimpleDateFormat("dd", Locale.getDefault()).format(parsedDate)
                val month = SimpleDateFormat("MMM", Locale.getDefault()).format(parsedDate)
                Pair(day, month)
            } else {
                Pair("?", "?")
            }
        } catch (e: Exception) {
            Pair("?", "?")
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = dateComponents.first,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = dateComponents.second,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.theme ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (!item.teacherName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = stringResource(R.string.teacher_label),
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = item.teacherName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(56.dp)
            ) {
                Text(
                    text = stringResource(R.string.journal_activity),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                val mark = item.mark
                val hasValidMark = !mark.isNullOrEmpty() && mark != "0"

                if (hasValidMark) {
                    val markInt = mark?.toIntOrNull() ?: 0
                    val markColor = when (markInt) {
                        5 -> semantic.success
                        4 -> semantic.info
                        3 -> semantic.warning
                        2 -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(markColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mark ?: "",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = markColor
                        )
                    }
                } else {
                    val isPresent = item.label == true
                    val badgeBg = if (isPresent) semantic.successContainer else MaterialTheme.colorScheme.errorContainer
                    val badgeFg = if (isPresent) semantic.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPresent) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = stringResource(if (isPresent) R.string.journal_present else R.string.journal_absent),
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
