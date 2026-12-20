package dev.me.app

import android.app.Application
import android.util.Log
import dev.me.app.data.AppDatabase
import dev.me.app.data.JournalPhotos
import dev.me.app.data.PointsEstimator
import dev.me.app.data.SettingsRepository
import dev.me.app.reminders.JournalReminders
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MeApp : Application() {
    /** Travail de fond qui ne dépend d'aucun écran (rappels) ; une erreur est journalisée sans faire tomber l'app. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, e -> Log.e("MeApp", "Tâche de fond", e) })

    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val pointsEstimator: PointsEstimator by lazy { PointsEstimator(settings) }
    val journalPhotos: JournalPhotos by lazy { JournalPhotos(this) }
    val reminders: JournalReminders by lazy { JournalReminders(this, settings, database.dailyEntryDao(), scope) }

    override fun onCreate() {
        super.onCreate()
        // Un arrêt forcé efface les alarmes : chaque démarrage repose celle du prochain rappel.
        reminders.reschedule()
    }
}
