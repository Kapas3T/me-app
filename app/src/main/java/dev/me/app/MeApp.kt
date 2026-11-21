package dev.me.app

import android.app.Application
import dev.me.app.data.AppDatabase

class MeApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
}
