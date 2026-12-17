package nl.vanvrouwerff.iptv

import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val PROJECT = "moustafamagdi/LumaFold"
private const val AUTO = "auto"
private const val ASK = "ask"
private val busy = AtomicBoolean()
private val client by lazy {
    OkHttpClient.Builder().followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.MINUTES).build()
}
internal data class Update(val code: Int, val name: String, val bytes: Long, val digest: String)

@Synchronized
internal fun fetchRelease(context: Context): Update? {
    val release = latest()
    val code = release?.code ?: 0
    context.getSharedPreferences("updates", 0).edit()
        .putLong("last", System.currentTimeMillis()).putInt("available", code).apply()
    ReleaseWorker.record(context, code)
    return release
}

private fun latest(): Update? {
    val request = Request.Builder().url("https://api.github.com/repos/$PROJECT/releases/latest").build()
    val json = client.newCall(request).execute().use {
        check(it.isSuccessful)
        JSONObject(requireNotNull(it.body).string())
    }
    val code = UpdatePolicy.code(json.getString("tag_name"))
    if (code <= BuildConfig.VERSION_CODE) return null
    val assets = json.getJSONArray("assets")
    val files = (0 until assets.length()).map { assets.getJSONObject(it) }.associateBy { it.getString("name") }
    val name = UpdatePolicy.asset(Build.SUPPORTED_ABIS.toList(), files.keys)
    val file = files.getValue(name)
    val size = file.getLong("size")
    val digest = file.getString("digest")
    require(size in 1..300_000_000L && Regex("sha256:[a-f0-9]{64}").matches(digest))
    return Update(code, name, size, digest)
}

@Suppress("DEPRECATION")
private suspend fun Context.download(update: Update, target: File, progress: (Int) -> Unit) {
    val url = "https://github.com/$PROJECT/releases/download/v0.1.0-alpha.${update.code}/${update.name}"
    val hash = MessageDigest.getInstance("SHA-256")
    client.newCall(Request.Builder().url(url).build()).execute().use { response ->
        check(response.isSuccessful)
        val input = requireNotNull(response.body).byteStream()
        target.outputStream().buffered().use { out ->
            val buffer = ByteArray(65536)
            var size = 0L
            var lastPercent = -1
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                size += count
                check(size <= update.bytes)
                hash.update(buffer, 0, count)
                out.write(buffer, 0, count)
                val percent = (100 * size / update.bytes).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    progress(percent)
                }
            }
            check(size == update.bytes)
        }
    }
    check("sha256:" + hash.digest().joinToString("") { "%02x".format(it) } == update.digest)
    val flags = PackageManager.GET_SIGNING_CERTIFICATES
    val old = packageManager.getPackageInfo(packageName, flags)
    val apk = requireNotNull(packageManager.getPackageArchiveInfo(target.path, flags))
    val signers = requireNotNull(old.signingInfo).apkContentsSigners.toSet()
    UpdatePolicy.validate(apk.longVersionCode, update.code, old.longVersionCode,
        apk.packageName == packageName, signers.isNotEmpty() &&
            signers == requireNotNull(apk.signingInfo).apkContentsSigners.toSet())
}

private fun Context.install(file: File, automatic: Boolean) {
    val installer = packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
    params.setAppPackageName(packageName)
    if (Build.VERSION.SDK_INT >= 31 && automatic) {
        params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    }
    val id = installer.createSession(params)
    try {
        installer.openSession(id).use { session ->
            session.openWrite("base.apk", 0, file.length()).use { out ->
                file.inputStream().use { it.copyTo(out, 65536) }
                session.fsync(out)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val callback = PendingIntent.getBroadcast(this, id,
                Intent(this, UpdateResult::class.java).setAction("$packageName.UPDATE.$id"), flags)
            session.commit(callback.intentSender)
        }
    } catch (e: Exception) {
        runCatching { installer.abandonSession(id) }
        throw e
    }
}

class UpdateResult : BroadcastReceiver() {
    companion object { internal var host = WeakReference<ComponentActivity>(null) }

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_SUCCESS) return
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val activity = host.get()
            val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            if (activity != null && activity.lifecycle.currentState == Lifecycle.State.RESUMED &&
                confirm != null && runCatching { activity.startActivity(confirm) }.isSuccess) return
            val id = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
            runCatching { context.packageManager.packageInstaller.abandonSession(id) }
        }
        Toast.makeText(context, "Update not installed. Select Update to try again.", Toast.LENGTH_LONG).show()
    }
}

class AppUpdates(private val screen: ComponentActivity) {
    private val prefs = screen.getSharedPreferences("updates", 0)
    private var awaitingPermission = false
    private var explicitDownload = false
    private val mode get() = if (prefs.getString("mode", ASK) == AUTO) AUTO else ASK
    private fun visible() = screen.lifecycle.currentState == Lifecycle.State.RESUMED
    private fun message(text: String) = Toast.makeText(screen, text, Toast.LENGTH_LONG).show()

    fun resume() {
        UpdateResult.host = WeakReference(screen)
        val retry = awaitingPermission
        awaitingPermission = false
        val pending = UpdatePolicy.unseen(prefs.getInt("available", 0), BuildConfig.VERSION_CODE, prefs.getInt("seen", 0))
        if (screen.intent.action == ReleaseWorker.OPEN_UPDATE) {
            screen.intent.action = null
            checkNow(true, review = true)
        } else if (retry) {
            if (screen.packageManager.canRequestPackageInstalls()) checkNow(true, explicitDownload)
            else message("Install permission was not granted.")
        } else if (Build.VERSION.SDK_INT >= 33 && screen.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("asked", false)) {
            prefs.edit().putBoolean("asked", true).apply()
            screen.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 2601)
        } else if (pending || UpdatePolicy.due(System.currentTimeMillis(), prefs.getLong("last", 0))) {
            checkNow(false)
        }
    }

    fun settings(optionsOnly: Boolean = false) {
        if (!optionsOnly && ReleaseWorker.available.value) {
            checkNow(true, review = true)
            return
        }
        val modes = listOf(ASK, AUTO)
        val names = arrayOf("Notify me before downloading", "Auto-update on unmetered networks")
        AlertDialog.Builder(screen).setTitle("Update  ·  ${BuildConfig.VERSION_NAME}")
            .setSingleChoiceItems(names, modes.indexOf(mode)) { dialog, index ->
                prefs.edit().putString("mode", modes[index]).apply()
                dialog.dismiss()
                if (index == 1) {
                    if (!screen.packageManager.canRequestPackageInstalls()) permission()
                    else checkNow(true)
                }
            }.setPositiveButton("Check now") { _, _ -> checkNow(true) }
            .setNegativeButton("Close", null).show()
    }

    private fun permission(approved: Boolean = false) {
        explicitDownload = approved
        AlertDialog.Builder(screen).setTitle("Allow LumaFold updates")
            .setMessage("Allow installs from LumaFold in Android settings, then return here. Android may still ask you to confirm an update. Installing will close the app.")
            .setPositiveButton("Open settings") { _, _ ->
                awaitingPermission = true
                runCatching {
                    screen.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${screen.packageName}")))
                }.onFailure {
                    awaitingPermission = false
                    message("Open Android Settings → Install unknown apps → LumaFold.")
                }
            }.setNegativeButton("Later", null).show()
    }

    private fun checkNow(manual: Boolean, approved: Boolean = false, review: Boolean = false) {
        if (!busy.compareAndSet(false, true)) {
            if (manual) message("Update check or download already running")
            return
        }
        if (manual) message("Checking GitHub for updates…")
        screen.lifecycleScope.launch {
            try {
                val update = withContext(Dispatchers.IO) { fetchRelease(screen.applicationContext) }
                if (!visible()) return@launch
                if (update == null) {
                    if (manual) message("LumaFold is up to date")
                    return@launch
                }
                prefs.edit().putInt("seen", update.code).apply()
                val auto = !review && mode == AUTO && !screen.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered
                if (auto || approved) {
                    if (screen.packageManager.canRequestPackageInstalls()) applyUpdate(update, auto)
                    else permission()
                } else {
                    AlertDialog.Builder(screen).setTitle("LumaFold Alpha ${update.code} available")
                        .setMessage("${update.name}  ·  ${(update.bytes + 999999) / 1000000} MB from GitHub\nInstalling will close LumaFold.")
                        .setPositiveButton("Update") { _, _ ->
                            if (screen.packageManager.canRequestPackageInstalls()) checkNow(true, true)
                            else permission(true)
                        }.setNeutralButton("Options") { _, _ -> settings(true) }
                        .setNegativeButton("Later", null).show()
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                if (manual) message("Could not check GitHub. Try again later.")
            } finally { busy.set(false) }
        }
    }

    private suspend fun applyUpdate(update: Update, auto: Boolean) {
        val file = File(screen.cacheDir, "lumafold-update.apk")
        val job = currentCoroutineContext().job
        val dialog = AlertDialog.Builder(screen).setTitle("LumaFold Alpha ${update.code}")
            .setMessage("Downloading ${update.name}…")
            .setNegativeButton("Cancel") { _, _ -> job.cancel() }
            .setOnCancelListener { job.cancel() }.show()
        try {
            withContext(Dispatchers.IO) {
                screen.download(update, file) { percent ->
                    screen.runOnUiThread {
                        if (dialog.isShowing) dialog.setMessage(
                            if (percent < 100) "Downloading ${update.name}  ·  $percent%"
                            else "Checking file and signing certificate…"
                        )
                    }
                }
            }
            if (!visible() || (auto && mode != AUTO)) {
                prefs.edit().remove("last").apply()
                return
            }
            dialog.setCancelable(false)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).isEnabled = false
            dialog.setMessage("Installing… LumaFold will close.")
            withContext(Dispatchers.IO) { screen.install(file, auto) }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { message("Update failed. Check network, storage or APK signature.") }
        finally {
            dialog.dismiss()
            file.delete()
        }
    }
}
