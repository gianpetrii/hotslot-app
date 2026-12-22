package app.getslots.licencia

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.getslots.SlotsApplication
import java.util.concurrent.TimeUnit

/** Una vez por día mira si pasaron 7 días desde la última verificación y, si sí, revalida. */
class RevalidarWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        (applicationContext as SlotsApplication).licencia.revisarSiHaceFalta()
        return Result.success()
    }

    companion object {
        fun programar(context: Context) {
            val pedido = PeriodicWorkRequestBuilder<RevalidarWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("revalidar-licencia", ExistingPeriodicWorkPolicy.KEEP, pedido)
        }
    }
}
