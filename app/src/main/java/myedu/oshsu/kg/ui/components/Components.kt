package myedu.oshsu.kg.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import myedu.oshsu.kg.R
import myedu.oshsu.kg.ui.theme.LocalSemanticColors

@Composable
fun OshSuLogo(modifier: Modifier = Modifier, themeMode: String = "SYSTEM") {
    val isDark = when (themeMode) {
        "DARK", "GLASS_DARK" -> true
        "LIGHT", "GLASS" -> false
        else -> isSystemInDarkTheme()
    }
    Image(
        painter = painterResource(if (isDark) R.drawable.logo_white else R.drawable.logo_dark),
        contentDescription = stringResource(R.string.desc_logo),
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
fun ThemedBackground(
    themeMode: String = "SYSTEM",
    glassmorphismEnabled: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val glassAlpha by animateFloatAsState(
        targetValue = if (glassmorphismEnabled) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "GlassBgAlpha"
    )
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val background = MaterialTheme.colorScheme.background

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = background,
            modifier = Modifier.fillMaxSize()
        ) {
            // Subtle atmospheric Material You tonal wash — richer in Glass mode, soft & airy in solid modes
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topOrbStrength = 0.08f + 0.14f * glassAlpha
                val sideOrbStrength = 0.05f + 0.12f * glassAlpha
                val bottomOrbStrength = 0.04f + 0.08f * glassAlpha

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = topOrbStrength), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.06f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.12f, size.height * 0.06f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiary.copy(alpha = sideOrbStrength), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.28f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.92f, size.height * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondary.copy(alpha = bottomOrbStrength), Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.88f),
                        radius = size.maxDimension * 0.50f
                    ),
                    radius = size.maxDimension * 0.50f,
                    center = Offset(size.width * 0.25f, size.height * 0.88f)
                )
            }
        }

        Box(Modifier.fillMaxSize(), content = content)
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun MyEduPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    themeMode: String = "SYSTEM",
    content: @Composable BoxScope.() -> Unit
) {
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = onRefresh
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState)
    ) {
        content()

        PullRefreshIndicator(
            refreshing = isRefreshing,
            state = pullRefreshState,
            backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )
    }
}

@Composable
fun ThemedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    glassmorphismEnabled: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)

    val cardColor = if (glassmorphismEnabled) {
        materialColor.copy(alpha = 0.46f)
    } else {
        materialColor
    }

    val borderStroke = if (glassmorphismEnabled) {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    } else {
        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    }

    val elevation = CardDefaults.cardElevation(
        defaultElevation = if (glassmorphismEnabled) 0.dp else 1.5.dp,
        pressedElevation = if (glassmorphismEnabled) 0.dp else 3.dp
    )

    val colors = CardDefaults.cardColors(
        containerColor = cardColor,
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            border = borderStroke,
            elevation = elevation,
            colors = colors
        ) {
            Column(Modifier.padding(20.dp), content = content)
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            border = borderStroke,
            elevation = elevation,
            colors = colors
        ) {
            Column(Modifier.padding(20.dp), content = content)
        }
    }
}

@Composable
fun BeautifulDocButton(
    text: String,
    icon: ImageVector,
    themeMode: String = "SYSTEM",
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    glassmorphismEnabled: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.46f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    }
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier.defaultMinSize(minHeight = 92.dp),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = if (glassmorphismEnabled) 0.75.dp else 0.5.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (glassmorphismEnabled) 0.3f else 0.14f)
        ),
        shadowElevation = if (glassmorphismEnabled) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InfoSection(title: String, themeMode: String = "SYSTEM") {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp, start = 4.dp)
    )
}

@Composable
fun DetailCard(
    icon: ImageVector,
    title: String,
    value: String?,
    themeMode: String = "SYSTEM",
    glassmorphismEnabled: Boolean = false
) {
    val cleaned = value?.trim()
    if (cleaned.isNullOrEmpty() ||
        cleaned.equals("null", true) ||
        cleaned == "-" ||
        cleaned == "0" ||
        cleaned == "Unknown" ||
        cleaned == "Неизвестно" ||
        cleaned == "Белгисиз"
    ) return

    ThemedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        materialColor = MaterialTheme.colorScheme.surfaceContainerLow,
        glassmorphismEnabled = glassmorphismEnabled
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = cleaned,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ScoreColumn(label: String, score: Double?, isTotal: Boolean = false) {
    val text = score?.toInt()?.toString() ?: "-"
    val semantic = LocalSemanticColors.current
    val scoreColor = when {
        isTotal && (score ?: 0.0) >= 60 -> semantic.success
        isTotal && (score ?: 0.0) >= 50 -> semantic.warning
        isTotal -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = text,
            style = if (isTotal) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scoreColor
        )
    }
}

@Composable
fun SettingsDropdown(
    label: String,
    options: List<Pair<String, String>>,
    currentValue: String,
    onOptionSelected: (String) -> Unit,
    themeMode: String = "SYSTEM",
    glassmorphismEnabled: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    var dropdownWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val displayValue = options.find { it.second == currentValue }?.first ?: options.first().first

    val containerColor = if (glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val menuColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glassmorphismEnabled) 0.45f else 0.5f)
    val shape = RoundedCornerShape(20.dp)

    Column {
        InfoSection(label, themeMode)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { dropdownWidth = it.width }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clip(shape)
                    .clickable { expanded = true },
                shape = shape,
                color = containerColor,
                border = BorderStroke(if (expanded) 1.5.dp else 0.75.dp, if (expanded) MaterialTheme.colorScheme.primary else borderColor),
                shadowElevation = if (glassmorphismEnabled) 0.dp else 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayValue,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.desc_dropdown),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .width(with(density) { dropdownWidth.toDp() })
                    .background(menuColor, RoundedCornerShape(18.dp))
            ) {
                options.forEach { (name, value) ->
                    val isSelected = value == currentValue
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = name,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            onOptionSelected(value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
