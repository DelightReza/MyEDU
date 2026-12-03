package myedu.oshsu.kg

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object IdDefinitions {

    var countries: Map<Int, DictionaryItem> = emptyMap()
    var oblasts: Map<Int, DictionaryItem> = emptyMap()
    var regions: Map<Int, DictionaryItem> = emptyMap()
    var nationalities: Map<Int, DictionaryItem> = emptyMap()
    var genders: Map<Int, DictionaryItem> = emptyMap()
    var periods: Map<Int, PeriodItem> = emptyMap()
    
    @Volatile private var areOpenLoaded = false
    @Volatile private var arePeriodsLoaded = false

    val isLoaded: Boolean
        get() = areOpenLoaded && arePeriodsLoaded

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        if (isLoaded) return@withContext
        try {
            if (!areOpenLoaded) {
                val c = safeCall { NetworkClient.api.getCountries() }.associateBy { it.id }
                val o = safeCall { NetworkClient.api.getOblasts() }.associateBy { it.id }
                val r = safeCall { NetworkClient.api.getRegions() }.associateBy { it.id }
                val n = safeCall { NetworkClient.api.getNationalities() }.associateBy { it.id }
                val g = safeCall { NetworkClient.api.getGenders() }.associateBy { it.id }
                if (c.isNotEmpty()) countries = c
                if (o.isNotEmpty()) oblasts = o
                if (r.isNotEmpty()) regions = r
                if (n.isNotEmpty()) nationalities = n
                if (g.isNotEmpty()) genders = g
                if (countries.isNotEmpty() && oblasts.isNotEmpty() && regions.isNotEmpty() && nationalities.isNotEmpty() && genders.isNotEmpty()) {
                    areOpenLoaded = true
                }
            }
            if (!arePeriodsLoaded && !NetworkClient.interceptor.authToken.isNullOrBlank()) {
                val p = safeCall { NetworkClient.api.getPeriods() }.associateBy { it.id }
                if (p.isNotEmpty()) {
                    periods = p
                    arePeriodsLoaded = true
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun <T> safeCall(call: suspend () -> List<T>): List<T> {
        return try { call() } catch (e: Exception) { emptyList() }
    }

    fun getCountryName(id: Int?, lang: String): String = countries[id]?.getName(lang) ?: "-"
    fun getOblastName(id: Int?, lang: String): String = oblasts[id]?.getName(lang) ?: "-"
    fun getRegionName(id: Int?, lang: String): String = regions[id]?.getName(lang) ?: "-"
    
    fun getPeriodName(id: Int?, lang: String): String {
        return periods[id]?.getName(lang) ?: "-"
    }
}
