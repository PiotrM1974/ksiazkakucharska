package pl.ksiazkakucharska.data.photo

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import pl.ksiazkakucharska.domain.photo.FoodLabels
import pl.ksiazkakucharska.domain.photo.MealRecognition
import pl.ksiazkakucharska.domain.photo.PhotoAction
import pl.ksiazkakucharska.domain.photo.PhotoApproval
import pl.ksiazkakucharska.domain.photo.PhotoBudget

/** Personal device only. Never bundle a publisher key in a distributable client. */
internal class PrivatePhotoApi(context: Context) {
    private val secret = AtomicFile(File(context.noBackupFilesDir, "photo-api.bin"))
    private val budget = AtomicFile(File(context.noBackupFilesDir, "photo-attempts.txt"))
    private val guard = context.getSystemService(KeyguardManager::class.java)
    private val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private val approval = PhotoApproval(SystemClock::elapsedRealtime)
    val restriction: String? get() = when {
        debug -> "W wersji testowej zapis klucza i płatna analiza są wyłączone."
        guard?.isDeviceSecure != true -> "Do analizy potrzebna jest blokada ekranu znana tylko dorosłemu."
        else -> null
    }

    // Works on API 26+ without requesting biometric permissions or installing a dependency.
    @Suppress("DEPRECATION")
    fun request(action: PhotoAction): Intent? {
        if (action != PhotoAction.REMOVE && restriction != null) return null
        if (guard?.isDeviceSecure != true) return null
        val purpose = when (action) {
            PhotoAction.SEND -> "Potwierdź płatne wysłanie jednego zdjęcia do OpenAI."
            PhotoAction.SAVE -> "Potwierdź zapis klucza OpenAI na tym urządzeniu."
            PhotoAction.REMOVE -> "Potwierdź usunięcie klucza OpenAI z tego urządzenia."
        }
        return guard.createConfirmDeviceCredentialIntent("Zgoda dorosłego", purpose)?.also { approval.begin(action) }
    }

    fun finish(code: Int): Boolean = approval.finish(code == Activity.RESULT_OK)

    private fun requireApproval(action: PhotoAction) {
        if (!approval.consume(action) || guard?.isDeviceSecure != true ||
            (action != PhotoAction.REMOVE && restriction != null)) {
            throw Problem("Brak potwierdzenia dorosłego. Nie wykonano operacji.")
        }
    }

    private fun reserveAttempt() = synchronized(lock) {
        val attempts = if (budget.baseFile.exists()) budget.readFully().decodeToString().lines().map { it.toLong() }
            else emptyList()
        val reserved = PhotoBudget.reserve(attempts, System.currentTimeMillis())
            ?: throw Problem("Limit to 5 prób w ciągu 24 godzin i 30 sekund przerwy. Wpisz składniki ręcznie.")
        val stream = budget.startWrite()
        try {
            stream.write(reserved.joinToString("\n").toByteArray())
            budget.finishWrite(stream)
        } catch (e: Exception) {
            budget.failWrite(stream)
            throw e
        }
        check(budget.readFully().decodeToString() == reserved.joinToString("\n"))
    }

    private companion object {
        const val ALIAS = "cookbook.photo.personal.v1"
        const val IV_SIZE = 12
        val lock = Any()
    }

    private fun keyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    fun configured() = synchronized(lock) { secret.baseFile.isFile }

    fun save(value: String) = synchronized(lock) {
        requireApproval(PhotoAction.SAVE)
        require(value.length in 12..1024 && value.all { it.code in 33..126 })
        val key = keyStore().getKey(ALIAS, null) as? SecretKey ?: KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
                init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256).build())
            }.generateKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        check(cipher.iv.size == IV_SIZE)
        val plain = value.toByteArray()
        val encrypted = try { cipher.doFinal(plain) } finally { plain.fill(0) }
        val stream = secret.startWrite()
        try {
            stream.write(cipher.iv)
            stream.write(encrypted)
            secret.finishWrite(stream)
        } catch (e: Exception) {
            secret.failWrite(stream)
            throw e
        }
    }

    fun clear() = synchronized(lock) {
        requireApproval(PhotoAction.REMOVE)
        secret.delete()
        keyStore().deleteEntry(ALIAS)
        check(!secret.baseFile.exists())
    }

    private fun authorization(): String = synchronized(lock) {
        val stored = secret.readFully()
        val key = keyStore().getKey(ALIAS, null) as SecretKey
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, stored, 0, IV_SIZE))
        val bytes = cipher.doFinal(stored, IV_SIZE, stored.size - IV_SIZE)
        try { "Bearer " + bytes.toString(Charsets.UTF_8) } finally { bytes.fill(0) }
    }

    // Only fixed, local error strings are displayed. API responses can echo parts of a key.
    class Problem(val explanation: String) : Exception()

    suspend fun recognize(jpeg: ByteArray): FoodLabels {
        requireApproval(PhotoAction.SEND)
        if (jpeg.size !in 1..3*1024*1024) throw Problem("Zdjęcie jest za duże. Spróbuj z innym.")
        val payload = MealRecognition.request(Base64.encodeToString(jpeg, Base64.NO_WRAP))
            .toString().toByteArray(Charsets.UTF_8)
        val auth = try { authorization() } catch (_: Exception) {
            throw Problem("Nie mogę odczytać klucza. Dodaj go ponownie w ustawieniach.")
        }
        currentCoroutineContext().ensureActive()
        reserveAttempt()
        val connection = URL("https://api.openai.com/v1/responses").openConnection() as HttpsURLConnection
        try {
            connection.apply {
                instanceFollowRedirects = false
                useCaches = false
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 40_000
                doOutput = true
                setFixedLengthStreamingMode(payload.size)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", auth)
            }
            currentCoroutineContext().ensureActive()
            connection.outputStream.use { it.write(payload) }
            when (connection.responseCode) {
                200 -> Unit
                401, 403 -> throw Problem("Sprawdź klucz i dostęp do modelu w projekcie OpenAI.")
                429 -> throw Problem("Sprawdź limit zapytań lub środki na koncie API.")
                400, 413 -> throw Problem("Nie udało się przeanalizować zdjęcia. Spróbuj z innym ujęciem.")
                else -> throw Problem("Analiza jest teraz niedostępna. Wpisz składniki ręcznie.")
            }
            val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return try { MealRecognition.parse(response) } catch (_: Exception) {
                throw Problem("Nie udało się odczytać wyniku. Spróbuj ponownie lub wpisz produkty.")
            }
        } catch (_: SocketTimeoutException) {
            throw Problem("Minął czas oczekiwania na odpowiedź. Możesz wpisać składniki ręcznie.")
        } catch (_: IOException) {
            throw Problem("Nie można połączyć się z OpenAI. Sprawdź internet lub wpisz składniki ręcznie.")
        } finally {
            connection.disconnect()
        }
    }
}
