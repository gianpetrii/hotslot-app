package app.getslots

import android.app.Application
import android.content.Context
import app.getslots.licencia.RepositorioLicencia
import app.getslots.licencia.RevalidarWorker
import app.getslots.data.SlotsDatabase
import app.getslots.data.SlotsRepository
import app.getslots.widget.SlotsWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SlotsApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val licencia: RepositorioLicencia by lazy { RepositorioLicencia(this) }

    override fun onCreate() {
        super.onCreate()
        RevalidarWorker.programar(this)
    }

    val repositorio: SlotsRepository by lazy {
        SlotsRepository(
            SlotsDatabase.crear(this).dao(),
            getSharedPreferences("slots", Context.MODE_PRIVATE),
        ) { scope.launch { runCatching { SlotsWidget().updateAll(this@SlotsApplication) } } }
    }
}
