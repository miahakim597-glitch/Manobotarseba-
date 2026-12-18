package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object AppNotificationHelper {
    private const val CHANNEL_ID = "manobotar_seba_alerts"
    private const val CHANNEL_NAME = "মানবতার সেবা বিজ্ঞপ্তি"
    private const val CHANNEL_DESC = "নতুন নোটিশ, রক্তের অনুরোধ, কার্যক্রম, বার্তা ও পেমেন্ট আপডেট"

    private const val PREFS_NAME = "manobotar_seba_notif_prefs"
    private const val KEY_ENABLED = "notifications_enabled"
    private const val KEY_PROMPTED = "notification_permission_prompted"
    private const val KEY_DELIVERED_IDS = "delivered_notification_ids"
    private const val KEY_DISMISSED_PREFIX = "dismissed_notification_ids_"
    private const val KEY_LAST_TRAY_RESET_MS = "last_tray_reset_ms"

    private val _dismissedVersion = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val dismissedVersion: kotlinx.coroutines.flow.StateFlow<Long> = _dismissedVersion

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasSystemPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isEnabledInApp(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ENABLED, true)
    }

    fun setEnabledInApp(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun wasPermissionPrompted(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PROMPTED, false)
    }

    fun markPermissionPrompted(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PROMPTED, true)
            .apply()
    }

    fun isAlreadyDelivered(context: Context, notificationId: String): Boolean {
        val set = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_DELIVERED_IDS, emptySet())
            ?: emptySet()
        return set.contains(notificationId)
    }

    fun markDelivered(context: Context, notificationIds: Collection<String>) {
        if (notificationIds.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getStringSet(KEY_DELIVERED_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        existing.addAll(notificationIds)
        val bounded = if (existing.size > 300) existing.toList().takeLast(300).toSet() else existing
        prefs.edit().putStringSet(KEY_DELIVERED_IDS, bounded).apply()
    }

    fun getDismissedIds(context: Context, userKey: String): Set<String> {
        val key = KEY_DISMISSED_PREFIX + userKey.ifBlank { "guest" }
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(key, emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun dismissNotifications(context: Context, userKey: String, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val key = KEY_DISMISSED_PREFIX + userKey.ifBlank { "guest" }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        existing.addAll(ids)
        val bounded = if (existing.size > 500) existing.toList().takeLast(500).toSet() else existing
        prefs.edit().putStringSet(key, bounded).apply()
        _dismissedVersion.value = System.currentTimeMillis()
    }

    @SuppressLint("MissingPermission")
    fun showSystemNotification(
        context: Context,
        notificationId: String,
        title: String,
        body: String
    ) {
        if (!isEnabledInApp(context) || !hasSystemPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
        }.getOrNull()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        NotificationManagerCompat.from(context).notify(notificationId.hashCode(), builder.build())
        markDelivered(context, listOf(notificationId))
    }

    fun syncDayAndClearTrayIfMidnightPassed(context: Context) {
        val now = System.currentTimeMillis()
        val todayKey = NotificationRetention.currentDayKey(now)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastDay = prefs.getString("last_active_notif_day", "").orEmpty()
        val lastResetMs = prefs.getLong(KEY_LAST_TRAY_RESET_MS, 0L)
        val over24Hours = lastResetMs > 0L && (now - lastResetMs) >= 24L * 60L * 60L * 1000L
        if (lastDay != todayKey || over24Hours) {
            runCatching { NotificationManagerCompat.from(context).cancelAll() }
            prefs.edit()
                .putString("last_active_notif_day", todayKey)
                .putLong(KEY_LAST_TRAY_RESET_MS, now)
                .remove(KEY_DELIVERED_IDS)
                .apply()
        } else if (lastResetMs == 0L) {
            prefs.edit().putLong(KEY_LAST_TRAY_RESET_MS, now).apply()
        }
    }
}

object NotificationRetention {
    const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun currentDayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
        return fmt.format(java.util.Date(nowMillis))
    }

    fun startOfTodayMidnightMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun millisUntilNextMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
        val nextMidnight = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(java.util.Calendar.DAY_OF_YEAR, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 1)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        return (nextMidnight - nowMillis).coerceAtLeast(1000L)
    }

    /**
     * Returns true if the notification is within its active 24-hour alert window.
     * After 24 hours, it is removed from active tray/badge alerts while staying in history.
     */
    fun isWithin24Hours(notif: com.example.data.model.AppNotification, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val createdMillis = notif.createdAt?.toDate()?.time ?: return true
        return (nowMillis - createdMillis) < ONE_DAY_MILLIS
    }

    fun isActiveToday(notif: com.example.data.model.AppNotification, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isWithin24Hours(notif, nowMillis)
    }
}

