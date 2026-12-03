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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
            exit = fadeOut(tween(400)),
            modifier = Modifier.fillMaxSize()
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OshSuLogo(modifier = Modifier.width(220.dp), themeMode = vm.themeMode)
                }
            }
        }
        if (vm.isDebugPipVisible) { DebugPipButton(onClick = { vm.isDebugConsoleOpen = true }, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp)) }
        if (vm.isDebugConsoleOpen) { DebugConsoleOverlay(onDismiss = { vm.isDebugConsoleOpen = false }) }
        
        if (vm.updateAvailableRelease != null) {
            val release = vm.updateAvailableRelease!!
            AlertDialog(
                onDismissRequest = { vm.updateAvailableRelease = null; vm.cancelUpdate(context) },
                title = { Text(stringResource(R.string.update_available_title), fontWeight = FontWeight.Bold) },
                text = { 
                    Column {
                        Text(stringResource(R.string.update_available_msg, release.tagName, release.body))
                        if (vm.isUpdateDownloading) {
                            Spacer(Modifier.height(16.dp))
                            LinearProgressIndicator(progress = vm.updateProgress, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            Text("${(vm.updateProgress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = { 
                    if (vm.isUpdateReady) {
                        Button(onClick = { vm.triggerInstallUpdate(context) }) { Text(stringResource(R.string.install_prompt)) }
                    } else if (vm.isUpdateDownloading) { } else {
                        Button(onClick = { vm.downloadUpdate(context) }) { Text(stringResource(R.string.update_btn_download)) } 
                    }
                },
                dismissButton = { 
                    if (vm.isUpdateDownloading) { TextButton(onClick = { vm.cancelUpdate(context) }) { Text(stringResource(R.string.cancel)) }
                    } else { TextButton(onClick = { vm.updateAvailableRelease = null }) { Text(stringResource(R.string.update_btn_later)) } }
                }
            )
        }
    }
}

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

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            MyEduPullToRefreshBox(isRefreshing = vm.isRefreshing, onRefresh = { vm.refresh() }) {
                AnimatedContent(targetState = vm.currentTab, label = "TabContent") { targetTab ->
                    when (targetTab) {
                        0 -> HomeScreen(vm)
                        1 -> if (vm.isGraduated) HomeScreen(vm) else ScheduleScreen(vm)
                        2 -> GradesScreen(vm)
                        3 -> ProfileScreen(vm)
                    }
                }
            }
            
            val showNav = vm.selectedClass == null && !vm.showTranscriptScreen && !vm.showReferenceScreen && !vm.showSettingsScreen && vm.webDocumentUrl == null && !vm.showDictionaryScreen && !vm.showPersonalInfoScreen && !vm.showEditProfileScreen
            AnimatedVisibility(visible = showNav, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp, start = 16.dp, end = 16.dp).windowInsetsPadding(WindowInsets.navigationBars)) { FloatingNavBar(vm) }
            
            AnimatedVisibility(visible = vm.showTranscriptScreen, enter = slideInHorizontally{it}, exit = slideOutHorizontally{it}, modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { TranscriptView(vm) { vm.showTranscriptScreen = false; vm.clearPdfState() } } }
            AnimatedVisibility(visible = vm.showReferenceScreen, enter = slideInHorizontally{it}, exit = slideOutHorizontally{it}, modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { ReferenceView(vm) { vm.showReferenceScreen = false; vm.clearPdfState() } } }
            AnimatedVisibility(visible = vm.showSettingsScreen, enter = slideInHorizontally{it}, exit = slideOutHorizontally{it}, modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { SettingsScreen(vm) { vm.showSettingsScreen = false } } }
            AnimatedVisibility(visible = vm.showDictionaryScreen, enter = slideInHorizontally{it}, exit = slideOutHorizontally{it}, modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { DictionaryScreen(vm) { vm.showDictionaryScreen = false } } }
            AnimatedVisibility(visible = vm.showPersonalInfoScreen, enter = slideInHorizontally{it}, exit = slideOutHorizontally{it}, modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { PersonalInfoScreen(vm, { vm.showPersonalInfoScreen = false }) } }
            AnimatedVisibility(visible = vm.showEditProfileScreen, enter = slideInHorizontally{it}, exit = slideOutHorizontally{it}, modifier = Modifier.fillMaxSize()) { ThemedBackground(vm.themeMode, vm.glassmorphismEnabled) { EditProfileScreen(vm, { vm.showEditProfileScreen = false }) } }

            if (vm.webDocumentUrl != null) {
                val isTranscript = vm.webDocumentUrl!!.contains("Transcript", true)
                val docTitle = if (isTranscript) stringResource(R.string.transcript) else stringResource(R.string.reference)
                val filePrefix = if (isTranscript) stringResource(R.string.transcript_filename) else stringResource(R.string.reference_filename)
                val cleanName = "${vm.userData?.last_name?:""} ${vm.userData?.name?:""}".trim().replace(" ", "_").replace(".", "")
                val fileName = "${cleanName}_$filePrefix.pdf"
                
                ThemedBackground { 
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
                ModalBottomSheet(onDismissRequest = { vm.selectedClass = null }, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface, dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onSurfaceVariant) }, windowInsets = WindowInsets.statusBars) { vm.selectedClass?.let { ClassDetailsSheet(vm, it) } }
            }

            if (vm.showAccountSwitcher) {
                AccountSwitcherSheet(vm = vm, onDismiss = { vm.showAccountSwitcher = false })
            }
        }
    }
}

@Composable
fun FloatingNavBar(vm: MainViewModel) {
    val glassmorphismEnabled = vm.glassmorphismEnabled
    // Animate glass properties so borders/transparency fade in/out rather than snapping
    val glassAlpha by animateFloatAsState(
        targetValue = if (glassmorphismEnabled) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "NavGlassAlpha"
    )
    val containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 1f - 0.7f * glassAlpha)
    val elevation = (4f * (1f - glassAlpha)).dp

    Surface(
        modifier = Modifier
            .height(72.dp)
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f * glassAlpha), RoundedCornerShape(36.dp)),
        shape = RoundedCornerShape(36.dp),
        color = containerColor,
        shadowElevation = elevation
    ) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
            FloatingNavItem(vm, 0, Icons.Default.Home, stringResource(R.string.nav_home))
            if (!vm.isGraduated) {
                FloatingNavItem(vm, 1, Icons.Default.DateRange, stringResource(R.string.nav_schedule))
            }
            FloatingNavItem(vm, 2, Icons.Default.Description, stringResource(R.string.nav_grades))
            FloatingNavItem(vm, 3, Icons.Default.Person, stringResource(R.string.nav_profile))
        }
    }
}

@Composable
fun RowScope.FloatingNavItem(vm: MainViewModel, index: Int, icon: ImageVector, label: String) {
    val selected = vm.currentTab == index; val selectedColor = MaterialTheme.colorScheme.primary; val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val color by animateColorAsState(targetValue = if (selected) selectedColor else unselectedColor, label = "ColorAnim")
    val scale by animateFloatAsState(targetValue = if (selected) 1.1f else 1.0f, label = "ScaleAnim")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.currentTab = index }) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(24.dp).scale(scale))
        Spacer(Modifier.height(4.dp))
        Text(text = label, fontSize = 11.sp, fontWeight = if(selected) FontWeight.Bold else FontWeight.Medium, color = color, style = MaterialTheme.typography.labelSmall)
    }
}
