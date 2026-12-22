package pl.ksiazkakucharska.update

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.security.cert.CertificateFactory
import java.util.Base64

internal const val REPO = "PiotrM1974/ksiazkakucharska"
internal val sha = Regex("[a-f0-9]{64}")
internal val commit = Regex("[a-f0-9]{40}")
private val media = Regex("""(?:recipes|steps)/[a-zA-Z0-9_-][a-zA-Z0-9._-]*\.(?:jpg|jpeg|png|webp)""", RegexOption.IGNORE_CASE)
internal val catalogNames = setOf("photo-assignments.json", "step-photo-assignments.json", "staged-recipes.json", "portion-rules.json")
internal fun Context.prefs() = getSharedPreferences("github-updates", Context.MODE_PRIVATE)

@Suppress("DEPRECATION")
internal fun Context.appInfo() = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)

@Suppress("DEPRECATION")
internal fun Context.code() = appInfo().versionCode
@Suppress("DEPRECATION")
internal fun Context.releaseKey(): PublicKey = CertificateFactory.getInstance("X.509")
    .generateCertificate(appInfo().signatures!!.single().toByteArray().inputStream()).publicKey

internal fun verifyChannel(raw: String, key: PublicKey): JSONObject {
    val envelope = JSONObject(raw)
    val bytes = Base64.getDecoder().decode(envelope.getString("payload"))
    val verifier = Signature.getInstance("SHA256withRSA")
    verifier.initVerify(key)
    verifier.update("CookbookChannel/v1\n".toByteArray())
    verifier.update(bytes)
    require(verifier.verify(Base64.getDecoder().decode(envelope.getString("signature")))) { "Podpis" }
    return JSONObject(String(bytes, Charsets.UTF_8)).also {
        require(it.getInt("format") == 1 && it.getString("package") == "pl.ksiazkakucharska")
        require(it.getLong("serial") > 0 && it.getInt("code") > 0)
        require(it.getString("ref").matches(commit) && it.getString("content").matches(sha))
        val app = it.getJSONObject("app")
        require(app.getString("ref").matches(commit) && app.getString("info").matches(sha))
    }
}

internal fun Context.wifi() = getSystemService(ConnectivityManager::class.java)?.let { manager ->
    val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return@let false
    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
} == true

internal fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
internal fun ByteArray.hash() = MessageDigest.getInstance("SHA-256").digest(this).hex()

internal data class Asset(val digest: String, val size: Int)
internal fun parseIndex(raw: String): Map<String, Asset> {
    val obj = JSONObject(raw)
    require(obj.length() in 4..30000 && catalogNames.all(obj::has))
    return obj.keys().asSequence().associateWith { path ->
        require(path in catalogNames || path.matches(media))
        val a = obj.getJSONArray(path)
        Asset(a.getString(0), a.getInt(1)).also { require(it.digest.matches(sha) && it.size in 1..33554432) }
    }
}

internal fun Context.download(path: String, max: Int, expected: String? = null): ByteArray {
    val manager = checkNotNull(getSystemService(ConnectivityManager::class.java))
    val network = manager.activeNetwork ?: throw IOException("Wi-Fi")
    if (manager.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true) throw IOException("Wi-Fi")
    val url = URL("https://raw.githubusercontent.com/$REPO/$path")
    val conn = network.openConnection(url) as HttpURLConnection
    try {
        conn.instanceFollowRedirects = false
        conn.connectTimeout = 15000
        conn.readTimeout = 35000
        conn.useCaches = false
        conn.setRequestProperty("Cache-Control", "no-cache")
        conn.setRequestProperty("User-Agent", "KsiazkaKucharska-Android")
        if (conn.responseCode != 200) throw IOException("HTTP " + conn.responseCode)
        require(conn.contentLengthLong <= max)
        val out = ByteArrayOutputStream()
        conn.inputStream.use { stream ->
            val buffer = ByteArray(65536)
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                require(out.size() + n <= max)
                out.write(buffer,0,n)
            }
        }
        return out.toByteArray().also { if (expected != null) require(it.hash() == expected) }
    } finally { conn.disconnect() }
}

internal fun Context.storage() = File(filesDir,"updates").apply { mkdirs() }
internal fun Context.blob(asset: Asset) = File(storage(),asset.digest)
internal fun Context.fetchIndex(ref: String, hash: String): Map<String, Asset> {
    require(ref.matches(commit) && hash.matches(sha))
    val file = File(storage(),hash+".json")
    val bytes = if (file.isFile && file.readBytes().hash() == hash) file.readBytes() else
        download("$ref/updates/content.json", 4_000_000, hash).also { file.writeBytes(it) }
    return parseIndex(String(bytes,Charsets.UTF_8))
}

internal object CatalogFiles {
    val base by lazy {
        checkNotNull(javaClass.getResourceAsStream("/bundled.json")).bufferedReader().use { parseIndex(it.readText()) }
    }
    @Volatile var overlay = emptyMap<String,Asset>()
    fun open(ctx: Context, path: String): InputStream {
        val file = overlay[path]
        if (file != null) return ctx.blob(file).inputStream()
        if (path == "portion-rules.json") return checkNotNull(javaClass.getResourceAsStream("/portion-rules.json"))
        return ctx.assets.open(path)
    }
}

internal suspend fun Context.prepareAssets(ref: String, target: Map<String,Asset>, progress: (String)->Unit) {
    val changed = target.filter { (name,asset) -> CatalogFiles.base[name] != asset }
    val space = changed.values.filter { !blob(it).exists() }.sumOf { it.size.toLong() }
    require(storage().usableSpace > space + 48_000_000)
    var count = 0
    for ((name,asset) in changed) {
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        val file = blob(asset)
        count++
        if (file.isFile && file.length() == asset.size.toLong() && file.readBytes().hash() == asset.digest) continue
        progress("Pobieranie zmian · $count z " + changed.size)
        val dir = if (name == "portion-rules.json") "resources" else "assets"
        val bytes = download("$ref/app/src/main/$dir/$name",asset.size,asset.digest)
        require(bytes.size == asset.size)
        val part = File(storage(),asset.digest+".part")
        part.writeBytes(bytes)
        check(part.renameTo(file))
    }
}
