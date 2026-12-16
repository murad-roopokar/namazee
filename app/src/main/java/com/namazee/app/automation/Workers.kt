package com.namazee.app.automation

import android.content.Context
import androidx.work.*
import com.namazee.app.data.Prefs
import com.namazee.app.data.Repo
import java.util.concurrent.TimeUnit

/** Periodic schedule download. Failures keep the cached schedule. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val p = Prefs(applicationContext)
        if (p.setupDone && p.countryId > 0) Repo(applicationContext).syncCentral()
        Engine.sync(applicationContext)
        return Result.success()
    }
}

/** Safety net: re-evaluates state every ~30 min in case an OEM battery manager dropped the exact alarm. */
class GuardWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result { Engine.sync(applicationContext); return Result.success() }
}

object Work {
    fun schedule(ctx: Context) {
        val wm = WorkManager.getInstance(ctx)
        wm.enqueueUniquePeriodicWork(
            "sync", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        )
        wm.enqueueUniquePeriodicWork(
            "guard", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<GuardWorker>(30, TimeUnit.MINUTES).build()
        )
    }
}
