package app.getslots

import android.app.Application
import app.getslots.data.SlotsDatabase
import app.getslots.data.SlotsRepository

class SlotsApplication : Application() {
    val repositorio: SlotsRepository by lazy { SlotsRepository(SlotsDatabase.crear(this).dao()) }
}
