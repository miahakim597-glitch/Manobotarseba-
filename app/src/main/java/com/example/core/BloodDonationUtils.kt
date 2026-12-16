package com.example.core

import com.example.data.model.BloodDonor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DonorBadgeInfo(
    val titleBn: String,
    val titleEn: String,
    val tier: Int // 0 = New, 1 = Active, 2 = Dedicated, 3 = Gold, 4 = Platinum
)

data class BloodEligibilityStatus(
    val isReadyByCalendar: Boolean,
    val isActuallyReady: Boolean,
    val daysSinceLastDonation: Int?,
    val daysRemaining: Int,
    val nextEligibleDate: String,
    val progress: Float,
    val badge: DonorBadgeInfo
)

object BloodDonationUtils {
    private const val COOLDOWN_DAYS = 90

    fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '০' -> sb.append('0')
                '১' -> sb.append('1')
                '২' -> sb.append('2')
                '৩' -> sb.append('3')
                '৪' -> sb.append('4')
                '৫' -> sb.append('5')
                '৬' -> sb.append('6')
                '৭' -> sb.append('7')
                '৮' -> sb.append('8')
                '৯' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    fun parseFlexibleDate(raw: String): Date? {
        val clean = normalizeDigits(raw)
        if (clean.isBlank()) return null
        val patterns = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd", "d-M-yyyy", "d/M/yyyy")
        for (pattern in patterns) {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val parsed = runCatching { sdf.parse(clean) }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun startOfDayMillis(date: Date): Long {
        val cal = Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun donorBadge(donationCount: Long): DonorBadgeInfo = when {
        donationCount >= 10L -> DonorBadgeInfo(
            titleBn = "প্লাটিনাম জীবনরক্ষক ($donationCount বার)",
            titleEn = "Platinum Lifesaver (${donationCount}x)",
            tier = 4
        )
        donationCount >= 5L -> DonorBadgeInfo(
            titleBn = "স্বর্ণপদক রক্তদাতা ($donationCount বার)",
            titleEn = "Gold Blood Donor (${donationCount}x)",
            tier = 3
        )
        donationCount >= 3L -> DonorBadgeInfo(
            titleBn = "নিবেদিত রক্তদাতা ($donationCount বার)",
            titleEn = "Dedicated Donor (${donationCount}x)",
            tier = 2
        )
        donationCount >= 1L -> DonorBadgeInfo(
            titleBn = "সাহসী রক্তদাতা ($donationCount বার)",
            titleEn = "Active Donor (${donationCount}x)",
            tier = 1
        )
        else -> DonorBadgeInfo(
            titleBn = "নবীন রক্তদাতা",
            titleEn = "New Blood Donor",
            tier = 0
        )
    }

    fun evaluateEligibility(donor: BloodDonor): BloodEligibilityStatus {
        val badge = donorBadge(donor.donationCount)
        val lastDate = parseFlexibleDate(donor.lastDonation)
        if (lastDate == null) {
            val ready = donor.availability == "available"
            return BloodEligibilityStatus(
                isReadyByCalendar = true,
                isActuallyReady = ready,
                daysSinceLastDonation = null,
                daysRemaining = 0,
                nextEligibleDate = "",
                progress = 1f,
                badge = badge
            )
        }

        val todayStart = startOfDayMillis(Date())
        val lastStart = startOfDayMillis(lastDate)
        val diffDays = TimeUnit.MILLISECONDS.toDays(todayStart - lastStart).toInt().coerceAtLeast(0)
        val remaining = (COOLDOWN_DAYS - diffDays).coerceAtLeast(0)
        val readyByCal = remaining == 0

        val nextDateStr = if (remaining > 0) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = lastStart
                add(Calendar.DAY_OF_YEAR, COOLDOWN_DAYS)
            }
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        } else {
            ""
        }

        val progress = (diffDays.toFloat() / COOLDOWN_DAYS.toFloat()).coerceIn(0f, 1f)
        return BloodEligibilityStatus(
            isReadyByCalendar = readyByCal,
            isActuallyReady = readyByCal && donor.availability == "available",
            daysSinceLastDonation = diffDays,
            daysRemaining = remaining,
            nextEligibleDate = nextDateStr,
            progress = progress,
            badge = badge
        )
    }
}
