package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class MemberStatusKind {
    ACTIVE,
    EXPIRING,
    EXPIRED,
}

data class MemberStatusInfo(
    val kind: MemberStatusKind,
    val label: String,
    val daysLeft: Int,
)

object FormatUtils {
    private val istZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val indianLocale: Locale = Locale("en", "IN")

    private fun ymdFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = istZone
            isLenient = false
        }

    private fun displayDateFormat(): SimpleDateFormat =
        SimpleDateFormat("d MMM yyyy", indianLocale).apply { timeZone = istZone }

    private fun shortMonthFormat(): SimpleDateFormat =
        SimpleDateFormat("MMM", indianLocale).apply { timeZone = istZone }

    private fun timeFormat(): SimpleDateFormat =
        SimpleDateFormat("h:mm a", indianLocale).apply { timeZone = istZone }

    private fun dateTimeFormat(): SimpleDateFormat =
        SimpleDateFormat("d MMM, h:mm a", indianLocale).apply { timeZone = istZone }

    fun todayIst(): String = ymdFormat().format(Date())

    fun isValidYmd(ymd: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(ymd)) return false
        return runCatching { ymdFormat().parse(ymd) != null }.getOrDefault(false)
    }

    fun ymdToUtcMillis(ymd: String): Long? {
        if (!isValidYmd(ymd)) return null
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        return runCatching { fmt.parse(ymd)?.time }.getOrNull()
    }

    fun utcMillisToYmd(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(millis))
    }

    fun currentYearIst(): Int {
        val cal = Calendar.getInstance(istZone)
        return cal.get(Calendar.YEAR)
    }

    fun addDaysYmd(ymd: String, days: Int): String {
        val date = runCatching { ymdFormat().parse(ymd) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance(istZone).apply {
            time = date
            add(Calendar.DAY_OF_MONTH, days)
        }
        return ymdFormat().format(cal.time)
    }

    fun monthKeyFromYmd(ymd: String): String =
        if (ymd.length >= 7) ymd.substring(0, 7) else todayIst().substring(0, 7)

    fun lastNMonthKeys(count: Int = 6): List<Pair<String, String>> {
        val cal = Calendar.getInstance(istZone).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -(count - 1))
        }
        val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = istZone }
        val labelFmt = shortMonthFormat()
        return List(count) {
            val pair = keyFmt.format(cal.time) to labelFmt.format(cal.time)
            cal.add(Calendar.MONTH, 1)
            pair
        }
    }

    fun daysBetween(fromYmd: String, toYmd: String): Int {
        val from = runCatching { ymdFormat().parse(fromYmd) }.getOrNull() ?: return 0
        val to = runCatching { ymdFormat().parse(toYmd) }.getOrNull() ?: return 0
        val fromCal = Calendar.getInstance(istZone).apply {
            time = from
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val toCal = Calendar.getInstance(istZone).apply {
            time = to
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = toCal.timeInMillis - fromCal.timeInMillis
        return kotlin.math.round(diffMs.toDouble() / 86_400_000.0).toInt()
    }

    fun getMemberStatus(expiryDate: String, today: String = todayIst()): MemberStatusInfo {
        val daysLeft = daysBetween(today, expiryDate)
        return when {
            daysLeft < 0 -> MemberStatusInfo(
                kind = MemberStatusKind.EXPIRED,
                label = if (daysLeft == -1) "Expired 1d ago" else "Expired ${abs(daysLeft)}d ago",
                daysLeft = daysLeft,
            )
            daysLeft == 0 -> MemberStatusInfo(
                kind = MemberStatusKind.EXPIRING,
                label = "Expires today",
                daysLeft = 0,
            )
            daysLeft <= 7 -> MemberStatusInfo(
                kind = MemberStatusKind.EXPIRING,
                label = if (daysLeft == 1) "1 day left" else "$daysLeft days left",
                daysLeft = daysLeft,
            )
            else -> MemberStatusInfo(
                kind = MemberStatusKind.ACTIVE,
                label = "Active",
                daysLeft = daysLeft,
            )
        }
    }

    fun formatInr(amount: Int): String {
        val nf = NumberFormat.getCurrencyInstance(indianLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return nf.format(amount)
    }

    fun formatDateIst(ymd: String): String {
        val parsed = runCatching { ymdFormat().parse(ymd) }.getOrNull() ?: return ymd
        return displayDateFormat().format(parsed)
    }

    fun formatTimeIst(timeMs: Long): String = timeFormat().format(Date(timeMs))

    fun formatDateTimeIst(timeMs: Long): String = dateTimeFormat().format(Date(timeMs))

    fun normalizePhoneDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun formatPhoneDisplay(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        val local = when {
            digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
            digits.length > 10 -> digits.takeLast(10)
            else -> digits
        }
        return if (local.length == 10) {
            "+91 ${local.substring(0, 5)} ${local.substring(5)}"
        } else {
            raw
        }
    }

    fun getInitials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.US)
        }
    }

    fun renderTemplate(
        templateBody: String,
        memberName: String,
        gymName: String,
        planName: String,
        expiryDate: String,
        amountInr: Int? = null,
        receiptNo: String? = null,
    ): String {
        var result = templateBody
            .replace("{{name}}", memberName)
            .replace("{{member_name}}", memberName)
            .replace("{{gym}}", gymName)
            .replace("{{gym_name}}", gymName)
            .replace("{{plan}}", planName)
            .replace("{{expiry}}", formatDateIst(expiryDate))
            .replace("{{expiry_date}}", formatDateIst(expiryDate))
        if (amountInr != null) {
            result = result.replace("{{amount}}", formatInr(amountInr))
        }
        if (receiptNo != null) {
            result = result.replace("{{receipt}}", receiptNo)
        }
        return result
    }
}
