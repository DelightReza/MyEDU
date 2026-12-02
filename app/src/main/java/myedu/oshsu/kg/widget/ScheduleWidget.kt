package myedu.oshsu.kg.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.runBlocking
import myedu.oshsu.kg.AccountManager
import myedu.oshsu.kg.MainActivity
import myedu.oshsu.kg.PrefsManager
import myedu.oshsu.kg.R

class ScheduleWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(180.dp, 110.dp),
            DpSize(250.dp, 110.dp),
            DpSize(250.dp, 200.dp),
            DpSize(250.dp, 300.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                WidgetContent()
            }
        }
    }

    @Composable
    private fun WidgetContent() {
        val context = LocalContext.current
        val size = LocalSize.current
        val accountManager = AccountManager(context)
        val activeAccountId = accountManager.getActiveAccountId() ?: "default"
        val prefs = PrefsManager(context, activeAccountId)

        val widgetHeight = size.height.value
        val widgetWidth = size.width.value
        val isSmall = widgetHeight < 150 && widgetWidth < 220
        val isMedium = widgetHeight < 180 && !isSmall
        val isLarge = widgetHeight < 280 && !isSmall && !isMedium

        val displayMetrics = context.resources.displayMetrics
        val isTablet = displayMetrics.widthPixels >= 600 * displayMetrics.density

        val scaleFactor = when {
            isSmall -> 0.88f
            isMedium -> 1.0f
            isLarge -> 1.08f
            else -> 1.14f
        }

        val tabletMultiplier = if (isTablet) 1.25f else 1.0f
        val totalScale = scaleFactor * tabletMultiplier

        val headerSize = (14 * totalScale).sp
        val timeSize = (11 * totalScale).sp
        val subjectSize = (12.5f * totalScale).sp
        val locationSize = (10.5f * totalScale).sp
        val noClassSize = (12 * totalScale).sp

        val schedule = try {
            val repository = prefs.getRepository()
            val roomSchedule = runBlocking { repository.getAllSchedulesSync() }
            if (roomSchedule.isNotEmpty()) {
                roomSchedule
            } else {
                prefs.loadList<myedu.oshsu.kg.ScheduleItem>("schedule_list")
            }
        } catch (e: Exception) {
            try {
                prefs.loadList<myedu.oshsu.kg.ScheduleItem>("schedule_list")
            } catch (e2: Exception) {
                emptyList()
            }
        }

        val timeMap = try {
            val repository = prefs.getRepository()
            val roomTimeMap = runBlocking { repository.getTimeMapSync() }
            if (roomTimeMap.isNotEmpty()) {
                roomTimeMap
            } else {
                val timeMapJson = prefs.prefs.getString("time_map", null)
                parseTimeMap(timeMapJson)
            }
        } catch (e: Exception) {
            emptyMap()
        }

        val language = try {
            prefs.prefs.getString("language_pref", "\"en\"")?.replace("\"", "") ?: "en"
        } catch (e: Exception) {
            "en"
        }

        val todayClasses = WidgetHelper.getTodayClasses(schedule)
        val isShowingTomorrow = WidgetHelper.isShowingTomorrow()

        val maxClassesToShow = when {
            isSmall -> 1
            isMedium -> 2
            isLarge -> 4
            else -> 6
        }
        val classesToDisplay = todayClasses.take(maxClassesToShow)
        val hasMoreClasses = todayClasses.size > maxClassesToShow

        // Dynamic Material You container powered by GlanceTheme.colors
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(24.dp)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start
        ) {
            // Header row with title + count pill
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isShowingTomorrow) {
                        context.getString(R.string.tomorrows_classes)
                    } else {
                        context.getString(R.string.todays_classes)
                    },
                    style = TextStyle(
                        fontSize = headerSize,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onSurface
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                if (todayClasses.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(GlanceTheme.colors.primaryContainer)
                            .cornerRadius(12.dp)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${todayClasses.size}",
                            style = TextStyle(
                                fontSize = (timeSize.value * 0.95f).sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            if (todayClasses.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.secondaryContainer)
                        .cornerRadius(16.dp)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = context.getString(R.string.no_classes),
                        style = TextStyle(
                            fontSize = noClassSize,
                            fontWeight = FontWeight.Medium,
                            color = GlanceTheme.colors.onSecondaryContainer
                        )
                    )
                }
            } else {
                classesToDisplay.forEachIndexed { index, classItem ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.height(8.dp))
                    }
                    ClassRow(classItem, timeMap, language, timeSize, subjectSize, locationSize, isSmall)
                }

                if (hasMoreClasses && !isSmall) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = context.getString(R.string.and_more, todayClasses.size - maxClassesToShow),
                        style = TextStyle(
                            fontSize = locationSize,
                            fontWeight = FontWeight.Medium,
                            color = GlanceTheme.colors.primary
                        )
                    )
                }
            }
        }
    }

    @Composable
    private fun ClassRow(
        classItem: myedu.oshsu.kg.ScheduleItem,
        timeMap: Map<Int, String>,
        language: String,
        timeSize: androidx.compose.ui.unit.TextUnit,
        subjectSize: androidx.compose.ui.unit.TextUnit,
        locationSize: androidx.compose.ui.unit.TextUnit,
        isCompact: Boolean = false
    ) {
        val timeString = timeMap[classItem.id_lesson] ?: "#${classItem.id_lesson}"
        val shortTime = timeString.split("-").firstOrNull()?.trim() ?: timeString
        val subjectName = classItem.subject?.get(language) ?: "Unknown"
        val roomName = classItem.room?.name_en ?: "?"
        val buildingName = classItem.classroom?.building?.getName(language) ?: ""
        val location = if (buildingName.isNotBlank()) "$roomName • $buildingName" else roomName

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(16.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.primaryContainer)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isCompact) shortTime else timeString,
                    style = TextStyle(
                        fontSize = timeSize,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onPrimaryContainer
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = subjectName,
                    style = TextStyle(
                        fontSize = subjectSize,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onSecondaryContainer
                    ),
                    maxLines = 1
                )
                Text(
                    text = location,
                    style = TextStyle(
                        fontSize = locationSize,
                        color = GlanceTheme.colors.onSurfaceVariant
                    ),
                    maxLines = 1
                )
            }
        }
    }

    private fun parseTimeMap(json: String?): Map<Int, String> {
        if (json == null) return emptyMap()
        return try {
            val gson = com.google.gson.Gson()
            val type = object : com.google.gson.reflect.TypeToken<Map<Int, String>>() {}.type
            gson.fromJson(json, type)
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
