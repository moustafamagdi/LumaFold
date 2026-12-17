package nl.vanvrouwerff.iptv

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.Keep
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** Background work only fetches public release metadata. Installation stays in the foreground. */
@Keep
class ReleaseWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val context = applicationContext
            val prefs = context.getSharedPreferences("updates", 0)
            val code = fetchRelease(context)?.code ?: 0
            if (UpdatePolicy.unseen(code, BuildConfig.VERSION_CODE, prefs.getInt("notified", 0)) &&
                code > prefs.getInt("seen", 0) && notifyUser(context, code)) {
                prefs.edit().putInt("notified", code).apply()
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.success()
        }
    }

    private fun notifyUser(context: Context, code: Int): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
        if (manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_UPDATE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val open = PendingIntent.getActivity(context, ID, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        manager.notify(ID, Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("LumaFold Alpha $code is available")
            .setContentText("Tap to review the update.")
            .setContentIntent(open).setOnlyAlertOnce(true).setAutoCancel(true).build())
        return true
    }

    companion object {
        const val OPEN_UPDATE = "org.lumafold.family.OPEN_UPDATE"
        private const val CHANNEL = "release-checks"
        private const val ID = 2601
        val available = MutableStateFlow(false)

        fun record(context: Context, code: Int) {
            available.value = code > BuildConfig.VERSION_CODE
            if (!available.value) context.getSystemService(NotificationManager::class.java).cancel(ID)
        }

        fun schedule(context: Context) {
            val prefs = context.getSharedPreferences("updates", 0)
            record(context, prefs.getInt("available", 0))
            val hours = UpdatePolicy.INTERVAL_HOURS
            val work = PeriodicWorkRequestBuilder<ReleaseWorker>(hours, TimeUnit.HOURS)
                .setInitialDelay(hours, TimeUnit.HOURS)
                .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.KEEP, work)
        }
    }
}
