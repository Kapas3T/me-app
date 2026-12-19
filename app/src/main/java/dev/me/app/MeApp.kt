package dev.me.app

import android.app.Application
import dev.me.app.data.AppDatabase
import dev.me.app.data.JournalPhotos
import dev.me.app.data.PointsEstimator
import dev.me.app.data.SettingsRepository

class MeApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val pointsEstimator: PointsEstimator by lazy { PointsEstimator(settings) }
    val journalPhotos: JournalPhotos by lazy { JournalPhotos(this) }
}
