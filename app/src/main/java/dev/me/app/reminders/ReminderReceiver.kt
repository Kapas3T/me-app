package dev.me.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.me.app.MeApp
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Reçoit l'alarme du prochain rappel ([ACTION_REMIND]) et les événements qui effacent ou décalent les alarmes :
 * redémarrage, mise à jour de l'app, changement d'heure ou de fuseau, autorisation des alarmes exactes.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as MeApp
        val pending = goAsync()
        app.scope.launch {
            try {
                val day = intent.getLongExtra(EXTRA_DAY, Long.MIN_VALUE)
                val minute = intent.getIntExtra(EXTRA_MINUTE, -1)
                if (intent.action == ACTION_REMIND && day != Long.MIN_VALUE && minute >= 0) {
                    app.reminders.onAlarm(LocalDate.ofEpochDay(day).atStartOfDay().plusMinutes(minute.toLong()))
                } else {
                    app.reminders.refresh()
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "dev.me.app.action.REMIND"
        const val EXTRA_DAY = "day"
        const val EXTRA_MINUTE = "minute"
    }
}
