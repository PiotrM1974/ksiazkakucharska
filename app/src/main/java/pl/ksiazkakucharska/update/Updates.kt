package pl.ksiazkakucharska.update

import android.app.job.*
import android.content.*
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import org.json.JSONObject
import pl.ksiazkakucharska.data.RecipeRepository
import pl.ksiazkakucharska.data.demo.*
import pl.ksiazkakucharska.domain.catalog.searchKey
import pl.ksiazkakucharska.ui.replacePortionRules
import pl.ksiazkakucharska.ui.resetGallery
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

internal class Busy : Exception()
internal object Updates {
    private const val DAILY = 27041
    private const val RETRY = 27042
    private val lock = Mutex()
    val message = MutableStateFlow("")
    val running = MutableStateFlow(false)
    val approval = MutableStateFlow<Intent?>(null)
    val revision = MutableStateFlow(0)
    @Volatile var page = "HOME"
    @Volatile var lastTouch = 0L
    fun status(text: String) { message.value = text }
    fun canApply(manual: Boolean): Boolean = if (manual) page == "SETTINGS"
        else page == "HOME" && (lastTouch == 0L || SystemClock.elapsedRealtime() - lastTouch >= 120000)

    fun schedule(ctx: Context, later: Boolean = false) {
        val scheduler = ctx.getSystemService(JobScheduler::class.java) ?: return
        if (!ctx.prefs().getBoolean("enabled",true)) {
            scheduler.cancel(DAILY)
            scheduler.cancel(RETRY)
            return
        }
        val id = if (later) RETRY else DAILY
        if (scheduler.getPendingJob(id) != null) return
        val job = JobInfo.Builder(id, ComponentName(ctx, UpdateJob::class.java)).setPersisted(true)
        if (Build.VERSION.SDK_INT >= 28) job.setRequiredNetwork(NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build())
        else job.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        if (later) job.setMinimumLatency(TimeUnit.MINUTES.toMillis(30))
        else job.setPeriodic(TimeUnit.DAYS.toMillis(1),TimeUnit.HOURS.toMillis(6))
        scheduler.schedule(job.build())
    }

    private fun saveStatus(ctx: Context,text: String) {
        ctx.prefs().edit().putString("lastState",text).apply()
        status(text)
    }

    suspend fun check(ctx: Context, manual: Boolean): Boolean {
        if (!lock.tryLock()) return false
        running.value = true
        val prefs = ctx.prefs()
        try {
            if (!manual && !prefs.getBoolean("enabled",true)) return false
            if (!ctx.wifi()) throw IOException("Wymagane połączenie Wi-Fi")
            status("Sprawdzanie aktualizacji przez Wi-Fi…")
            val suffix = if (manual) "?check=${System.currentTimeMillis()}" else ""
            val channel = verifyChannel(String(ctx.download("main/updates/stable.json$suffix",32_768),Charsets.UTF_8),ctx.releaseKey())
            val code = channel.getInt("code")
            val serial = channel.getLong("serial")
            require(serial >= prefs.getLong("highest",0))
            prefs.edit().putLong("highest",serial).putLong("checked",System.currentTimeMillis())
                .putString("note",channel.getString("note")).putString("available",channel.getString("version")).apply()
            if (code < ctx.code()) {
                saveStatus(ctx,"Masz nowszą wersję aplikacji")
                return false
            }
            currentCoroutineContext().ensureActive()
            if (code > ctx.code() && !canApply(manual)) throw Busy()
            if (code > ctx.code()) {
                if (!ctx.packageManager.canRequestPackageInstalls()) {
                    saveStatus(ctx,"Zezwól na aktualizacje Książki w systemie Android")
                    return false
                }
                approval.value = null
                val file = ctx.prepareApk(channel)
                if (!canApply(manual) || (!manual && !prefs.getBoolean("enabled",true))) throw Busy()
                ctx.installVerified(file,manual)
                return false
            }
            val hash = channel.getString("content")
            val current = prefs.getString("active$code","").orEmpty()
            if (current == hash || (current.isEmpty() && bundledHash() == hash)) {
                saveStatus(ctx,"Aplikacja i przepisy są aktualne")
                return false
            }
            if (!canApply(manual)) throw Busy()
            val ref = channel.getString("ref")
            val target = ctx.fetchIndex(ref,hash)
            ctx.prepareAssets(ref,target,::status)
            currentCoroutineContext().ensureActive()
            if (!canApply(manual) || (!manual && !prefs.getBoolean("enabled",true))) throw Busy()
            check(prefs.edit().putString("pending$code",hash).commit())
            saveStatus(ctx,"Pobrano zmiany w katalogu")
            revision.value++
            return false
        } catch (_: Busy) {
            saveStatus(ctx,"Wrócę do aktualizacji po zakończeniu pracy w aplikacji")
            return true
        } catch (e: CancellationException) { throw e }
        catch (e: IOException) {
            saveStatus(ctx,"Nie udało się pobrać zmian. " + (e.message?.takeIf { it.startsWith("HTTP ") || it.startsWith("Za mało") || it.startsWith("Wymagane") } ?: "Sprawdź połączenie Wi-Fi."))
            return true
        } catch (e: Exception) {
            android.util.Log.w("CookbookUpdate","Update rejected",e)
            saveStatus(ctx,"Nie udało się zweryfikować aktualizacji. Zachowano obecną wersję.")
            return false
        } finally {
            running.value = false
            lock.unlock()
        }
    }

    private fun bundledHash() = checkNotNull(javaClass.getResourceAsStream("/bundled.json")).use { it.readBytes().hash() }

    // Only switch catalogs at the root of the UI. The database is updated in one Room transaction.
    suspend fun load(ctx: Context, repo: RecipeRepository) {
        val prefs = ctx.prefs()
        val code = ctx.code()
        val active = prefs.getString("active$code","").orEmpty()
        val pending = prefs.getString("pending$code",null)
        val stamp = ctx.appInfo().lastUpdateTime
        suspend fun apply(hash: String) {
            val files = if (hash.isEmpty() || hash == bundledHash()) emptyMap() else {
                val bytes = File(ctx.storage(),"$hash.json").readBytes()
                require(bytes.hash() == hash)
                parseIndex(String(bytes,Charsets.UTF_8)).filter { (name,item) -> CatalogFiles.base[name] != item }
            }
            require(files.values.all { ctx.blob(it).length() == it.size.toLong() })
            CatalogFiles.overlay = files
            resetGallery()
            replacePortionRules(JSONObject(CatalogFiles.open(ctx,"portion-rules.json").bufferedReader().use { it.readText() }))
            repo.seedBuiltIns("$stamp/$hash") {
                val recipes = loadActiveDishPhotos(ctx,demoRecipes) + loadStagedRecipes(ctx)
                require(recipes.distinctBy { it.id }.size == recipes.size)
                require(recipes.distinctBy { searchKey(it.title).filter(Char::isLetterOrDigit) }.size == recipes.size)
                recipes
            }
        }
        try {
            apply(pending ?: active)
            if (pending != null) {
                check(prefs.edit().putString("active$code",pending).putString("previous$code",active)
                    .putLong("catalogDate",System.currentTimeMillis()).remove("pending$code").commit())
                saveStatus(ctx,"Katalog został zaktualizowany")
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            if (pending == null && active.isEmpty()) throw e
            val fallback = if (pending != null) active else ""
            prefs.edit().remove("pending$code").putString("active$code",fallback).apply()
            apply(fallback)
            saveStatus(ctx,"Przywrócono ostatni działający katalog")
        }
    }
}

class UpdateJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tasks = mutableMapOf<Int,Job>()
    override fun onStartJob(params: JobParameters): Boolean {
        tasks[params.jobId] = scope.launch {
            val retry = Updates.check(applicationContext,false)
            withContext(Dispatchers.Main) {
                tasks.remove(params.jobId)
                jobFinished(params,retry)
            }
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean {
        tasks.remove(params.jobId)?.cancel()
        return prefs().getBoolean("enabled",true)
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}

class Replaced : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        context.prefs().edit().remove("catalogDate").putString("lastState","Zainstalowano wersję " + context.appInfo().versionName).apply()
        Updates.schedule(context)
        Updates.schedule(context,true)
    }
}
