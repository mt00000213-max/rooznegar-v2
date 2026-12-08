package com.rooznegar.app.calendar

import java.util.Calendar

data class CalendarDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    fun toKey(): String = "%04d-%02d-%02d".format(year, month, day)

    companion object {
        fun fromKey(key: String): CalendarDate? {
            val parts = key.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return CalendarDate(y, m, d)
        }
    }
}

data class TripleDateInfo(
    val jalali: CalendarDate,
    val gregorian: CalendarDate,
    val hijri: CalendarDate,
    val dayOfWeekIndex: Int // 0 = Shanbeh (Saturday) ... 6 = Jomeh (Friday)
)

object TripleCalendar {
    private val breaks = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
        1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    val jalaliMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    val gregorianMonths = listOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    val hijriMonths = listOf(
        "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی",
        "جمادی‌الاول", "جمادی‌الثانی", "رجب", "شعبان",
        "رمضان", "شوال", "ذیقعده", "ذیحجه"
    )

    val weekDaysShort = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
    val weekDaysFull = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
    )

    fun toPersianDigits(input: Any): String {
        val str = input.toString()
        val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder()
        for (ch in str) {
            if (ch in '0'..'9') sb.append(persian[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun jalCal(jy: Int): Triple<Int, Int, Int> {
        val gy = jy + 621
        var leapJ = -14
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + ((jump % 33) / 4)
            jp = jm
        }
        var n = jy - jp
        leapJ += (n / 33) * 8 + (((n % 33) + 3) / 4)
        if ((jump % 33) == 4 && (jump - n) == 4) {
            leapJ += 1
        }
        val leapG = (gy / 4) - (((gy / 100) + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG
        if ((jump - n) < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return Triple(leap, gy, march)
    }

    fun todayJalali(): CalendarDate {
        val cal = Calendar.getInstance()
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun isJalaliLeapYear(year: Int): Boolean = jalCal(year).first == 0

    fun jalaliMonthLength(year: Int, month: Int): Int {
        return when {
            month <= 6 -> 31
            month <= 11 -> 30
            isJalaliLeapYear(year) -> 30
            else -> 29
        }
    }

    fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
        val (_, gy, march) = jalCal(jy)
        return gregorianToJdn(gy, 3, march) + (jm - 1) * 31 - (jm / 7) * (jm - 7) + jd - 1
    }

    fun jdnToJalali(jdn: Int): CalendarDate {
        val gy = jdnToGregorian(jdn).year
        var jy = gy - 621
        val (_, _, march) = jalCal(jy)
        val jdn1f = gregorianToJdn(gy, 3, march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + k / 31
                val jd = (k % 31) + 1
                return CalendarDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            k += 179
            if (isJalaliLeapYear(jy)) k += 1
        }
        val jm = 7 + k / 30
        val jd = (k % 30) + 1
        return CalendarDate(jy, jm, jd)
    }

    fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
        val a = (14 - gm) / 12
        val y = gy + 4800 - a
        val m = gm + 12 * a - 3
        return gd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun jdnToGregorian(jdn: Int): CalendarDate {
        val a = jdn + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (146097 * b) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + (m / 10)
        return CalendarDate(year, month, day)
    }

    fun jdnToHijri(jdn: Int, offsetDays: Int = 0): CalendarDate {
        val adjustedJdn = jdn + offsetDays
        val l = adjustedJdn - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l3) / 709
        val day = l3 - (709 * month) / 24
        val year = 30 * n + j - 30
        return CalendarDate(year, month, day)
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): CalendarDate =
        jdnToJalali(gregorianToJdn(gy, gm, gd))

    fun getTripleInfo(jalaliDate: CalendarDate, hijriOffsetDays: Int = 0): TripleDateInfo {
        val jdn = jalaliToJdn(jalaliDate.year, jalaliDate.month, jalaliDate.day)
        val greg = jdnToGregorian(jdn)
        val hijri = jdnToHijri(jdn, hijriOffsetDays)
        val dowIndex = ((jdn + 2) % 7 + 7) % 7 // 0=Sat (شنبه) ... 6=Fri (جمعه)
        return TripleDateInfo(jalaliDate, greg, hijri, dowIndex)
    }

    fun formatJalaliFull(date: CalendarDate): String {
        val mName = jalaliMonths.getOrElse(date.month - 1) { "" }
        return "${toPersianDigits(date.day)} $mName ${toPersianDigits(date.year)}"
    }

    fun formatGregorianFull(date: CalendarDate): String {
        val mName = gregorianMonths.getOrElse(date.month - 1) { "" }
        return "${toPersianDigits(date.day)} $mName ${toPersianDigits(date.year)}"
    }

    fun formatHijriFull(date: CalendarDate): String {
        val mName = hijriMonths.getOrElse(date.month - 1) { "" }
        return "${toPersianDigits(date.day)} $mName ${toPersianDigits(date.year)}"
    }
}
