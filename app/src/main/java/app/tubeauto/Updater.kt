package app.tubeauto

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Aktualizacja TubeAUTO z wydań na GitHubie (menu > Update). Łączy się z GitHubem tylko
 * po stuknięciu "Check now" i "Download".
 *
 * Plik trafia do pamięci podręcznej aplikacji i jest instalowany dopiero po sprawdzeniu:
 * suma SHA-256 podana przez GitHub, nazwa pakietu, nowszy numer wersji i ten sam podpis.
 */
object Updater {

    private const val REPO = "https://github.com/moskil2/TubeAUTO/"
    private const val LATEST = "https://api.github.com/repos/moskil2/TubeAUTO/releases/latest"
    private const val TIMEOUT_MS = 20_000
    private const val NO_CONNECTION = "Could not reach GitHub. Check the internet connection and try again."

    class Release(val version: String, val notes: String, val url: String, val size: Long, val sha256: String) {
        val megabytes get() = size / 1_000_000
    }

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data object UpToDate : State
        class Available(val release: Release, val message: String? = null) : State
        class Downloading(val release: Release, val done: Long) : State
        class Verifying(val release: Release) : State
        class Ready(val release: Release) : State
        class Message(val text: String) : State
    }

    /** Stan wspólny dla ekranu Update; zmieniany tylko na wątku głównym. */
    var state by mutableStateOf<State>(State.Idle)
        private set

    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var cancelled = false

    /** Wiadomość dla użytkownika zamiast technicznego opisu. */
    private class Stop(message: String) : Exception(message)

    private fun busy() = state.let { it is State.Checking || it is State.Downloading || it is State.Verifying }

    private fun show(value: State) {
        main.post { state = value }
    }

    // --- sprawdzenie ---

    fun check(context: Context) {
        if (busy()) return
        val app = context.applicationContext
        state = State.Checking
        Thread {
            val result = try {
                val release = latest()
                Dziennik.event("Aktualizacja: na GitHubie ${release.version}, tutaj ${BuildConfig.VERSION_NAME}")
                when {
                    !isNewer(release.version, BuildConfig.VERSION_NAME) -> State.UpToDate
                    file(app, release).length() == release.size -> {
                        // Pobrane wcześniej: nie pobieraj drugi raz, ale sprawdź ponownie
                        show(State.Verifying(release))
                        verified(app, release)
                    }
                    else -> State.Available(release)
                }
            } catch (e: Stop) {
                State.Message(e.message!!)
            } catch (e: Exception) {
                Dziennik.event("Aktualizacja: sprawdzenie: $e")
                State.Message(NO_CONNECTION)
            }
            show(result)
        }.start()
    }

    private fun latest(): Release {
        val c = open(LATEST)
        try {
            c.setRequestProperty("Accept", "application/vnd.github+json")
            if (c.responseCode == 403 || c.responseCode == 429) {
                throw Stop("GitHub is busy right now. Try again in an hour.")
            }
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return parse(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    private fun parse(json: String): Release {
        val o = JSONObject(json)
        val assets = o.getJSONArray("assets")
        val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
            .firstOrNull { it.getString("name").endsWith(".apk") && !it.getString("name").endsWith("-debug.apk") }
        val url = apk?.optString("browser_download_url").orEmpty()
        val digest = apk?.optString("digest").orEmpty()
        val version = o.getString("tag_name").removePrefix("v")
        if (apk == null || !url.startsWith(REPO) || !digest.startsWith("sha256:") ||
            !Regex("""\d+(\.\d+)*""").matches(version)
        ) {
            throw Stop("The new version is not ready on GitHub yet. Try again later.")
        }
        return Release(version, plainNotes(o.optString("body")), url, apk.getLong("size"), digest.removePrefix("sha256:").lowercase())
    }

    /** Opis wydania bez znaczników Markdown i bez linku do instrukcji na końcu. */
    private fun plainNotes(body: String): String = body.replace("\r", "")
        .substringBefore("\nInstall guide")
        .replace("**", "").replace("`", "")
        .replace(Regex("""\[([^\]]+)]\([^)]+\)"""), "$1")
        .replace(Regex("""\n {2,}"""), " ")
        .trim()

    fun isNewer(candidate: String, current: String): Boolean {
        val a = candidate.split(".").map { it.toIntOrNull() ?: 0 }
        val b = current.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
            if (d != 0) return d > 0
        }
        return false
    }

    // --- pobranie ---

    fun download(context: Context, release: Release) {
        if (busy()) return
        val app = context.applicationContext
        cancelled = false
        state = State.Downloading(release, 0)
        Thread {
            val part = File(dir(app), "pobieranie.part")
            val result = try {
                // Pobrany plik, kopia instalatora i zainstalowana aplikacja
                if (dir(app).usableSpace < release.size * 3) {
                    throw Stop("Not enough free space. Free about ${release.megabytes * 3} MB on the phone and try again.")
                }
                fetch(release, part)
                show(State.Verifying(release))
                val target = file(app, release)
                target.delete()
                if (!part.renameTo(target)) throw IOException("zmiana nazwy pliku")
                verified(app, release)
            } catch (e: Stop) {
                State.Available(release, e.message)
            } catch (e: Exception) {
                Dziennik.event("Aktualizacja: pobieranie: $e")
                State.Available(release, if (cancelled) null else "The download stopped. Check the internet connection and try again.")
            }
            part.delete()
            show(result)
        }.start()
    }

    fun cancel() {
        cancelled = true
    }

    private fun fetch(release: Release, part: File) {
        val c = open(release.url)
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            var done = 0L
            var shown = 0L
            c.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (cancelled) throw IOException("przerwane przez użytkownika")
                        val n = input.read(buf)
                        if (n < 0) break
                        done += n
                        if (done > release.size) throw IOException("plik większy niż w opisie wydania")
                        output.write(buf, 0, n)
                        if (done - shown >= 1_000_000) {
                            shown = done
                            show(State.Downloading(release, done))
                        }
                    }
                }
            }
            if (done != release.size) throw IOException("pobrane $done z ${release.size}")
        } finally {
            c.disconnect()
        }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        setRequestProperty("User-Agent", "TubeAUTO")
    }

    // --- sprawdzenie pliku ---

    /** Gotowe do instalacji albo, gdy plik się nie zgadza, usunięcie go i powrót do pobierania. */
    private fun verified(context: Context, release: Release): State {
        val f = file(context, release)
        val reason = mismatch(context, f, release)
        Dziennik.event("Aktualizacja: plik ${f.name}: ${reason ?: "zgodny"}")
        if (reason == null) return State.Ready(release)
        f.delete()
        return State.Available(release, "The downloaded file did not match the published one, so it was removed. Download it again.")
    }

    private fun mismatch(context: Context, f: File, release: Release): String? {
        if (sha256(f) != release.sha256) return "inna suma SHA-256"
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val flags = PackageManager.GET_SIGNATURES or
            (if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else 0)
        val new = pm.getPackageArchiveInfo(f.path, flags) ?: return "nieczytelny APK"
        val own = pm.getPackageInfo(context.packageName, flags)
        if (new.packageName != context.packageName) return "inny pakiet ${new.packageName}"
        if (versionCode(new) <= versionCode(own)) return "wersja nie jest nowsza"
        val signers = signers(new)
        if (signers.isEmpty() || signers != signers(own)) return "inny podpis"
        return null
    }

    private fun versionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    private fun signers(info: PackageInfo): Set<String> {
        @Suppress("DEPRECATION")
        val list = (if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else null) ?: info.signatures
        return list.orEmpty().map { it.toCharsString() }.toSet()
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    // --- instalacja ---

    /** Przez Shizuku, z oznaczeniem Play: po aktualizacji TubeAUTO zostaje w Android Auto. */
    fun installWithShizuku(activity: Activity, release: Release, report: (String) -> Unit) {
        if (!stillThere(activity, release)) return
        AutoInstall.enable(activity, ApkProvider.updateUri(release.version), report)
    }

    /** Zwykła instalacja: potem trzeba raz użyć "Enable in Android Auto". */
    fun installPlain(activity: Activity, release: Release, report: (String) -> Unit) {
        if (!stillThere(activity, release)) return
        if (!activity.packageManager.canRequestPackageInstalls()) {
            report("Allow \"Install unknown apps\" for TubeAUTO, then come back and tap again.")
            activity.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
            )
            return
        }
        Dziennik.event("Aktualizacja: instalacja ${release.version} bez Shizuku")
        report("Tap \"Update\" in the installer. TubeAUTO closes during the update, then open it again.")
        try {
            activity.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(ApkProvider.updateUri(release.version), ApkProvider.MIME)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: Exception) {
            Dziennik.event("Aktualizacja: instalator: $e")
            report("No package installer found on this phone.")
        }
    }

    private fun stillThere(context: Context, release: Release): Boolean {
        if (file(context, release).length() == release.size) return true
        // System mógł wyczyścić pamięć podręczną
        state = State.Available(release, "The downloaded file is no longer on the phone. Download it again.")
        return false
    }

    // --- pliki ---

    private fun dir(context: Context) = File(context.cacheDir, "aktualizacja").apply { mkdirs() }

    private fun file(context: Context, release: Release) = file(context, release.version)

    fun file(context: Context, version: String) = File(dir(context), "TubeAUTO-$version.apk")

    /** Start aplikacji: usuwa przerwane pobierania i pliki wersji, które są już zainstalowane. */
    fun cleanUp(context: Context) {
        if (busy()) return
        dir(context).listFiles()?.forEach { f ->
            val version = f.name.removePrefix("TubeAUTO-").removeSuffix(".apk")
            if (!f.name.endsWith(".apk") || !isNewer(version, BuildConfig.VERSION_NAME)) f.delete()
        }
    }
}
