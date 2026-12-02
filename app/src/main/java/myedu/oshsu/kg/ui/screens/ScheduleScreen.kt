package myedu.oshsu.kg.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import myedu.oshsu.kg.MainViewModel
import myedu.oshsu.kg.R
import myedu.oshsu.kg.ScheduleItem
import myedu.oshsu.kg.ui.components.MyEduPullToRefreshBox
import myedu.oshsu.kg.ui.components.OshSuLogo
import myedu.oshsu.kg.ui.components.ThemedCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ScheduleScreen(vm: MainViewModel) {
    val tabs = listOf(
        stringResource(R.string.mon), stringResource(R.string.tue), stringResource(R.string.wed),
        stringResource(R.string.thu), stringResource(R.string.fri), stringResource(R.string.sat)
    )
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = vm.selectedScheduleDay) { tabs.size }
    LaunchedEffect(pagerState.currentPage) { vm.selectedScheduleDay = pagerState.currentPage }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_schedule),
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
    ) { padding ->
        MyEduPullToRefreshBox(
            isRefreshing = vm.isRefreshing,
            onRefresh = { vm.refresh() },
            themeMode = vm.themeMode
        ) {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FloatingDayTabs(
                        tabs = tabs,
                        selectedIndex = pagerState.currentPage,
                        onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                        glassmorphismEnabled = vm.glassmorphismEnabled
                    )
                }

                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { pageIndex ->
                    val dayClasses = vm.fullSchedule.filter { it.day == pageIndex }

                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        if (dayClasses.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(bottom = 80.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Weekend,
                                            contentDescription = null,
                                            modifier = Modifier.size(38.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.no_classes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp),
                                contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp, start = 16.dp, end = 16.dp)
                            ) {
                                items(dayClasses) { item ->
                                    ClassItem(
                                        item = item,
                                        timeString = vm.getTimeString(item.id_lesson),
                                        vm = vm,
                                        glassmorphismEnabled = vm.glassmorphismEnabled
                                    ) { vm.selectedClass = item }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingDayTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    glassmorphismEnabled: Boolean = false
) {
    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.50f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val shape = RoundedCornerShape(28.dp)

    Surface(
        modifier = Modifier
            .height(54.dp)
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        shape = shape,
        color = containerColor,
        border = BorderStroke(
            width = if (glassmorphismEnabled) 0.75.dp else 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glassmorphismEnabled) 0.5f else 0.3f)
        ),
        shadowElevation = if (glassmorphismEnabled) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    label = "dayBg"
                )
                val txtColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "dayTxt"
                )
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0.94f,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
                    label = "dayScale"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .scale(scale)
                        .clip(CircleShape)
                        .background(bgColor)
                        .testTag("schedule_day_tab_$index")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onTabSelected(index) }
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = txtColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ClassItem(
    item: ScheduleItem,
    timeString: String,
    vm: MainViewModel,
    glassmorphismEnabled: Boolean = false,
    onClick: () -> Unit
) {
    val streamLabel = stringResource(R.string.stream)
    val groupLabel = stringResource(R.string.group_short)
    val roomLabel = stringResource(R.string.auditorium)

    val typeResId = vm.getSubjectTypeResId(item)
    val typeName = if (typeResId != null) stringResource(typeResId) else item.subject_type?.get(vm.language) ?: stringResource(R.string.lesson_default)

    val isLecture = item.subject_type?.name_en?.contains("Lection", true) == true || typeResId == R.string.type_lecture
    val isLab = item.subject_type?.name_en?.contains("Lab", true) == true || typeResId == R.string.type_lab

    val typeContainer = when {
        isLecture -> MaterialTheme.colorScheme.primaryContainer
        isLab -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val typeOnContainer = when {
        isLecture -> MaterialTheme.colorScheme.onPrimaryContainer
        isLab -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    val streamInfo = if (item.stream?.numeric != null) {
        if (isLecture) "$streamLabel ${item.stream.numeric}" else "$groupLabel ${item.stream.numeric}"
    } else ""

    val fullTime = if (!timeString.contains(":") && !timeString.contains("-")) {
        stringResource(R.string.pair) + " $timeString"
    } else {
        timeString
    }
    val startTime = fullTime.split("-").firstOrNull()?.trim().orEmpty()

    ThemedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("schedule_class_card_${item.id_lesson}"),
        materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
        glassmorphismEnabled = glassmorphismEnabled
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Expressive Time-Slot Pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .width(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(typeContainer.copy(alpha = if (glassmorphismEnabled) 0.72f else 0.92f))
                    .padding(vertical = 10.dp, horizontal = 6.dp)
            ) {
                Text(
                    text = "${item.id_lesson}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = typeOnContainer
                )
                if (startTime.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = startTime,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = typeOnContainer.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.subject?.get(vm.language) ?: stringResource(R.string.subject_default),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))

                // Compact expressive badges row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = typeContainer.copy(alpha = 0.7f),
                        contentColor = typeOnContainer
                    ) {
                        Text(
                            text = typeName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (streamInfo.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                text = streamInfo,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.MeetingRoom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = item.room?.name_en ?: "$roomLabel ?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = fullTime,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
