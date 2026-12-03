package myedu.oshsu.kg

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class SortOption { DEFAULT, ALPHABETICAL, UPDATED_TIME, LOWEST_FIRST, HIGHEST_FIRST }

class MainViewModel : ViewModel() {
    private data class TuitionSnapshot(
        val allTuitionHistoryPayments: List<PaymentDetail>,
        val currentSemesterContractPayments: List<PaymentDetail>,
        val contractPaid: Double?,
        val contractTotal: Double?
    )

    var appState by mutableStateOf("STARTUP")
    var currentTab by mutableStateOf(0)
    var isLoading by mutableStateOf(false)
    var errorMsg by mutableStateOf<String?>(null)
    
    var loginEmail by mutableStateOf("")
    var loginPass by mutableStateOf("")
    var rememberMe by mutableStateOf(false)

    // --- ACCOUNT SWITCHER ---
    var showAccountSwitcher by mutableStateOf(false)
    var savedAccounts by mutableStateOf<List<SavedAccount>>(emptyList())
    var isAddingAccount by mutableStateOf(false)
    private var accountManager: AccountManager? = null
    fun getActiveAccountId(): String? = accountManager?.getActiveAccountId()


    var showPersonalInfoScreen by mutableStateOf(false)
    var showEditProfileScreen by mutableStateOf(false)
    var showTranscriptScreen by mutableStateOf(false)
    var showReferenceScreen by mutableStateOf(false)
    var showSettingsScreen by mutableStateOf(false)
    var showDictionaryScreen by mutableStateOf(false)
    var selectedClass by mutableStateOf<ScheduleItem?>(null)
    var webDocumentUrl by mutableStateOf<String?>(null)
    var addWidgetRequestPending by mutableStateOf(false)

    // --- REFRESH LOGIC ---
    private var lastRefreshTime: Long = 0
    private val refreshCooldownMs = TimeUnit.MINUTES.toMillis(5)

    // --- THEME ---
    var themeMode by mutableStateOf("SYSTEM")
    
    // Computed property: glassmorphism is enabled when theme is GLASS or GLASS_DARK
    val glassmorphismEnabled: Boolean
        get() = themeMode == "GLASS" || themeMode == "GLASS_DARK"

    // --- SETTINGS ---
    var downloadMode by mutableStateOf("IN_APP") 
    var language by mutableStateOf("en") 
    
    // --- DEBUG ---
    var isDebugPipVisible by mutableStateOf(false)
    var isDebugConsoleOpen by mutableStateOf(false)

    // --- DATA ---
    var userData by mutableStateOf<UserData?>(null)
    var profileData by mutableStateOf<StudentInfoResponse?>(null)
    var payStatus by mutableStateOf<PayStatusResponse?>(null)
    var newsList by mutableStateOf<List<NewsItem>>(emptyList())

    val isActiveStudent: Boolean
        get() = profileData?.studentMovement?.movement_info?.is_student
            ?: userData?.is_student
            ?: true

    val isGraduated: Boolean
        get() {
            if (isActiveStudent) return false
            val movInfo = profileData?.studentMovement?.movement_info
            val names = listOfNotNull(movInfo?.name_ru, movInfo?.name_en, movInfo?.name_kg)
            return movInfo?.id == 7 || names.any { n ->
                n.contains("окончил", ignoreCase = true) ||
                n.contains("выпуск", ignoreCase = true) ||
                n.contains("graduat", ignoreCase = true) ||
                n.contains("бүтүр", ignoreCase = true)
            }
        }

    // --- TUITION STATE ---
    var showTuitionSheet by mutableStateOf(false)
    var tuitionDetails by mutableStateOf<List<PaymentDetail>>(emptyList())
    var isTuitionLoading by mutableStateOf(false)
    var lsDebt by mutableStateOf<List<LsDebtItem>>(emptyList())
    var contractPaidAmount by mutableStateOf<Double?>(null)
    var contractTotalAmount by mutableStateOf<Double?>(null)

    // --- LOCAL EDIT STATE ---
    var customName by mutableStateOf<String?>(null)
    var customPhotoUri by mutableStateOf<String?>(null)
    var cachedAvatarUri by mutableStateOf<String?>(null)
    var avatarRefreshTrigger by mutableStateOf(0)
    var areDictionariesLoaded by mutableStateOf(false)

    // --- SCHEDULE ---
    var fullSchedule by mutableStateOf<List<ScheduleItem>>(emptyList())
    var todayClasses by mutableStateOf<List<ScheduleItem>>(emptyList())
    var timeMap by mutableStateOf<Map<Int, String>>(emptyMap())
    var todayDayName by mutableStateOf("")
    var determinedStream by mutableStateOf<Int?>(null)
    var determinedGroup by mutableStateOf<Int?>(null)
    
    var selectedScheduleDay by mutableStateOf(run {
        val cal = Calendar.getInstance()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SUNDAY) 0 else (dow - 2).coerceIn(0, 5)
    })
    
    // --- GRADES ---
    var sessionData by mutableStateOf<List<SessionResponse>>(emptyList())
    var isGradesLoading by mutableStateOf(false)
    var isRefreshing by mutableStateOf(false)
    var gradesSortOption by mutableStateOf(SortOption.DEFAULT)
    var selectedSemesterId by mutableStateOf<Int?>(null)
    
    // --- JOURNAL ---
    var showJournalSheet by mutableStateOf(false)
    var journalList by mutableStateOf<List<JournalItem>>(emptyList())
    var isJournalLoading by mutableStateOf(false)
    var isJournalOffline by mutableStateOf(false)
    var selectedJournalSubject by mutableStateOf<SessionSubjectWrapper?>(null)
    var selectedJournalType by mutableStateOf(1) // 1=Lecture, 2=Practice, 3=Lab
    
    // --- DOCS UI ---
    var transcriptData by mutableStateOf<List<TranscriptYear>>(emptyList())
    var isTranscriptLoading by mutableStateOf(false)
    
    // --- DICTIONARY UI ---
    var dictionaryMap by mutableStateOf<Map<String, String>>(emptyMap())
    
    // --- PDF ---
    var isPdfGenerating by mutableStateOf(false)
    var pdfStatusMessage by mutableStateOf<String?>(null)
    var generatedPdfUri by mutableStateOf<Uri?>(null) // Track finished PDF
    private var pdfGenerationJob: Job? = null
    
    // --- UPDATE ---
    var updateAvailableRelease by mutableStateOf<GitHubRelease?>(null)
    var downloadId by mutableStateOf<Long?>(null)
    var isUpdateDownloading by mutableStateOf(false)
    var updateProgress by mutableStateOf(0f)
    var isUpdateReady by mutableStateOf(false)
    var updateLocalUri by mutableStateOf<Uri?>(null)
    private var updateDownloadJob: Job? = null

    private var prefs: PrefsManager? = null
    private var jsFetcher: JsResourceFetcher? = null
    private var refFetcher: ReferenceJsFetcher? = null
    private val dictUtils = DictionaryUtils()
    
    // Public methods to access widget promotion preference
    fun loadShowWidgetPromotion(): Boolean = prefs?.loadData("show_widget_promotion", Boolean::class.java) ?: true
    fun saveShowWidgetPromotion(value: Boolean) { prefs?.saveData("show_widget_promotion", value) }
    
    private var cachedResourcesRu: PdfResources? = null
    private var cachedResourcesEn: PdfResources? = null
    private var cachedRefResourcesRu: ReferenceResources? = null
    private var cachedRefResourcesEn: ReferenceResources? = null
    
    private var appContext: Context? = null

    fun getAuthToken(): String? = prefs?.getToken()

    fun initSession(context: Context) {
        appContext = context.applicationContext
        if (jsFetcher == null) jsFetcher = JsResourceFetcher(context)
        if (refFetcher == null) refFetcher = ReferenceJsFetcher(context)
        if (accountManager == null) accountManager = AccountManager(context)

        // Resolve active account ID before creating PrefsManager so each account
        // gets its own isolated "myedu_offline_cache_{id}" SharedPreferences file.
        val activeAccountId = accountManager!!.getActiveAccountId() ?: "default"
        if (prefs == null) prefs = PrefsManager(context, activeAccountId)

        val token = prefs?.getToken()
        val savedTheme = prefs?.loadData("theme_mode_pref", String::class.java)
        if (savedTheme != null) themeMode = savedTheme
        
        val savedDocMode = prefs?.loadData("doc_download_mode", String::class.java)
        if (savedDocMode != null) downloadMode = savedDocMode
        
        val savedLang = prefs?.loadData("language_pref", String::class.java)
        if (savedLang != null) language = savedLang.replace("\"", "")

        val isRemember = prefs?.loadData("pref_remember_me", Boolean::class.java) ?: false
        rememberMe = isRemember
        if (isRemember) {
            loginEmail = prefs?.loadData("pref_saved_email", String::class.java) ?: ""
            loginPass = prefs?.loadData("pref_saved_pass", String::class.java) ?: ""
        }
        
        customName = prefs?.loadData("local_custom_name", String::class.java)
        customPhotoUri = prefs?.loadData("local_custom_photo", String::class.java)
        val savedAvatarPath = prefs?.loadData("avatar_local_path", String::class.java)
        if (savedAvatarPath != null && File(savedAvatarPath).exists()) {
            cachedAvatarUri = Uri.fromFile(File(savedAvatarPath)).toString()
        }

        // Backward-compat: if a token exists but no accounts are saved yet, create a
        // SavedAccount entry from the stored credentials so the switcher sees it.
        if (token != null && accountManager?.getAllAccounts().isNullOrEmpty() && loginEmail.isNotBlank() && loginPass.isNotBlank()) {
            val migrated = SavedAccount(
                email = loginEmail,
                password = loginPass,
                token = token
            )
            accountManager?.saveOrUpdateAccount(migrated)
            accountManager?.setActiveAccount(migrated.id)
        }
        savedAccounts = accountManager?.getAllAccounts() ?: emptyList()

        loadLocalDictionary()
        loadDictionaries()

        if (token != null) {
            NetworkClient.interceptor.authToken = token
            NetworkClient.cookieJar.injectSessionCookies(token)
            loadOfflineData()
            appState = "APP"
            refreshAllData(force = true)
        } else {
            appState = "LOGIN"
        }
    }

    private fun loadDictionaries() {
        if (IdDefinitions.isLoaded) return
        viewModelScope.launch {
            IdDefinitions.loadAll()
            areDictionariesLoaded = IdDefinitions.isLoaded
        }
    }

    private suspend fun performSilentLogin(): Boolean {
        if (!rememberMe || loginEmail.isBlank() || loginPass.isBlank()) return false
        DebugLogger.log("AUTH", "Silent login attempt...")
        return try {
            val resp = NetworkClient.api.login(LoginRequest(loginEmail.trim(), loginPass.trim()))
            val token = resp.authorisation?.token
            if (token != null) {
                prefs?.saveToken(token)
                NetworkClient.interceptor.authToken = token
                NetworkClient.cookieJar.injectSessionCookies(token)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            DebugLogger.log("AUTH", "Silent login failed: ${e.message}")
            false
        }
    }

    suspend fun getFreshPersonalInfo(retry: Boolean = true): Pair<UserData?, StudentInfoResponse?> = withContext(Dispatchers.IO) {
        IdDefinitions.loadAll()
        withContext(Dispatchers.Main) { areDictionariesLoaded = IdDefinitions.isLoaded }

        try {
            val u = NetworkClient.api.getUser().user
            val p = NetworkClient.api.getProfile()
            
            withContext(Dispatchers.Main) {
                userData = u
                profileData = p
            }
            p?.avatar?.let { downloadAndCacheAvatar(it) }
            return@withContext Pair(u, p)
        } catch (e: Exception) {
            val isAuthError = e.message?.contains("401") == true || e.message?.contains("Unauthenticated") == true
            if (isAuthError && retry && performSilentLogin()) {
                return@withContext getFreshPersonalInfo(retry = false)
            }
            throw e
        }
    }

    fun saveLocalProfile(name: String?, photoUri: String?) {
        customName = name
        customPhotoUri = photoUri
        prefs?.saveData("local_custom_name", name)
        prefs?.saveData("local_custom_photo", photoUri)
        avatarRefreshTrigger++
    }

    // --- AVATAR CACHING ---
    private val avatarHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun downloadAndCacheAvatar(avatarUrl: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = appContext ?: return@launch
                val accountId = accountManager?.getActiveAccountId() ?: "default"
                val localFile = File(context.filesDir, "avatar_cache_$accountId.jpg")
                val cachedUrl = prefs?.loadData("avatar_source_url", String::class.java)
                if (localFile.exists() && cachedUrl == avatarUrl) {
                    if (cachedAvatarUri == null) {
                        withContext(Dispatchers.Main) {
                            cachedAvatarUri = Uri.fromFile(localFile).toString()
                        }
                    }
                    return@launch
                }
                val response = avatarHttpClient.newCall(Request.Builder().url(avatarUrl).build()).execute()
                response.body?.bytes()?.let { bytes ->
                    localFile.writeBytes(bytes)
                    prefs?.saveData("avatar_source_url", avatarUrl)
                    prefs?.saveData("avatar_local_path", localFile.absolutePath)
                    withContext(Dispatchers.Main) {
                        cachedAvatarUri = Uri.fromFile(localFile).toString()
                    }
                }
            } catch (e: Exception) {
                DebugLogger.log("AVATAR", "Failed to cache avatar: ${e.message}")
            }
        }
    }

    // --- TUITION LOGIC ---
    fun fetchTuitionDetails() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) { 
                    isTuitionLoading = true 
                    showTuitionSheet = true 
                }
                
                val response = NetworkClient.api.getStudentPrice()
                val snapshot = buildTuitionSnapshot(response, profileData?.active_semester)
                
                withContext(Dispatchers.Main) { 
                    tuitionDetails = snapshot.allTuitionHistoryPayments
                    contractPaidAmount = snapshot.contractPaid
                    contractTotalAmount = snapshot.contractTotal
                    prefs?.saveList("tuition_details", snapshot.allTuitionHistoryPayments)
                    prefs?.saveData("contract_paid_amount", snapshot.contractPaid)
                    prefs?.saveData("contract_total_amount", snapshot.contractTotal)
                }
            } catch (e: Exception) {
                DebugLogger.log("TUITION", "Failed to fetch tuition: ${e.message}")
                withContext(Dispatchers.Main) {
                    tuitionDetails = prefs?.loadList("tuition_details") ?: tuitionDetails
                    contractPaidAmount = prefs?.loadData("contract_paid_amount", Double::class.java) ?: contractPaidAmount
                    contractTotalAmount = prefs?.loadData("contract_total_amount", Double::class.java) ?: contractTotalAmount
                }
            } finally {
                withContext(Dispatchers.Main) { isTuitionLoading = false }
            }
        }
    }

    private fun isContractTuitionType(item: StudentPriceResponse): Boolean {
        return item.id == PaymentTypeIds.CONTRACT_TUITION
    }

    private fun isTuitionHistoryType(item: StudentPriceResponse): Boolean {
        return item.id in PaymentTypeIds.TUITION_HISTORY
    }

    private fun buildTuitionSnapshot(
        price: List<StudentPriceResponse>,
        activeSemester: Int?
    ): TuitionSnapshot {
        val contractPayments = price
            .filter { isContractTuitionType(it) }
            .flatMap { item ->
                (item.payment ?: emptyList()).map { payment ->
                    payment.copy(sourcePaymentTypeId = payment.id_payment_type ?: item.id)
                }
            }
            .sortedByDescending { it.id_semester ?: 0 }
        val historyPayments = price
            .filter { isTuitionHistoryType(it) }
            .flatMap { item ->
                (item.payment ?: emptyList()).map { payment ->
                    payment.copy(sourcePaymentTypeId = payment.id_payment_type ?: item.id)
                }
            }
            .sortedByDescending { it.id_semester ?: 0 }
        val activeMatches = activeSemester
            ?.takeIf { it > 0 }
            ?.let { semesterId -> contractPayments.filter { it.id_semester == semesterId } }
            .orEmpty()
        return TuitionSnapshot(
            allTuitionHistoryPayments = historyPayments,
            currentSemesterContractPayments = activeMatches,
            contractPaid = activeMatches.takeIf { it.isNotEmpty() }?.sumOf { it.paid ?: 0.0 },
            contractTotal = activeMatches.takeIf { it.isNotEmpty() }?.sumOf { it.total ?: 0.0 }
        )
    }

    // --- UPDATER LOGIC ---

    fun checkForUpdates() {
        if (appContext == null) return
        viewModelScope.launch {
            try {
                val apiUrl = appContext!!.getString(R.string.update_repo_path)
                val release = withContext(Dispatchers.IO) { NetworkClient.githubApi.getLatestRelease(apiUrl) }
                val currentVer = BuildConfig.VERSION_NAME
                val remoteVer = release.tagName.replace("v", "")
                val localVer = currentVer.replace("v", "")
                
                if (remoteVer != localVer && isNewerVersion(remoteVer, localVer)) {
                    updateAvailableRelease = release
                }
            } catch (e: Exception) { }
        }
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        try {
            val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
            val lParts = local.split(".").map { it.toIntOrNull() ?: 0 }
            val length = maxOf(rParts.size, lParts.size)
            for (i in 0 until length) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
        } catch (e: Exception) { return false }
        return false
    }

    fun downloadUpdate(context: Context) {
        val release = updateAvailableRelease ?: return
        val apkAsset = release.assets.find { it.name.endsWith(".apk") } ?: return
        
        try {
            val url = apkAsset.downloadUrl
            val fileName = apkAsset.name
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(context.getString(R.string.update_notif_title))
                .setDescription(context.getString(R.string.update_notif_desc, release.tagName))
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                .setMimeType("application/vnd.android.package-archive")

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadId = manager.enqueue(request)
            
            isUpdateDownloading = true
            updateProgress = 0f
            isUpdateReady = false
            
            monitorUpdateDownload(context, downloadId!!)
            
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.update_error_download, e.message), Toast.LENGTH_LONG).show()
        }
    }

    private fun monitorUpdateDownload(context: Context, id: Long) {
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            var downloading = true
            while (downloading && isActive) {
                val query = DownloadManager.Query().setFilterById(id)
                var cursor: Cursor? = null
                try {
                    cursor = manager.query(query)
                    if (cursor.moveToFirst()) {
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val bytesDl = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val bytesTot = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        
                        if (status == DownloadManager.STATUS_SUCCESSFUL) {
                            downloading = false
                            val uriStr = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                            if (uriStr != null) {
                                val file = File(Uri.parse(uriStr).path!!)
                                val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                                withContext(Dispatchers.Main) {
                                    updateProgress = 1f
                                    isUpdateDownloading = false
                                    isUpdateReady = true
                                    updateLocalUri = contentUri
                                }
                            }
                        } else if (status == DownloadManager.STATUS_FAILED) {
                            downloading = false
                            withContext(Dispatchers.Main) {
                                isUpdateDownloading = false
                                Toast.makeText(context, context.getString(R.string.update_error_generic), Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            if (bytesTot > 0) {
                                withContext(Dispatchers.Main) { updateProgress = bytesDl.toFloat() / bytesTot.toFloat() }
                            }
                        }
                    } else {
                        downloading = false
                    }
                } catch (e: Exception) {
                    downloading = false
                } finally {
                    cursor?.close()
                }
                delay(500)
            }
        }
    }

    fun cancelUpdate(context: Context) {
        updateDownloadJob?.cancel()
        downloadId?.let { id ->
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.remove(id)
        }
        isUpdateDownloading = false
        updateProgress = 0f
        isUpdateReady = false
        downloadId = null
    }

    fun triggerInstallUpdate(context: Context) {
        updateLocalUri?.let { uri ->
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            }
            context.startActivity(installIntent)
        }
    }

    // --- END UPDATER LOGIC ---

    private fun loadLocalDictionary() {
        val savedJson = prefs?.loadData("custom_dictionary_json", String::class.java)
        if (savedJson != null) {
            try {
                val type = object : TypeToken<Map<String, String>>() {}.type
                dictionaryMap = Gson().fromJson(savedJson, type)
            } catch (e: Exception) {
                dictionaryMap = dictUtils.getDefaultDictionary()
            }
        } else {
            dictionaryMap = dictUtils.getDefaultDictionary()
            saveDictionary()
        }
    }

    private fun saveDictionary() {
        val json = Gson().toJson(dictionaryMap)
        prefs?.saveData("custom_dictionary_json", json)
    }

    fun addOrUpdateDictionaryEntry(key: String, value: String) {
        val mutable = dictionaryMap.toMutableMap()
        mutable[key.trim()] = value.trim()
        dictionaryMap = mutable
        saveDictionary()
    }

    fun removeDictionaryEntry(key: String) {
        val mutable = dictionaryMap.toMutableMap()
        mutable.remove(key)
        dictionaryMap = mutable
        saveDictionary()
    }

    fun resetDictionaryToDefault() {
        dictionaryMap = dictUtils.getDefaultDictionary()
        saveDictionary()
    }

    fun refresh() {
        if (isLoading) return
        refreshAllData(force = true)
    }

    fun onAppResume() {
        attemptAutoRefresh()
        checkForUpdates() 
    }

    fun onNetworkAvailable() {
        attemptAutoRefresh()
    }

    private fun attemptAutoRefresh() {
        if (appState != "APP" || isLoading) return
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastRefreshTime > refreshCooldownMs) {
            refreshAllData(force = false)
        }
    }

    private fun loadFromSharedPreferences() {
        prefs?.let { p ->
            userData = p.loadData("user_data", UserData::class.java)
            profileData = p.loadData("profile_data", StudentInfoResponse::class.java)
            payStatus = p.loadData("pay_status", PayStatusResponse::class.java)
            lsDebt = p.loadList("ls_debt")
            newsList = p.loadList("news_list")
            tuitionDetails = p.loadList("tuition_details")
            contractPaidAmount = p.loadData("contract_paid_amount", Double::class.java)
            contractTotalAmount = p.loadData("contract_total_amount", Double::class.java)
            fullSchedule = p.loadList("schedule_list")
            sessionData = p.loadList("session_list")
            transcriptData = p.loadList("transcript_list")
            val tmJson = p.prefs.getString("time_map", null)
            timeMap = if (tmJson != null) {
                try { Gson().fromJson(tmJson, object : TypeToken<Map<Int, String>>() {}.type) }
                catch (_: Exception) { emptyMap() }
            } else emptyMap()
            processScheduleLocally()
        }
    }

    internal fun loadOfflineData() {
        viewModelScope.launch {
            try {
                // Try to load from Room Database first
                val repository = prefs?.getRepository()
                if (repository != null) {
                    withContext(Dispatchers.IO) {
                        // Load data from Room
                        val roomUserData = repository.getUserDataSync()
                        val roomProfileData = repository.getProfileDataSync()
                        val roomPayStatus = repository.getPayStatusSync()
                        val roomNews = repository.getAllNewsSync()
                        val roomSchedule = repository.getAllSchedulesSync()
                        val roomTimeMap = repository.getTimeMapSync()
                        
                        withContext(Dispatchers.Main) {
                            // Use Room data if available, otherwise fall back to SharedPreferences
                            userData = roomUserData ?: prefs?.loadData("user_data", UserData::class.java)
                            profileData = roomProfileData ?: prefs?.loadData("profile_data", StudentInfoResponse::class.java)
                            payStatus = roomPayStatus ?: prefs?.loadData("pay_status", PayStatusResponse::class.java)
                            lsDebt = prefs?.loadList("ls_debt") ?: emptyList()
                            tuitionDetails = prefs?.loadList("tuition_details") ?: emptyList()
                            contractPaidAmount = prefs?.loadData("contract_paid_amount", Double::class.java)
                            contractTotalAmount = prefs?.loadData("contract_total_amount", Double::class.java)
                            
                            newsList = if (roomNews.isNotEmpty()) roomNews else prefs?.loadList("news_list") ?: emptyList()
                            fullSchedule = if (roomSchedule.isNotEmpty()) roomSchedule else prefs?.loadList("schedule_list") ?: emptyList()
                            timeMap = if (roomTimeMap.isNotEmpty()) roomTimeMap else {
                                val json = prefs?.prefs?.getString("time_map", null)
                                if (json != null) {
                                    try {
                                        val gson = com.google.gson.Gson()
                                        gson.fromJson(json, object : com.google.gson.reflect.TypeToken<Map<Int, String>>() {}.type)
                                    } catch (e: Exception) {
                                        emptyMap()
                                    }
                                } else {
                                    emptyMap()
                                }
                            }
                            
                            // Grades: always use SharedPreferences session_list which stores all semesters.
                            // Room grades only hold one semester (getAllGradesSync merges all entities into
                            // a single SessionResponse) and fetchSession() never writes to Room, so Room
                            // grades are always stale.  SharedPrefs is the authoritative multi-semester cache.
                            sessionData = prefs?.loadList("session_list") ?: emptyList()
                            
                            // transcriptData is separate - load from SharedPreferences fallback
                            transcriptData = prefs?.loadList("transcript_list") ?: emptyList()
                            
                            processScheduleLocally()
                        }
                    }
                } else {
                    // Fallback to SharedPreferences only
                    loadFromSharedPreferences()
                }
            } catch (e: Exception) {
                DebugLogger.log("DATA", "Error loading from Room, falling back to SharedPreferences: ${e.message}")
                // Fallback to SharedPreferences on error
                loadFromSharedPreferences()
            }
        }
    }

    fun setTheme(mode: String) {
        themeMode = mode
        prefs?.saveData("theme_mode_pref", mode)
    }

    fun setDocMode(mode: String) {
        downloadMode = mode
        prefs?.saveData("doc_download_mode", mode)
    }
    
    fun setAppLanguage(lang: String) {
        language = lang
        prefs?.saveData("language_pref", lang)
        processScheduleLocally()
    }

    fun login(email: String, pass: String) {
        viewModelScope.launch {
            isLoading = true; errorMsg = null; NetworkClient.cookieJar.clear(); NetworkClient.interceptor.authToken = null
            
            // Normalize email to ensure it has @oshsu.kg domain
            val normalizedEmail = EmailHelper.normalizeEmail(email)
            
            if (rememberMe) {
                prefs?.saveData("pref_remember_me", true)
                prefs?.saveData("pref_saved_email", normalizedEmail)
                prefs?.saveData("pref_saved_pass", pass)
            } else {
                prefs?.saveData("pref_remember_me", false)
                prefs?.saveData("pref_saved_email", "")
                prefs?.saveData("pref_saved_pass", "")
            }

            try {
                val resp = withContext(Dispatchers.IO) { NetworkClient.api.login(LoginRequest(normalizedEmail.trim(), pass.trim())) }
                val token = resp.authorisation?.token
                if (token != null) {
                    prefs?.saveToken(token)
                    NetworkClient.interceptor.authToken = token
                    NetworkClient.cookieJar.injectSessionCookies(token)

                    // Persist account in AccountManager ----------------------------
                    val existingAccount = accountManager?.getAllAccounts()
                        ?.find { it.email.equals(normalizedEmail, ignoreCase = true) }
                    val accountToSave = existingAccount?.copy(token = token, password = pass)
                        ?: SavedAccount(email = normalizedEmail, password = pass, token = token)
                    accountManager?.saveOrUpdateAccount(accountToSave)
                    accountManager?.setActiveAccount(accountToSave.id)
                    // ---------------------------------------------------------------

                    val wasAddingAccount = isAddingAccount
                    isAddingAccount = false
                    currentTab = 0
                    if (wasAddingAccount) {
                        // Reinitialize prefs for the newly logged-in account so its data
                        // is fully isolated from the previous account's cache.
                        val ctx = appContext
                        if (ctx != null) prefs = PrefsManager(ctx, accountToSave.id)
                        try { prefs?.getRepository()?.clearAll() } catch (_: Exception) {}

                        // Show the MyEDU loading splash while offline data is populated,
                        // then fade into the home screen — same experience as a fresh launch.
                        appState = "STARTUP"
                        loadOfflineData()
                        delay(700)
                    }
                    refreshAllData(force = true)
                    appState = "APP"
                    savedAccounts = accountManager?.getAllAccounts() ?: emptyList()
                } else errorMsg = appContext?.getString(R.string.error_credentials) ?: "Incorrect credentials"
            } catch (e: Exception) { 
                errorMsg = appContext?.getString(R.string.error_login_failed, e.message) ?: "Login Failed: ${e.message}" 
            }
            isLoading = false
        }
    }

    fun logout() {
        val wasRemember = rememberMe
        val savedE = loginEmail
        val savedP = loginPass

        // Best-effort server-side token revocation with an explicit Authorization header
        // so switching to a remaining account never races with NetworkClient's active token.
        val tokenToRevoke = prefs?.getToken()
        if (!tokenToRevoke.isNullOrBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    NetworkClient.api.logout("Bearer $tokenToRevoke").close()
                } catch (_: Exception) {}
            }
        }

        // Remove the current account from AccountManager before clearing prefs
        val activeId = accountManager?.getActiveAccountId()
        if (activeId != null) accountManager?.removeAccount(activeId)

        appState = "LOGIN"; currentTab = 0; userData = null; profileData = null; payStatus = null
        newsList = emptyList(); fullSchedule = emptyList(); sessionData = emptyList(); transcriptData = emptyList()
        cachedAvatarUri = null; lsDebt = emptyList()
        contractPaidAmount = null; contractTotalAmount = null
        appContext?.let {
            File(it.filesDir, "avatar_cache.jpg").delete()
            if (activeId != null) File(it.filesDir, "avatar_cache_$activeId.jpg").delete()
        }
        prefs?.clearAll(); NetworkClient.cookieJar.clear(); NetworkClient.interceptor.authToken = null
        
        prefs?.saveData("theme_mode_pref", themeMode)
        prefs?.saveData("doc_download_mode", downloadMode)
        prefs?.saveData("language_pref", language)
        prefs?.saveData("custom_dictionary_json", Gson().toJson(dictionaryMap))

        // Check if another account is available to switch to
        val remaining = accountManager?.getAllAccounts() ?: emptyList()
        savedAccounts = remaining
        if (remaining.isNotEmpty()) {
            val next = remaining.first()
            accountManager?.setActiveAccount(next.id)
            loginEmail = next.email
            loginPass = next.password
            rememberMe = true
            // Switch the prefs reference to the next account's own isolated cache file.
            val ctx = appContext
            if (ctx != null) prefs = PrefsManager(ctx, next.id)
            prefs?.saveData("pref_remember_me", true)
            prefs?.saveData("pref_saved_email", next.email)
            prefs?.saveData("pref_saved_pass", next.password)
            prefs?.saveData("theme_mode_pref", themeMode)
            prefs?.saveData("doc_download_mode", downloadMode)
            prefs?.saveData("language_pref", language)
            // Silently restore the next account's session
            val nextToken = next.token
            if (nextToken != null) {
                prefs?.saveToken(nextToken)
                NetworkClient.interceptor.authToken = nextToken
                NetworkClient.cookieJar.injectSessionCookies(nextToken)
                viewModelScope.launch(Dispatchers.IO) { try { prefs?.getRepository()?.clearAll() } catch (_: Exception) {} }
                loadOfflineData()
                appState = "APP"
                refreshAllData(force = true)
            }
            return
        }

        if (wasRemember) {
            prefs?.saveData("pref_remember_me", true)
            prefs?.saveData("pref_saved_email", savedE)
            prefs?.saveData("pref_saved_pass", savedP)
            loginEmail = savedE
            loginPass = savedP
            rememberMe = true
        }
    }

    /** Navigate to login screen to add a second account. Fields are always empty. */
    fun addAnotherAccount() {
        showAccountSwitcher = false
        isAddingAccount = true
        loginEmail = ""
        loginPass = ""
        appState = "LOGIN"
    }

    /** Cancel the "add account" flow and return to the already-active account. */
    fun cancelAddAccount() {
        isAddingAccount = false
        loginEmail = prefs?.loadData("pref_saved_email", String::class.java) ?: ""
        loginPass = prefs?.loadData("pref_saved_pass", String::class.java) ?: ""
        if (prefs?.getToken() != null) appState = "APP"
    }

        /** Switch the active session to [account] by fully restarting the app. */
    fun switchAccount(account: SavedAccount) {
        showAccountSwitcher = false
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = appContext ?: return@launch

            // 1. Set the new account as active.
            accountManager?.setActiveAccount(account.id)

            // 2. Seed the new account's own prefs file with credentials and
            //    account-agnostic settings so initSession() has everything it
            //    needs on the fresh start without any cross-account copying.
            val newPrefs = PrefsManager(ctx, account.id)
            val token = account.token
            if (token != null) newPrefs.saveToken(token) else newPrefs.clearToken()
            newPrefs.saveData("pref_saved_email", account.email)
            newPrefs.saveData("pref_saved_pass", account.password)
            newPrefs.saveData("pref_remember_me", true)
            newPrefs.saveData("theme_mode_pref", themeMode)
            newPrefs.saveData("doc_download_mode", downloadMode)
            newPrefs.saveData("language_pref", language)

            // 3. Clear Room DB — initSession() / loadOfflineData() will repopulate it
            //    from the new account's prefs on the fresh start.
            try { prefs?.getRepository()?.clearAll() } catch (_: Exception) {}

            // 4. Fully restart the app: FLAG_ACTIVITY_CLEAR_TASK kills the current task
            //    and starts a brand-new Activity, giving a clean ViewModel + home tab.
            val intent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            ctx.startActivity(intent)
        }
    }

    /** Update the cached name/avatar for the active account in AccountManager. */
    fun syncActiveAccountProfile() {
        val activeId = accountManager?.getActiveAccountId() ?: return
        val existing = accountManager?.getAllAccounts()?.find { it.id == activeId } ?: return
        val updated = existing.copy(
            name = userData?.name,
            lastName = userData?.last_name,
            avatarUrl = profileData?.avatar,
            cachedAvatarPath = prefs?.loadData("avatar_local_path", String::class.java)
        )
        accountManager?.saveOrUpdateAccount(updated)
        savedAccounts = accountManager?.getAllAccounts() ?: emptyList()
    }

    /**
     * Remove [account] from the saved account list.
     *
     * - If [account] is the **active** account this behaves exactly like [logout]:
     *   the session is cleared and either the next available account is restored or
     *   the app returns to the login screen.
     * - If [account] is a **background** account it is simply deleted from the list
     *   without touching the current session.
     */
    fun removeAccount(account: SavedAccount) {
        val isActive = account.id == accountManager?.getActiveAccountId()
        if (isActive) {
            // Re-use logout() which already handles "switch to next or go to LOGIN"
            logout()
        } else {
            accountManager?.removeAccount(account.id)
            savedAccounts = accountManager?.getAllAccounts() ?: emptyList()
        }
    }


    private fun refreshAllData(force: Boolean, retryCount: Int = 0) {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) { isRefreshing = true }
            try {
                val user = NetworkClient.api.getUser().user
                val profile = NetworkClient.api.getProfile()
                withContext(Dispatchers.Main) {
                    userData = user; profileData = profile
                    prefs?.saveData("user_data", user); prefs?.saveData("profile_data", profile)
                }
                profile?.avatar?.let { downloadAndCacheAvatar(it) }
                if (!IdDefinitions.isLoaded) {
                    try {
                        IdDefinitions.loadAll()
                        withContext(Dispatchers.Main) { areDictionariesLoaded = IdDefinitions.isLoaded }
                    } catch (_: Exception) {}
                }
                
                if (profile != null) {
                    try { val news = NetworkClient.api.getNews(); withContext(Dispatchers.Main) { newsList = news; prefs?.saveList("news_list", news) } } catch (_: Exception) {}
                    try { val pay = NetworkClient.getPayStatusSafe(); withContext(Dispatchers.Main) { payStatus = pay; prefs?.saveData("pay_status", pay) } } catch (_: Exception) {}
                    try { val debt = NetworkClient.getLsDebtSafe(); withContext(Dispatchers.Main) { lsDebt = debt; prefs?.saveList("ls_debt", debt) } } catch (_: Exception) {}
                    try {
                        val price = NetworkClient.api.getStudentPrice()
                        val snapshot = buildTuitionSnapshot(price, profile.active_semester)
                        withContext(Dispatchers.Main) {
                            tuitionDetails = snapshot.allTuitionHistoryPayments
                            contractPaidAmount = snapshot.contractPaid
                            contractTotalAmount = snapshot.contractTotal
                            prefs?.saveList("tuition_details", snapshot.allTuitionHistoryPayments)
                            prefs?.saveData("contract_paid_amount", snapshot.contractPaid)
                            prefs?.saveData("contract_total_amount", snapshot.contractTotal)
                        }
                    } catch (e: Exception) {
                        DebugLogger.log("TUITION", "Failed to refresh tuition snapshot: ${e.message}")
                    }
                    if (isGraduated) {
                        withContext(Dispatchers.Main) {
                            fullSchedule = emptyList()
                            todayClasses = emptyList()
                            determinedStream = null
                            determinedGroup = null
                            if (currentTab == 1) currentTab = 0
                            prefs?.saveList("schedule_list", emptyList<ScheduleItem>())
                        }
                    } else {
                        loadScheduleNetwork(profile)
                    }
                    fetchSession(profile)
                }
                lastRefreshTime = System.currentTimeMillis()
                checkForUpdates()
                withContext(Dispatchers.Main) { syncActiveAccountProfile() }
            } catch (e: Exception) {
                // --- RESTORED RETRY LOGIC ---
                val isAuthError = e.message?.contains("401") == true || e.message?.contains("HTTP 401") == true || e.message?.contains("Unauthenticated") == true
                
                if (isAuthError && retryCount == 0) {
                    val reloginSuccess = performSilentLogin()
                    if (reloginSuccess) {
                        refreshAllData(force, retryCount = 1) 
                        return@launch
                    } else {
                        withContext(Dispatchers.Main) { logout() }
                    }
                } else if (isAuthError) {
                    withContext(Dispatchers.Main) { logout() }
                }
            } finally {
                withContext(Dispatchers.Main) { isRefreshing = false; isLoading = false }
            }
        }
    }

    private suspend fun loadScheduleNetwork(profile: StudentInfoResponse) {
        val mov = profile.studentMovement ?: return
        try {
            val years = NetworkClient.api.getYears()
            val activeYearId = years.find { it.active }?.id ?: AcademicYearHelper.getDefaultActiveYearId()
            val times = try { NetworkClient.api.getLessonTimes(mov.id_speciality!!, mov.id_edu_form!!, activeYearId) } catch (e: Exception) { emptyList() }
            val wrappers = NetworkClient.api.getSchedule(mov.id_speciality!!, mov.id_edu_form!!, activeYearId, profile.active_semester ?: 1)
            withContext(Dispatchers.Main) {
                timeMap = times.associate { it.id_lesson to "${it.begin_time ?: ""} - ${it.end_time ?: ""}" }
                fullSchedule = wrappers.flatMap { it.schedule_items ?: emptyList() }.sortedBy { it.id_lesson }
                prefs?.saveList("schedule_list", fullSchedule)
                prefs?.saveData("time_map", timeMap)
                processScheduleLocally()
            }
        } catch (_: Exception) {}
    }

    private fun processScheduleLocally() {
        if (fullSchedule.isEmpty()) {
            determinedStream = null
            determinedGroup = null
            todayClasses = emptyList()
            return
        }
        determinedStream = fullSchedule.asSequence()
            .filter { it.subject_type?.name_en?.contains("Lection", ignoreCase = true) == true }
            .mapNotNull { it.stream?.numeric }
            .firstOrNull()
        determinedGroup = fullSchedule.asSequence()
            .filter { it.subject_type?.name_en?.contains("Practical", ignoreCase = true) == true }
            .mapNotNull { it.stream?.numeric }
            .firstOrNull()
            
        val cal = Calendar.getInstance()
        val loc = Locale(language) 
        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        
        // After 8 PM, show next day's name
        if (currentHour >= 20) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        var dayName = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, loc) ?: appContext?.getString(R.string.today) ?: "Today"
        if (dayName.isNotEmpty()) dayName = dayName.replaceFirstChar { if (it.isLowerCase()) it.titlecase(loc) else it.toString() }
        todayDayName = dayName

        // Use WidgetHelper to get classes with 8 PM logic
        todayClasses = myedu.oshsu.kg.widget.WidgetHelper.getTodayClasses(fullSchedule)
    }
    
    fun getSubjectTypeResId(item: ScheduleItem): Int? {
        val rawEn = item.subject_type?.name_en ?: ""
        val rawRu = item.subject_type?.name_ru ?: ""
        return when {
            rawEn.contains("Lection", ignoreCase = true) || rawRu.equals("Лекция", ignoreCase = true) -> R.string.type_lecture
            rawEn.contains("Practical", ignoreCase = true) || rawRu.contains("Практические", ignoreCase = true) -> R.string.type_practice
            rawEn.contains("Lab", ignoreCase = true) || rawRu.contains("Лаборатор", ignoreCase = true) -> R.string.type_lab
            else -> null
        }
    }

    private fun fetchSession(profile: StudentInfoResponse) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) { isGradesLoading = true }
                val oldSession = prefs?.loadList<SessionResponse>("session_list") ?: emptyList()
                val session = NetworkClient.api.getSession(profile.active_semester ?: 1)
                
                // Check for updates and send notifications
                val currentContext = appContext
                val currentPrefs = prefs
                if (oldSession.isNotEmpty() && session.isNotEmpty() && currentContext != null && currentPrefs != null) {
                    val localizedContext = NotificationHelper.getLocalizedContext(currentContext, currentPrefs)
                    val (gradeUpdates, portalUpdates) = NotificationHelper.checkForUpdates(oldSession, session, localizedContext)
                    if (gradeUpdates.isNotEmpty()) NotificationHelper.sendNotification(localizedContext, gradeUpdates, isPortalOpening = false)
                    if (portalUpdates.isNotEmpty()) NotificationHelper.sendNotification(localizedContext, portalUpdates, isPortalOpening = true)
                }
                
                withContext(Dispatchers.Main) { sessionData = session; prefs?.saveList("session_list", session) }
            } catch (_: Exception) {} finally { withContext(Dispatchers.Main) { isGradesLoading = false } }
        }
    }

    // --- JOURNAL FUNCTIONS ---
    fun openJournal(subject: SessionSubjectWrapper, semesterId: Int? = null) {
        selectedJournalSubject = subject
        // If semester is provided, use it; otherwise use current selected or active
        if (semesterId != null) {
            selectedSemesterId = semesterId
        }
        val availableTypes = subject.curricula?.conn_curricula_subjects_list
            ?.mapNotNull { it.id_subject_type }
            ?.distinct()
            .orEmpty()
        selectedJournalType = availableTypes.firstOrNull() ?: 1
        showJournalSheet = true
        fetchJournal()
    }
    
    fun changeJournalType(typeId: Int) {
        selectedJournalType = typeId
        fetchJournal()
    }
    
    fun fetchJournal() {
        val subject = selectedJournalSubject ?: return
        // Use id_curricula field from API response, fallback to marklist.id, then subject.id
        val curriculaId = subject.idCurricula ?: subject.marklist?.id?.toInt() ?: subject.subject?.id
        
        if (curriculaId == null) {
            DebugLogger.log("JOURNAL", "All ID fields are null, cannot fetch journal")
            viewModelScope.launch(Dispatchers.Main) {
                isJournalLoading = false
                isJournalOffline = false
                journalList = emptyList()
            }
            return
        }
        
        viewModelScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) { isJournalLoading = true; isJournalOffline = false }
                
                val semesterId = selectedSemesterId ?: profileData?.active_semester ?: 1
                val activeSemester = profileData?.active_semester ?: semesterId
                val currentActiveYear = AcademicYearHelper.getDefaultActiveYearId()
                val semesterDiff = activeSemester - semesterId
                val yearOffset = semesterDiff / 2  // fallback estimate if curricula.id_edu_year is absent
                val eduYearId = subject.curricula?.id_edu_year ?: (currentActiveYear - yearOffset)
                
                DebugLogger.log("JOURNAL", "Fetching journal: curricula=$curriculaId, semester=$semesterId, type=$selectedJournalType, year=$eduYearId (fromCurricula=${subject.curricula?.id_edu_year != null})")
                
                val journal = NetworkClient.api.getJournal(
                    idCurricula = curriculaId,
                    idSemester = semesterId,
                    idSubjectType = selectedJournalType,
                    idEduYear = eduYearId
                )
                
                DebugLogger.log("JOURNAL", "Received ${journal.size} journal entries")
                
                withContext(Dispatchers.Main) { 
                    journalList = journal
                    isJournalOffline = false
                }
            } catch (e: Exception) {
                DebugLogger.log("JOURNAL", "Failed to fetch journal: ${e.message}")
                withContext(Dispatchers.Main) {
                    journalList = emptyList()
                    isJournalOffline = true
                }
            } finally {
                withContext(Dispatchers.Main) { isJournalLoading = false }
            }
        }
    }

    fun fetchTranscript() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) { isTranscriptLoading = true; showTranscriptScreen = true; transcriptData = prefs?.loadList<TranscriptYear>("transcript_list") ?: emptyList() }
                val uid = userData?.id ?: return@launch
                val movId = profileData?.studentMovement?.id ?: return@launch 
                val transcript = NetworkClient.api.getTranscript(uid, movId)
                withContext(Dispatchers.Main) { transcriptData = transcript; prefs?.saveList("transcript_list", transcript) }
            } catch (e: Exception) { } finally { withContext(Dispatchers.Main) { isTranscriptLoading = false } }
        }
    }
    
    fun getTimeString(lessonId: Int): String = timeMap[lessonId] ?: "$lessonId"

    private fun getFormattedFileName(docType: String, lang: String? = null): String {
        val last = userData?.last_name ?: ""; val first = userData?.name ?: ""
        val cleanName = "$last $first".trim().replace(" ", "_").replace(".", "")
        val suffix = if (lang != null) "_$lang" else ""
        return "${cleanName}_${docType}${suffix}.pdf"
    }

    // --- PDF GENERATION LOGIC ---

    fun cancelPdfGeneration() {
        pdfGenerationJob?.cancel()
        isPdfGenerating = false
        pdfStatusMessage = null
    }

    fun clearPdfState() {
        generatedPdfUri = null
        pdfStatusMessage = null
        isPdfGenerating = false
    }

    fun generateTranscriptPdf(context: Context, lang: String) {
        if (isPdfGenerating) return
        val studentId = userData?.id ?: return
        
        pdfGenerationJob = viewModelScope.launch {
            isPdfGenerating = true
            generatedPdfUri = null
            pdfStatusMessage = context.getString(R.string.status_preparing_transcript)
            try {
                if (dictionaryMap.isEmpty()) loadLocalDictionary()
                var resources = if (lang == "en") cachedResourcesEn else cachedResourcesRu
                if (resources == null) {
                    pdfStatusMessage = context.getString(R.string.status_fetching_scripts)
                    val fetcher = jsFetcher ?: JsResourceFetcher(context)
                    resources = fetcher.fetchResources({ }, lang, dictionaryMap)
                    if (lang == "en") cachedResourcesEn = resources else cachedResourcesRu = resources
                }

                ensureActive()

                val movId = profileData?.studentMovement?.id ?: 0L
                val (infoJsonString, transcriptRaw, linkId, rawUrl) = withContext(Dispatchers.IO) {
                    val infoRaw = NetworkClient.api.getStudentInfoRaw(studentId, movId).string()
                    val infoJson = JSONObject(infoRaw)
                    infoJson.put("fullName", "${infoJson.optString("last_name")} ${infoJson.optString("name")} ${infoJson.optString("father_name")}".replace("null", "").trim())
                    val transcriptRaw = NetworkClient.api.getTranscriptDataRaw(studentId, movId).string()
                    val keyRaw = NetworkClient.api.getTranscriptLink(DocIdRequest(studentId)).string()
                    val keyObj = JSONObject(keyRaw)
                    
                    Quadruple(infoJson.toString(), transcriptRaw, keyObj.optLong("id"), keyObj.optString("url"))
                }
                
                val qrUrl = rawUrl.replace("https::/", "https://")
                
                pdfStatusMessage = context.getString(R.string.generating_pdf)
                val bytes = WebPdfGenerator(context).generatePdf(infoJsonString, transcriptRaw, linkId, qrUrl, resources!!, lang, dictionaryMap) { }
                
                pdfStatusMessage = context.getString(R.string.uploading_pdf)
                try {
                    uploadPdfOnly(linkId, studentId, bytes, getFormattedFileName("Transcript", lang), true)
                } catch (e: Exception) {
                    DebugLogger.log("PDF_UPLOAD", "Failed to upload transcript: ${e.message}")
                }
                
                saveToDownloads(context, bytes, getFormattedFileName("Transcript", lang))
                pdfStatusMessage = null
            } catch (e: CancellationException) {
                pdfStatusMessage = null
            } catch (e: Exception) {
                pdfStatusMessage = context.getString(R.string.error_generic, e.message)
                delay(3000); pdfStatusMessage = null
            } finally { 
                isPdfGenerating = false 
            }
        }
    }

    fun generateReferencePdf(context: Context, lang: String) {
        if (isPdfGenerating) return
        val studentId = userData?.id ?: return
        
        pdfGenerationJob = viewModelScope.launch {
            isPdfGenerating = true
            generatedPdfUri = null
            pdfStatusMessage = context.getString(R.string.status_preparing_reference)
            try {
                if (dictionaryMap.isEmpty()) loadLocalDictionary()
                var resources = if (lang == "en") cachedRefResourcesEn else cachedRefResourcesRu
                if (resources == null) {
                    pdfStatusMessage = context.getString(R.string.status_fetching_scripts)
                    val fetcher = refFetcher ?: ReferenceJsFetcher(context)
                    resources = fetcher.fetchResources({ }, lang, dictionaryMap)
                    if (lang == "en") cachedRefResourcesEn = resources else cachedRefResourcesRu = resources
                }

                ensureActive()

                val movId = profileData?.studentMovement?.id ?: 0L
                val (infoJsonString, licenseRaw, univRaw, linkId, rawUrl) = withContext(Dispatchers.IO) {
                    val infoRaw = NetworkClient.api.getStudentInfoRaw(studentId, movId).string()
                    val infoJson = JSONObject(infoRaw)
                    infoJson.put("fullName", "${infoJson.optString("last_name")} ${infoJson.optString("name")} ${infoJson.optString("father_name")}".replace("null", "").trim())
                    var specId = infoJson.optJSONObject("speciality")?.optInt("id") ?: infoJson.optJSONObject("lastStudentMovement")?.optJSONObject("speciality")?.optInt("id") ?: 0
                    var eduFormId = infoJson.optJSONObject("lastStudentMovement")?.optJSONObject("edu_form")?.optInt("id") ?: infoJson.optJSONObject("edu_form")?.optInt("id") ?: 0
                    val licenseRaw = NetworkClient.api.getSpecialityLicense(specId, eduFormId).string()
                    val univRaw = NetworkClient.api.getUniversityInfo().string()
                    val linkRaw = NetworkClient.api.getReferenceLink(DocIdRequest(studentId)).string()
                    val linkObj = JSONObject(linkRaw)
                    
                    val linkIdVal = linkObj.optLong("id")
                    
                    Quintuple(infoJson.toString(), licenseRaw, univRaw, linkIdVal, linkObj.optString("url"))
                }
                
                val qrUrl = rawUrl.replace("https::/", "https://")
                
                pdfStatusMessage = context.getString(R.string.generating_pdf)
                val bytes = ReferencePdfGenerator(context).generatePdf(infoJsonString, licenseRaw, univRaw, linkId, qrUrl, resources!!, prefs?.getToken() ?: "", lang, dictionaryMap) { }
                
                pdfStatusMessage = context.getString(R.string.uploading_pdf)
                try {
                    uploadPdfOnly(linkId, studentId, bytes, getFormattedFileName("Reference", lang), false)
                } catch (e: Exception) {
                    DebugLogger.log("PDF_UPLOAD", "Failed to upload reference: ${e.message}")
                }
                
                saveToDownloads(context, bytes, getFormattedFileName("Reference", lang))
                pdfStatusMessage = null
            } catch (e: CancellationException) {
                pdfStatusMessage = null
            } catch (e: Exception) {
                pdfStatusMessage = context.getString(R.string.error_generic, e.message)
                delay(3000); pdfStatusMessage = null
            } finally { 
                isPdfGenerating = false 
            }
        }
    }

    private suspend fun uploadPdfOnly(linkId: Long, studentId: Long, bytes: ByteArray, filename: String, isTranscript: Boolean) {
        val plain = "text/plain".toMediaTypeOrNull()
        val pdfType = "application/pdf".toMediaTypeOrNull()
        val bodyId = linkId.toString().toRequestBody(plain)
        val bodyStudent = studentId.toString().toRequestBody(plain)
        val filePart = MultipartBody.Part.createFormData("pdf", filename, bytes.toRequestBody(pdfType))
        
        withContext(Dispatchers.IO) { 
            if (isTranscript) NetworkClient.api.uploadPdf(bodyId, bodyStudent, filePart).string() 
            else NetworkClient.api.uploadReferencePdf(bodyId, bodyStudent, filePart).string() 
        }
    }

    private suspend fun saveToDownloads(context: Context, bytes: ByteArray, filename: String) {
        try {
            pdfStatusMessage = context.getString(R.string.status_saving)
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            var file = File(downloadsDir, filename)
            var counter = 1
            while (file.exists()) { file = File(downloadsDir, "${filename.substringBeforeLast(".")}($counter).${filename.substringAfterLast(".")}"); counter++ }
            withContext(Dispatchers.IO) { FileOutputStream(file).use { it.write(bytes) } }
            
            // Generate URI
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            
            withContext(Dispatchers.Main) {
                generatedPdfUri = uri // Enable "Open" button
                Toast.makeText(context, context.getString(R.string.status_saved, file.name), Toast.LENGTH_SHORT).show()
                try {
                    val intent = Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, "application/pdf"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK) }
                    context.startActivity(intent)
                } catch (e: Exception) { Toast.makeText(context, context.getString(R.string.error_no_pdf_viewer), Toast.LENGTH_LONG).show() }
            }
        } catch (e: Exception) { pdfStatusMessage = context.getString(R.string.status_save_failed, e.message); delay(2000) }
    }
    
    // Helpers
    data class Quadruple(val info: String, val transcript: String, val linkId: Long, val url: String)
    data class Quintuple(val info: String, val license: String, val univ: String, val linkId: Long, val url: String)
    
    // Widget management
    fun requestAddWidget() {
        addWidgetRequestPending = true
    }
}
