package cn.local.daysnote;

import android.icu.util.Calendar;
import android.icu.util.ChineseCalendar;
import android.icu.util.TimeZone;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/** One original civil date. Months are one-based in both calendars. */
public final class Event {
    public String id = UUID.randomUUID().toString();
    public String title = "", category = "", note = "";
    public boolean star, lunar, leap;
    public int year, month, day;
    public int repeat, remind = -1, minute = 540;

    private static final int MAX_YEAR = 9999;
    private static final ZoneId CHINA = ZoneId.of("Asia/Shanghai");
    private static final String[] MONTHS = {
        "正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊"
    };
    private static final String[] DAYS = {
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    };
    private static final String[] REPEATS = {"不重复", "每年", "每月", "每周", "每天"};

    public Event() {}

    private static ChineseCalendar calendar() {
        return new ChineseCalendar(TimeZone.getTimeZone(CHINA.getId()), Locale.CHINA);
    }

    // ICU releases differ on the epoch of EXTENDED_YEAR. July is always
    // within the lunar year named for that Gregorian year. Resolve lazily.
    private static final class LunarEpoch {
        static final int OFFSET = offset();
        private static int offset() {
            ChineseCalendar cal = calendar();
            setChinaDay(cal, LocalDate.of(2000, 7, 1));
            return cal.get(Calendar.EXTENDED_YEAR) - 2000;
        }
    }

    private static void setChinaDay(ChineseCalendar cal, LocalDate date) {
        cal.setTimeInMillis(date.atTime(12, 0).atZone(CHINA).toInstant().toEpochMilli());
    }

    /** Never accept ICU's normalization of a nonexistent leap month or day 30. */
    private LocalDate lunarDate(ChineseCalendar cal, int y) {
        cal.clear();
        cal.set(Calendar.EXTENDED_YEAR, y + LunarEpoch.OFFSET);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.IS_LEAP_MONTH, leap ? 1 : 0);
        cal.set(Calendar.DAY_OF_MONTH, day);
        cal.set(Calendar.HOUR_OF_DAY, 12);
        long millis = cal.getTimeInMillis();
        cal.clear();
        cal.setTimeInMillis(millis);
        if (cal.get(Calendar.EXTENDED_YEAR) != y + LunarEpoch.OFFSET ||
                cal.get(Calendar.MONTH) != month - 1 ||
                cal.get(Calendar.IS_LEAP_MONTH) != (leap ? 1 : 0) ||
                cal.get(Calendar.DAY_OF_MONTH) != day) return null;
        return Instant.ofEpochMilli(millis).atZone(CHINA).toLocalDate();
    }

    public LocalDate origin() {
        if (year < 1 || year > MAX_YEAR || month < 1 || month > 12 ||
                day < 1 || day > (lunar ? 30 : 31) || (leap && !lunar)) return null;
        try {
            return lunar ? lunarDate(calendar(), year) : LocalDate.of(year, month, day);
        } catch (DateTimeException | IllegalArgumentException invalidDate) {
            return null;
        }
    }

    /** First occurrence on or after today, never before the original date. */
    public LocalDate next(LocalDate today) {
        LocalDate first = origin();
        if (first == null || repeat < 0 || repeat >= REPEATS.length) return null;
        if (!first.isBefore(today)) return first;
        if (repeat == 0) return null;
        if (repeat == 4) return today;
        if (repeat == 3) {
            long offset = Math.floorMod(first.toEpochDay() - today.toEpochDay(), 7L);
            return today.toEpochDay() > LocalDate.MAX.toEpochDay() - offset
                    ? null : today.plusDays(offset);
        }
        if (today.getYear() > MAX_YEAR + 1) return null;
        try {
            if (lunar) return nextLunar(today);
            // Keep the original day. A 31st or Feb 29 skips shorter months/years.
            YearMonth cursor = YearMonth.of(today.getYear(),
                    repeat == 1 ? month : today.getMonthValue());
            while (cursor.getYear() <= MAX_YEAR) {
                if (cursor.isValidDay(day)) {
                    LocalDate date = cursor.atDay(day);
                    if (!date.isBefore(today)) return date;
                }
                cursor = cursor.plusMonths(repeat == 1 ? 12 : 1);
            }
        } catch (DateTimeException | IllegalArgumentException invalidDate) {
            return null;
        }
        return null;
    }

    private LocalDate nextLunar(LocalDate today) {
        ChineseCalendar cal = calendar();
        setChinaDay(cal, today);
        if (repeat == 1) {
            // A leap-month anniversary requires the same leap month.
            int start = cal.get(Calendar.EXTENDED_YEAR) - LunarEpoch.OFFSET;
            for (int y = start; y <= MAX_YEAR; y++) {
                LocalDate date = lunarDate(cal, y);
                if (date != null && !date.isBefore(today)) return date;
            }
        } else {
            // Every real lunar month counts, including intercalary months.
            // Day 30 from the first is always in the next month (29 or 30 days).
            LocalDate probe = today;
            while (cal.get(Calendar.EXTENDED_YEAR) - LunarEpoch.OFFSET <= MAX_YEAR) {
                LocalDate start = probe.minusDays(cal.get(Calendar.DAY_OF_MONTH) - 1L);
                LocalDate date = start.plusDays(day - 1L);
                if (!date.isBefore(today)) {
                    setChinaDay(cal, date);
                    if (cal.get(Calendar.DAY_OF_MONTH) == day) return date;
                }
                probe = start.plusDays(30);
                setChinaDay(cal, probe);
            }
        }
        return null;
    }

    public String dateLabel() {
        if (origin() == null) return "无效日期";
        if (!lunar) return year + "年" + month + "月" + day + "日";
        return "农历" + year + "年" + (leap ? "闰" : "") + MONTHS[month - 1] + "月" + DAYS[day - 1];
    }

    public String repeatLabel() {
        return repeat >= 0 && repeat < REPEATS.length ? REPEATS[repeat] : "未知重复方式";
    }

    public JSONObject json() {
        try {
            return new JSONObject().put("id", id).put("title", title)
                    .put("category", category).put("note", note)
                    .put("star", star).put("lunar", lunar).put("leap", leap)
                    .put("year", year).put("month", month).put("day", day)
                    .put("repeat", repeat).put("remind", remind).put("minute", minute);
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Avoid JSONObject.getInt silently truncating fractional or oversized dates. */
    private static int integer(JSONObject obj, String key) throws JSONException {
        Object value = obj.get(key);
        if (value instanceof Number) {
            Number n = (Number) value;
            if (n.doubleValue() == n.intValue()) return n.intValue();
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) { }
        }
        throw new JSONException("需要整数：" + key);
    }

    private static boolean flag(JSONObject obj, String key) throws JSONException {
        if (!obj.has(key)) return false;
        Object value = obj.get(key);
        if (value instanceof Boolean) return (Boolean) value;
        if ("true".equalsIgnoreCase(String.valueOf(value))) return true;
        if ("false".equalsIgnoreCase(String.valueOf(value))) return false;
        int number = integer(obj, key);
        if (number != 0 && number != 1) throw new JSONException("无效标记：" + key);
        return number == 1;
    }

    public static Event parse(JSONObject obj) throws JSONException {
        if (obj == null) throw new JSONException("缺少事件");
        Event event = new Event();
        if (!obj.isNull("id") && !obj.getString("id").trim().isEmpty()) {
            event.id = obj.getString("id");
        }
        event.title = obj.isNull("title") ? "" : obj.getString("title");
        event.category = obj.isNull("category") ? "" : obj.getString("category");
        event.note = obj.isNull("note") ? "" : obj.getString("note");
        event.star = flag(obj, "star");
        event.lunar = flag(obj, "lunar");
        event.leap = flag(obj, "leap");
        event.year = integer(obj, "year");
        event.month = integer(obj, "month");
        event.day = integer(obj, "day");
        if (obj.has("repeat")) event.repeat = integer(obj, "repeat");
        if (obj.has("remind")) event.remind = integer(obj, "remind");
        if (obj.has("minute")) event.minute = integer(obj, "minute");
        if (event.origin() == null) throw new JSONException("日期不存在或超出范围");
        if (event.repeat < 0 || event.repeat >= REPEATS.length) throw new JSONException("无效的重复方式");
        if (event.remind < -1 || event.minute < 0 || event.minute >= 1440)
            throw new JSONException("无效的提醒时间");
        return event;
    }
}
