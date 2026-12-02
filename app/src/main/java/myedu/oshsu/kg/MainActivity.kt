package myedu.oshsu.kg

import android.Manifest
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.Cursor
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import myedu.oshsu.kg.ui.components.MyEduPullToRefreshBox
import myedu.oshsu.kg.ui.components.OshSuLogo
import myedu.oshsu.kg.ui.components.ThemedBackground
import myedu.oshsu.kg.ui.screens.*
import myedu.oshsu.kg.ui.theme.MyEduTheme
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val requestMultiplePermissionsLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var mainViewModel: MainViewModel? = null

    private val installReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == DownloadManager.ACTION_DOWNLOAD_COMPLETE) {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                if (mainViewModel != null && id == mainViewModel?.downloadId) {
                    val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    val query = DownloadManager.Query().setFilterById(id)
                    var cursor: Cursor? = null
                    try {
                        cursor = downloadManager.query(query)
                        if (cursor.moveToFirst()) {
                            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                                val uriString = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                                if (uriString != null) {
                                    val localFile = File(Uri.parse(uriString).path!!)
                                    val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", localFile)
                                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(contentUri, "application/vnd.android.package-archive")
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                                    }
                                    context.startActivity(installIntent)
                                }
                            }
                        }
                    } catch (e: Exception) { e.printStackTrace() } finally { cursor?.close() }
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val activeAccountId = AccountManager(newBase).getActiveAccountId() ?: "default"
        val prefs = newBase.getSharedPreferences("myedu_offline_cache_$activeAccountId", Context.MODE_PRIVATE)
        val rawLang = prefs.getString("language_pref", "en") ?: "en"
        val lang = rawLang.replace("\"", "")
        val locale = Locale(lang)
        val config = Configuration(newBase.resources.configuration)
        Locale.setDefault(locale); config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Request required permissions on startup
        requestRequiredPermissions()
        
        setupNetworkMonitoring()
        setupBackgroundWork()
        registerReceiver(installReceiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_EXPORTED)

        setContent { 
            val vm: MainViewModel = viewModel(); mainViewModel = vm
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) vm.onAppResume() }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            LaunchedEffect(Unit) { vm.initSession(context) }
            LaunchedEffect(vm.fullSchedule, vm.timeMap, vm.language) { 
                if (vm.fullSchedule.isNotEmpty() && vm.timeMap.isNotEmpty()) { ScheduleAlarmManager(context).scheduleNotifications(vm.fullSchedule, vm.timeMap, vm.language) } 
            }
            
            // Handle widget add request
            LaunchedEffect(vm.addWidgetRequestPending) {
                if (vm.addWidgetRequestPending && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(context)
                    val myProvider = android.content.ComponentName(context, myedu.oshsu.kg.widget.ScheduleWidgetReceiver::class.java)
                    
                    if (appWidgetManager.isRequestPinAppWidgetSupported) {
                        val pinnedWidgetCallbackIntent = Intent(context, MainActivity::class.java)
                        val successCallback = android.app.PendingIntent.getActivity(
                            context, 0, pinnedWidgetCallbackIntent,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                        )
                        appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)
                    } else {
                        Toast.makeText(context, "Widget pinning not supported on this device", Toast.LENGTH_SHORT).show()
                    }
                    vm.addWidgetRequestPending = false
                }
            }
            
            MyEduTheme(themeMode = vm.themeMode) { ThemedBackground(themeMode = vm.themeMode, glassmorphismEnabled = vm.glassmorphismEnabled) { AppContent(vm) } } 
        }
    }

    fun restartApp() {
        val intent = Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) }
        startActivity(intent); finish()
    }
    
    private fun requestRequiredPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        
        // Check and request notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        
        // Request all needed permissions at once
        if (permissionsToRequest.isNotEmpty()) {
            requestMultiplePermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    private fun setupNetworkMonitoring() {
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        networkCallback = object : ConnectivityManager.NetworkCallback() { override fun onAvailable(network: Network) { super.onAvailable(network); mainViewModel?.onNetworkAvailable() } }
        connectivityManager?.registerNetworkCallback(NetworkRequest.Builder().build(), networkCallback!!)
    }

    private fun setupBackgroundWork() {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build()
        val syncRequest = PeriodicWorkRequestBuilder<BackgroundSyncWorker>(4, TimeUnit.HOURS).setConstraints(constraints).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("MyEduGradeSync", ExistingPeriodicWorkPolicy.KEEP, syncRequest)
    }

    override fun onDestroy() { 
        super.onDestroy()
        networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        unregisterReceiver(installReceiver)
    }
}

@Composable
fun AppContent(vm: MainViewModel) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        // Main routing — no AnimatedContent so theme changes never re-trigger startup
        when (vm.appState) {
            "LOGIN" -> LoginScreen(vm)
            "APP"   -> MainAppStructure(vm)
        }

        // Startup splash — AnimatedVisibility so it appears once and never re-appears on theme change
        AnimatedVisibility(
            visible = vm.appState == "STARTUP",
            enter = EnterTransition.None,
            exit = fadeOut(tween(420)),
            modifier = Modifier.fillMaxSize()
        ) {
            val primary = MaterialTheme.colorScheme.primary
            val tertiary = MaterialTheme.colorScheme.tertiary
            val bg = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.14f),
                                bg,
                                tertiary.copy(alpha = 0.10f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OshSuLogo(modifier = Modifier.width(220.dp).height(88.dp), themeMode = vm.themeMode)
                    Spacer(Modifier.height(28.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = primary
                    )
                }
            }
        }
        if (vm.isDebugPipVisible) { DebugPipButton(onClick = { vm.isDebugConsoleOpen = true }, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp)) }
        if (vm.isDebugConsoleOpen) { DebugConsoleOverlay(onDismiss = { vm.isDebugConsoleOpen = false }) }
        
        if (vm.updateAvailableRelease != null) {
            val release = vm.updateAvailableRelease!!
            AlertDialog(
                onDismissRequest = { vm.updateAvailableRelease = null; vm.cancelUpdate(context) },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                icon = {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                },
                title = {
                    Text(
                        stringResource(R.string.update_available_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = { 
                    Column {
                        Text(
                            stringResource(R.string.update_available_msg, release.tagName, release.body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (vm.isUpdateDownloading) {
                            Spacer(Modifier.height(16.dp))
                            LinearProgressIndicator(
                                progress = { vm.updateProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${(vm.updateProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                confirmButton = { 
                    if (vm.isUpdateReady) {
                        Button(
                            onClick = { vm.triggerInstallUpdate(context) },
                            shape = RoundedCornerShape(50)
                        ) { Text(stringResource(R.string.install_prompt)) }
                    } else if (!vm.isUpdateDownloading) {
                        Button(
                            onClick = { vm.downloadUpdate(context) },
                            shape = RoundedCornerShape(50)
                        ) { Text(stringResource(R.string.update_btn_download)) } 
                    }
                },
                dismissButton = { 
                    if (vm.isUpdateDownloading) {
                        TextButton(onClick = { vm.cancelUpdate(context) }) { Text(stringResource(R.string.cancel)) }
                    } else {
                        TextButton(onClick = { vm.updateAvailableRelease = null }) { Text(stringResource(R.string.update_btn_later)) }
                    }
                }
            )
        }

        if (vm.showAccountSwitcher) {
            AccountSwitcherSheet(vm = vm, onDismiss = { vm.showAccountSwitcher = false })
        }
    }
}

private data class NavDestination(
    val index: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelRes: Int,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppStructure(vm: MainViewModel) {
    BackHandler(enabled = vm.selectedClass != null || vm.showTranscriptScreen || vm.showReferenceScreen || vm.showSettingsScreen || vm.webDocumentUrl != null || vm.showDictionaryScreen || vm.showPersonalInfoScreen || vm.showEditProfileScreen) { 
        when { 
            vm.webDocumentUrl != null -> vm.webDocumentUrl = null
            vm.showDictionaryScreen -> vm.showDictionaryScreen = false 
            vm.showSettingsScreen -> vm.showSettingsScreen = false 
            vm.selectedClass != null -> vm.selectedClass = null
            vm.showTranscriptScreen -> { vm.showTranscriptScreen = false; vm.clearPdfState() }
            vm.showReferenceScreen -> { vm.showReferenceScreen = false; vm.clearPdfState() }
            vm.showEditProfileScreen -> vm.showEditProfileScreen = false
            vm.showPersonalInfoScreen -> vm.showPersonalInfoScreen = false
        }
    }

    LaunchedEffect(vm.isGraduated, vm.currentTab) {
        if (vm.isGraduated && vm.currentTab == 1) {
            vm.currentTab = 0
        }
    }

    val destinations = remember(vm.isGraduated) {
        buildList {
            add(NavDestination(0, Icons.Filled.Home, Icons.Outlined.Home, R.string.nav_home, "nav_tab_home"))
            if (!vm.isGraduated) {
                add(NavDestination(1, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, R.string.nav_schedule, "nav_tab_schedule"))
            }
            add(NavDestination(2, Icons.Filled.Description, Icons.Outlined.Description, R.string.nav_grades, "nav_tab_grades"))
            add(NavDestination(3, Icons.Filled.Person, Icons.Outlined.Person, R.string.nav_profile, "nav_tab_profile"))
        }
    }

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp
            val showNav = vm.selectedClass == null && !vm.showTranscriptScreen && !vm.showReferenceScreen && !vm.showSettingsScreen && vm.webDocumentUrl == null && !vm.showDictionaryScreen && !vm.showPersonalInfoScreen && !vm.showEditProfileScreen

            Row(Modifier.fillMaxSize()) {
                if (useNavRail && showNav) {
                    ExpressiveNavRail(vm = vm, destinations = destinations)
                }

                Box(Modifier.weight(1f).fillMaxHeight()) {
                    MyEduPullToRefreshBox(isRefreshing = vm.isRefreshing, onRefresh = { vm.refresh() }) {
                        AnimatedContent(
                            targetState = vm.currentTab,
                            transitionSpec = {
                                fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)) togetherWith
                                    fadeOut(tween(150))
                            },
                            label = "TabContent"
                        ) { targetTab ->
                            when (targetTab) {
                                0 -> HomeScreen(vm)
                                1 -> if (vm.isGraduated) HomeScreen(vm) else ScheduleScreen(vm)
                                2 -> GradesScreen(vm)
                                3 -> ProfileScreen(vm)
                            }
                        }
                    }

                    if (!useNavRail) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showNav,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                        ) {
                            FloatingNavBar(vm = vm, destinations = destinations)
                        }
                    }
                }
            }
            
            AnimatedVisibility(visible = vm.showTranscriptScreen, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut(), modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { TranscriptView(vm) { vm.showTranscriptScreen = false; vm.clearPdfState() } } }
            AnimatedVisibility(visible = vm.showReferenceScreen, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut(), modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { ReferenceView(vm) { vm.showReferenceScreen = false; vm.clearPdfState() } } }
            AnimatedVisibility(visible = vm.showSettingsScreen, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut(), modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { SettingsScreen(vm) { vm.showSettingsScreen = false } } }
            AnimatedVisibility(visible = vm.showDictionaryScreen, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut(), modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { DictionaryScreen(vm) { vm.showDictionaryScreen = false } } }
            AnimatedVisibility(visible = vm.showPersonalInfoScreen, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut(), modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { PersonalInfoScreen(vm, { vm.showPersonalInfoScreen = false }) } }
            AnimatedVisibility(visible = vm.showEditProfileScreen, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut(), modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { EditProfileScreen(vm, { vm.showEditProfileScreen = false }) } }

            if (vm.webDocumentUrl != null) {
                val isTranscript = vm.webDocumentUrl!!.contains("Transcript", true)
                val docTitle = if (isTranscript) stringResource(R.string.transcript) else stringResource(R.string.reference)
                val filePrefix = if (isTranscript) stringResource(R.string.transcript_filename) else stringResource(R.string.reference_filename)
                val cleanName = "${vm.userData?.last_name ?: ""} ${vm.userData?.name ?: ""}".trim().replace(" ", "_").replace(".", "")
                val fileName = "${cleanName}_$filePrefix.pdf"
                
                ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { 
                    WebDocumentScreen(
                        url = vm.webDocumentUrl!!, 
                        title = docTitle, 
                        fileName = fileName, 
                        authToken = vm.getAuthToken(),
                        loginEmail = EmailHelper.normalizeEmail(vm.loginEmail),
                        loginPass = vm.loginPass,
                        themeMode = vm.themeMode, 
                        onClose = { vm.webDocumentUrl = null }
                    ) 
                }
            }
            
            if (vm.selectedClass != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { vm.selectedClass = null },
                    sheetState = sheetState,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
                    windowInsets = WindowInsets.statusBars
                ) { vm.selectedClass?.let { ClassDetailsSheet(vm, it) } }
            }
        }
    }
}

@Composable
private fun ExpressiveNavRail(
    vm: MainViewModel,
    destinations: List<NavDestination>
) {
    val containerColor = if (vm.glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    NavigationRail(
        containerColor = containerColor,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Spacer(Modifier.height(24.dp))
        destinations.forEach { dest ->
            val selected = vm.currentTab == dest.index
            val label = stringResource(dest.labelRes)
            NavigationRailItem(
                selected = selected,
                onClick = { vm.currentTab = dest.index },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = label
                    )
                },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FloatingNavBar(
    vm: MainViewModel,
    destinations: List<NavDestination>
) {
    val glassmorphismEnabled = vm.glassmorphismEnabled
    val glassAlpha by animateFloatAsState(
        targetValue = if (glassmorphismEnabled) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "NavGlassAlpha"
    )
    val baseContainer = MaterialTheme.colorScheme.surfaceContainerHigh
    val containerColor = baseContainer.copy(alpha = 0.96f - 0.42f * glassAlpha)
    val elevation = (8f * (1f - glassAlpha)).dp
    val capsuleShape = RoundedCornerShape(34.dp)

    Surface(
        modifier = Modifier
            .height(70.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = capsuleShape,
        color = containerColor,
        border = BorderStroke(
            width = if (glassmorphismEnabled) 0.75.dp else 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glassmorphismEnabled) 0.55f else 0.35f)
        ),
        shadowElevation = elevation
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                FloatingNavItem(
                    vm = vm,
                    destination = dest
                )
            }
        }
    }
}

@Composable
private fun RowScope.FloatingNavItem(
    vm: MainViewModel,
    destination: NavDestination
) {
    val selected = vm.currentTab == destination.index
    val label = stringResource(destination.labelRes)

    val pillColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "PillColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "ContentColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "IconScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(28.dp))
            .background(pillColor)
            .testTag(destination.testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { vm.currentTab = destination.index }
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .scale(iconScale)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
