package dev.me.app.reminders

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.me.app.MainActivity
import dev.me.app.R
import dev.me.app.data.DailyEntryDao
import dev.me.app.data.SettingsRepository
import dev.me.app.data.countedDays
import dev.me.app.domain.ReminderMessage
import dev.me.app.domain.ReminderSlot
import dev.me.app.domain.ReminderTone
import dev.me.app.domain.currentStreak
import dev.me.app.domain.eveningMessage
import dev.me.app.domain.morningMessage
import dev.me.app.domain.nextReminderTime
import dev.me.app.domain.reminderVariant
import dev.me.app.domain.remindersAt
import dev.me.app.domain.streakAtStake
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Rappels du journal, façon Duolingo : le soir tant que la journée n'est pas complète (de plus en plus souvent à
 * l'approche de minuit), et le matin si la veille manque alors qu'une série 🔥 est en jeu.
 *
 * Une seule alarme exacte est posée à la fois : celle du prochain rappel. Quand elle sonne, [onAlarm] pose la
 * suivante, puis vérifie que le rappel a toujours lieu d'être avant de l'envoyer. Il n'y a jamais qu'une
 * notification à la fois : chaque rappel remplace le précédent, celui du matin compris (à deux, Android les
 * regrouperait sous un résumé qui ouvre l'app sans passer par Aujourd'hui). Elle s'efface seule à minuit, et dès
 * que le journal la rend inutile ([journalChanged]).
 */
class JournalReminders(
    private val context: Context,
    private val settings: SettingsRepository,
    private val entries: DailyEntryDao,
    private val scope: CoroutineScope,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(context)

    /** Une replanification à la fois : deux réglages modifiés coup sur coup ne s'écrasent pas dans le désordre. */
    private val lock = Mutex()

    /** Replanifie en arrière-plan (réglages modifiés, démarrage de l'app). */
    fun reschedule() {
        scope.launch { refresh() }
    }

    /** Le journal vient de changer : retire en arrière-plan les rappels affichés qui n'ont plus lieu d'être. */
    fun journalChanged() {
        scope.launch { dismissObsolete() }
    }

    /** Pose l'alarme du prochain rappel, ou retire tout si les rappels sont désactivés. */
    suspend fun refresh() = lock.withLock {
        val prefs = settings.prefs.first()
        if (!prefs.remindersEnabled) {
            cancelAlarm()
            notifications.cancel(NOTIFICATION_ID)
            return@withLock
        }
        createChannel()
        schedule(nextReminderTime(LocalDateTime.now(), prefs.eveningReminder, prefs.morningReminder))
        dismissObsolete()
    }

    /** L'alarme prévue à [time] a sonné : pose la suivante, puis envoie les rappels qui ont encore lieu d'être. */
    suspend fun onAlarm(time: LocalDateTime) = lock.withLock {
        val prefs = settings.prefs.first()
        if (!prefs.remindersEnabled) return@withLock
        val now = LocalDateTime.now()
        schedule(nextReminderTime(maxOf(now, time), prefs.eveningReminder, prefs.morningReminder))

        val today = now.toLocalDate().toEpochDay()
        // Une alarme arrivée après minuit parle d'une journée terminée.
        if (time.toLocalDate().toEpochDay() != today) return@withLock
        val counted = entries.getAll().countedDays()
        remindersAt(time, prefs.eveningReminder, prefs.morningReminder).forEach { slot ->
            when (slot) {
                is ReminderSlot.Evening -> if (today !in counted) {
                    post(Kind.Evening, eveningMessage(slot.tone, currentStreak(counted, today), reminderVariant(slot.day, slot.index)))
                }
                is ReminderSlot.Morning -> {
                    val stake = streakAtStake(counted, today)
                    if (stake > 0) post(Kind.Morning, morningMessage(stake, reminderVariant(slot.day, 0)))
                }
            }
        }
    }

    /**
     * Mode développeur : envoie tout de suite un exemple. Les appuis successifs parcourent les tons du soir, du plus
     * gentil au plus dramatique, puis le rappel du matin. Renvoie ce qui a été envoyé, pour l'afficher.
     */
    suspend fun sendTest(step: Int): String {
        createChannel()
        val today = LocalDate.now().toEpochDay()
        val counted = entries.getAll().countedDays()
        val tones = ReminderTone.entries
        val kind = step % (tones.size + 1)
        val variant = step / (tones.size + 1)
        val (sent, label) = if (kind < tones.size) {
            val tone = tones[kind]
            post(Kind.Evening, eveningMessage(tone, currentStreak(counted, today), variant)) to "Rappel du soir, ton ${tone.label}"
        } else {
            val stake = streakAtStake(counted, today).takeIf { it > 0 } ?: currentStreak(counted, today).coerceAtLeast(1)
            post(Kind.Morning, morningMessage(stake, variant)) to "Rappel du matin"
        }
        return if (sent) "$label envoyé" else "Notifications bloquées pour Me"
    }

    /** Les notifications de l'app, et de son canal de rappels, sont autorisées. */
    fun canNotify(): Boolean {
        if (!notifications.areNotificationsEnabled()) return false
        val channel = notifications.getNotificationChannel(CHANNEL_ID) ?: return true
        return channel.importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    /** Le canal existe dès l'activation, pour être réglable dans Android avant le premier rappel. */
    fun createChannel() {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName("Rappels du journal")
            .setDescription("Tant que l'humeur et la journée ne sont pas remplies")
            .build()
        notifications.createNotificationChannel(channel)
    }

    /** Retire le rappel affiché s'il n'a plus lieu d'être : aujourd'hui rempli (soir), hier rattrapé (matin). */
    private suspend fun dismissObsolete() {
        val shown = context.getSystemService(NotificationManager::class.java).activeNotifications
            .find { it.id == NOTIFICATION_ID && it.tag == null } ?: return
        val kind = shown.notification.extras.getString(EXTRA_KIND)
        val today = LocalDate.now().toEpochDay()
        val counted = entries.getAll().countedDays()
        val obsolete = when (kind) {
            Kind.Morning.name -> streakAtStake(counted, today) == 0
            else -> today in counted
        }
        if (obsolete) notifications.cancel(NOTIFICATION_ID)
    }

    /** Ce dont parle le rappel affiché : aujourd'hui (soir) ou hier (matin). */
    private enum class Kind { Evening, Morning }

    /** Envoie le rappel, à la place de celui qui est affiché ; false si les notifications sont bloquées. */
    @SuppressLint("MissingPermission") // vérifiée par canNotify()
    private fun post(kind: Kind, message: ReminderMessage): Boolean {
        if (!canNotify()) return false
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val now = LocalDateTime.now()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(NOTIFICATION_COLOR)
            .setContentTitle(message.title)
            .setContentText(message.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .addExtras(Bundle().apply { putString(EXTRA_KIND, kind.name) })
            // À minuit, la journée dont parle le rappel est passée : il s'efface tout seul.
            .setTimeoutAfter(Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toMillis())
            .build()
        notifications.notify(NOTIFICATION_ID, notification)
        return true
    }

    private fun schedule(time: LocalDateTime) {
        val at = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = PendingIntent.getBroadcast(
            context,
            0,
            alarmIntent()
                .putExtra(ReminderReceiver.EXTRA_DAY, time.toLocalDate().toEpochDay())
                .putExtra(ReminderReceiver.EXTRA_MINUTE, time.hour * 60 + time.minute),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // USE_EXACT_ALARM (Android 13+) est accordée d'office ; repli sur une alarme approximative si elle manque.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    private fun cancelAlarm() {
        val intent = PendingIntent.getBroadcast(context, 0, alarmIntent(), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            ?: return
        alarms.cancel(intent)
        intent.cancel()
    }

    private fun alarmIntent() = Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_REMIND)

    companion object {
        const val CHANNEL_ID = "journal_reminders"

        /** Un seul rappel affiché à la fois : chacun remplace le précédent. */
        private const val NOTIFICATION_ID = 1
        private const val EXTRA_KIND = "dev.me.app.reminder_kind"

        /** Vert de l'app (`Duo.Green`), pour l'icône de la notification. */
        private const val NOTIFICATION_COLOR = 0xFF58CC02.toInt()
    }
}

/** Nom du ton dans le message du bouton Tester. */
private val ReminderTone.label: String
    get() = when (this) {
        ReminderTone.Friendly -> "amical"
        ReminderTone.Insistent -> "insistant"
        ReminderTone.PassiveAggressive -> "passif-agressif"
        ReminderTone.Dramatic -> "dramatique"
    }
