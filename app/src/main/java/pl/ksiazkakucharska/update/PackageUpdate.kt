package pl.ksiazkakucharska.update

import android.app.PendingIntent
import android.content.*
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject
import java.io.*
import java.security.DigestOutputStream
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun reconstruct(info: JSONObject, delta: ByteArray, target: Map<String,Asset>,
    output: OutputStream, source: (String,Asset)->InputStream) {
    val digest = MessageDigest.getInstance("SHA-256")
    val stream = DigestOutputStream(output,digest)
    val chunks = info.getJSONArray("spans")
    val buffer = ByteArray(128*1024)
    val used = HashSet<String>()
    var offset = 0
    var total = 0L
    for (i in 0 until chunks.length()) {
        currentCoroutineContext().ensureActive()
        val entry = chunks.getJSONArray(i)
        val count = entry.getInt(0)
        val name = entry.getString(1)
        require(count in 0..(delta.size-offset) && name !in catalogNames && used.add(name))
        stream.write(delta,offset,count)
        offset += count
        val asset = target.getValue(name)
        source(name,asset).use { input ->
            var copied = 0
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                copied += n
                require(copied <= asset.size)
                stream.write(buffer,0,n)
            }
            require(copied == asset.size)
            total += copied
        }
    }
    stream.write(delta,offset,delta.size-offset)
    stream.flush()
    require(total + delta.size == info.getLong("size"))
    require(digest.digest().hex() == info.getString("apk"))
}

internal suspend fun Context.prepareApk(channel: JSONObject): File {
    val app = channel.getJSONObject("app")
    val ref = app.getString("ref")
    val info = JSONObject(String(download("$ref/updates/android.json",3_000_000,app.getString("info")),Charsets.UTF_8))
    val target = fetchIndex(ref,info.getString("content"))
    val file = File(cacheDir,"ksiazka-verified.apk")
    require(info.getLong("size") in 1..2_000_000_000L)
    val capacity = info.getLong("size")
    if (storage().usableSpace < 2 * capacity + 100_000_000) throw IOException("Za mało wolnego miejsca")
    prepareAssets(ref,target,Updates::status)
    Updates.status("Pobieranie aktualizacji aplikacji")
    val delta = download("$ref/updates/android.pack",info.getInt("bytes").also { require(it in 1..83886080) },info.getString("delta"))
    Updates.status("Sprawdzanie pakietu i zdjęć")
    file.outputStream().buffered(131072).use { out ->
        reconstruct(info,delta,target,out) { name,asset ->
            if (CatalogFiles.base[name] == asset) assets.open(name) else blob(asset).inputStream()
        }
    }
    @Suppress("DEPRECATION")
    val pkg = checkNotNull(packageManager.getPackageArchiveInfo(file.absolutePath,PackageManager.GET_SIGNATURES))
    @Suppress("DEPRECATION")
    require(pkg.packageName == packageName && pkg.versionCode == channel.getInt("code") && pkg.versionCode > code() &&
        pkg.signatures!!.single() == appInfo().signatures!!.single())
    return file
}

internal suspend fun Context.installVerified(file: File, manual: Boolean) {
    val installer = packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
        setAppPackageName(packageName)
        setSize(file.length())
        if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    }
    val id = installer.createSession(params)
    var committed = false
    try {
        installer.openSession(id).use { session ->
            session.openWrite("base.apk",0,file.length()).use { out ->
                file.inputStream().use { it.copyTo(out,131072) }
                session.fsync(out)
            }
            currentCoroutineContext().ensureActive()
            if (!Updates.canApply(manual)) throw Busy()
            val result = PendingIntent.getBroadcast(this,id,
                Intent(this,InstallResult::class.java).setAction("$packageName.INSTALL_RESULT"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            Updates.status("Instalowanie aktualizacji")
            session.commit(result.intentSender)
            committed = true
        }
    } finally {
        if (!committed) runCatching { installer.abandonSession(id) }
        file.delete()
    }
}

class InstallResult : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE)
        val text = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                Updates.approval.value = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                "Android wymaga potwierdzenia aktualizacji"
            }
            PackageInstaller.STATUS_SUCCESS -> "Zainstalowano aktualizację"
            else -> "Android nie zainstalował aktualizacji (kod $status). Spróbuj ponownie."
        }
        context.prefs().edit().putString("lastState",text).apply()
        Updates.status(text)
    }
}
