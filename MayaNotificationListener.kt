package com.maya.assistant

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MayaNotificationListener : NotificationListenerService() {

    companion object {
        val recentAlerts = mutableListOf<String>()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (!pkg.contains("whatsapp") && !pkg.contains("messaging")) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getString("android.title") ?: "Unknown"
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        // OTP / Code privacy filter
        val lower = text.lowercase()
        val containsOtp = lower.contains("otp") || lower.contains("verification code") || Regex("\\b\\d{4,6}\\b").containsMatchIn(lower)
        val safeSummary = if (containsOtp) {
            "$title se ek OTP/code aaya hai (privacy ke liye hide kiya gaya)."
        } else {
            "$title: $text"
        }

        if (recentAlerts.size > 20) recentAlerts.removeAt(recentAlerts.lastIndex)
        recentAlerts.add(0, safeSummary)
    }
}
