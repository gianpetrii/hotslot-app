package app.getslots

import android.app.Application
import android.content.Context
import app.getslots.licencia.CuentaFirebase
import app.getslots.licencia.RepositorioLicencia
import app.getslots.licencia.SinCuenta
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

    val cuenta: CuentaFirebase? by lazy { CuentaFirebase.crearSiHay(this) }

    val licencia: RepositorioLicencia by lazy { RepositorioLicencia(this, cuenta ?: SinCuenta) }

    override fun onCreate() {
        super.onCreate()
        RevalidarWorker.programar(this)
    }

    val repositorio: SlotsRepository by lazy {
        val db = SlotsDatabase.crear(this)
        SlotsRepository(
            db.dao(), db,
            getSharedPreferences("slots", Context.MODE_PRIVATE),
            java.io.File(filesDir, "adjuntos"),
        ) { scope.launch { runCatching { SlotsWidget().updateAll(this@SlotsApplication) } } }
    }
}
