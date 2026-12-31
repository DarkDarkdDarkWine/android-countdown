package cn.local.daysnote;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.icu.util.Calendar;
import android.icu.util.ChineseCalendar;
import android.icu.util.TimeZone;
import android.os.Build;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Locale;

/** Edits a private selection until the user confirms the date. */
public final class DateWheel {
    private static final int GREEN = 0xff11584e;
    private static final int MUTED = 0xff58736e;
    private static final int PALE = 0xffeaf3f0;
    private static final ZoneId CHINA = ZoneId.of("Asia/Shanghai");
    private static final String[] LUNAR_MONTH = {
        "正月","二月","三月","四月","五月","六月","七月","八月","九月","十月","冬月","腊月"
    };
    private static final String[] LUNAR_DAY = {
        "初一","初二","初三","初四","初五","初六","初七","初八","初九","初十",
        "十一","十二","十三","十四","十五","十六","十七","十八","十九","二十",
        "廿一","廿二","廿三","廿四","廿五","廿六","廿七","廿八","廿九","三十"
    };

    private final ContextThemeWrapper context;
    private final NumberPicker years, months, days;
    private final TextView solarTab, lunarTab, preview;
    private final ArrayList<Month> entries = new ArrayList<>(13);
    private final ChineseCalendar calendar = new ChineseCalendar(
            TimeZone.getTimeZone(CHINA.getId()), Locale.CHINA);
    private boolean lunar;
    private boolean updating;

    private static final class Month {
        final LocalDate first;
        final int number, length;
        final boolean leap;

        Month(LocalDate first, int number, boolean leap, int length) {
            this.first = first;
            this.number = number;
            this.leap = leap;
            this.length = length;
        }
    }

    public static void show(Activity activity, Event e, Runnable onPicked) {
        new DateWheel(activity, e, onPicked);
    }

    private DateWheel(Activity activity, Event event, Runnable onPicked) {
        context = new ContextThemeWrapper(activity, android.R.style.Theme_Material_Light_Dialog_Alert);
        LinearLayout panel = layout(LinearLayout.VERTICAL);
        panel.setBackground(rounded(Color.WHITE, 22));
        panel.setPadding(dp(16), dp(20), dp(16), dp(10));
        TextView title = label("选择日期", 19, GREEN);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        panel.addView(title, -1, dp(30));
        LinearLayout tabs = layout(LinearLayout.HORIZONTAL);
        tabs.setPadding(dp(3), dp(3), dp(3), dp(3));
        tabs.setBackground(rounded(PALE, 13));
        solarTab = label("公历", 15, GREEN);
        lunarTab = label("农历", 15, GREEN);
        tabs.addView(solarTab, cell());
        tabs.addView(lunarTab, cell());
        LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(-1, dp(46));
        tabParams.setMargins(dp(14), dp(14), dp(14), dp(4));
        panel.addView(tabs, tabParams);

        LinearLayout wheels = layout(LinearLayout.HORIZONTAL);
        years = picker("年份");
        months = picker("月份");
        days = picker("日期");
        for (NumberPicker p : new NumberPicker[]{years, months, days}) wheels.addView(p, cell());
        panel.addView(wheels, -1, dp(166));
        preview = label("", 14, MUTED);
        preview.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        panel.addView(preview, -1, dp(36));
        LinearLayout buttons = layout(LinearLayout.HORIZONTAL);
        TextView cancel = label("取消", 16, MUTED);
        TextView accept = label("确定", 16, Color.WHITE);
        accept.setBackground(rounded(GREEN, 13));
        buttons.addView(cancel, cell());
        buttons.addView(accept, cell());
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(48));
        buttonParams.setMargins(0, dp(10), 0, dp(6));
        panel.addView(buttons, buttonParams);

        LocalDate initial = event.origin();
        select(initial != null ? initial : LocalDate.now(CHINA), event.lunar);
        years.setOnValueChangedListener((p, old, value) -> {
            if (updating) return;
            Month current = selectedMonth();
            rebuild(value, current.number, current.leap, days.getValue());
        });
        months.setOnValueChangedListener((p, old, value) -> {
            if (!updating) updateDays(days.getValue());
        });
        days.setOnValueChangedListener((p, old, value) -> {
            if (!updating) updatePreview();
        });
        solarTab.setOnClickListener(v -> { if (lunar) select(selectedDate(), false); });
        lunarTab.setOnClickListener(v -> { if (!lunar) select(selectedDate(), true); });

        AlertDialog dialog = new AlertDialog.Builder(context).setView(panel).create();
        cancel.setOnClickListener(v -> dialog.dismiss());
        accept.setOnClickListener(v -> {
            Month m = selectedMonth();
            event.year = years.getValue();
            event.month = m.number;
            event.day = days.getValue();
            event.lunar = lunar;
            event.leap = m.leap;
            dialog.dismiss();
            if (onPicked != null) onPicked.run();
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(rounded(Color.WHITE, 22));
            int width = activity.getResources().getDisplayMetrics().widthPixels;
            window.setLayout(Math.min(dp(380), width - dp(32)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private Month selectedMonth() { return entries.get(months.getValue() - 1); }
    private LocalDate selectedDate() { return selectedMonth().first.plusDays(days.getValue() - 1L); }

    private void load(LocalDate date) {
        calendar.setTimeInMillis(date.atTime(12, 0).atZone(CHINA).toInstant().toEpochMilli());
    }

    private void select(LocalDate date, boolean useLunar) {
        lunar = useLunar;
        styleTab(solarTab, !lunar);
        styleTab(lunarTab, lunar);
        int y = date.getYear(), m = date.getMonthValue(), d = date.getDayOfMonth();
        boolean leap = false;
        if (lunar) {
            load(date);
            m = calendar.get(Calendar.MONTH) + 1;
            d = calendar.get(Calendar.DAY_OF_MONTH);
            leap = calendar.get(Calendar.IS_LEAP_MONTH) == 1;
            if (date.getMonthValue() <= 2 && m >= 11) y--;
        }
        updating = true;
        years.setMinValue(Math.min(1900, y));
        years.setMaxValue(Math.max(2200, y));
        years.setFormatter(value -> value + "年");
        years.setWrapSelectorWheel(false);
        years.setValue(y);
        rebuild(y, m, leap, d);
    }

    private void rebuild(int y, int m, boolean leap, int d) {
        updating = true;
        entries.clear();
        if (lunar) {
            Event newYear = new Event();
            newYear.year = y;
            newYear.month = newYear.day = 1;
            newYear.lunar = true;
            LocalDate first = newYear.origin();
            // Walk actual month boundaries, including the extra intercalary month.
            for (int i = 0; i < 13; i++) {
                load(first);
                int number = calendar.get(Calendar.MONTH) + 1;
                boolean extra = calendar.get(Calendar.IS_LEAP_MONTH) == 1;
                if (i > 0 && number == 1 && !extra) break;
                load(first.plusDays(30));
                int length = calendar.get(Calendar.DAY_OF_MONTH) == 1 ? 30 : 29;
                entries.add(new Month(first, number, extra, length));
                first = first.plusDays(length);
            }
        } else {
            for (int n = 1; n <= 12; n++) {
                YearMonth ym = YearMonth.of(y, n);
                entries.add(new Month(ym.atDay(1), n, false, ym.lengthOfMonth()));
            }
        }
        String[] labels = new String[entries.size()];
        int selected = 1;
        for (int i = 0; i < labels.length; i++) {
            Month item = entries.get(i);
            labels[i] = lunar ? (item.leap ? "闰" : "") + LUNAR_MONTH[item.number - 1]
                    : item.number + "月";
            if (item.number == m && (!item.leap || leap)) selected = i + 1;
        }
        setValues(months, labels, selected);
        updateDays(d);
    }

    private void updateDays(int preferred) {
        updating = true;
        int length = selectedMonth().length;
        String[] labels = new String[length];
        for (int i = 0; i < length; i++) labels[i] = lunar ? LUNAR_DAY[i] : (i + 1) + "日";
        setValues(days, labels, Math.min(preferred, length));
        updating = false;
        updatePreview();
    }

    private void updatePreview() {
        LocalDate date = selectedDate();
        if (lunar) {
            preview.setText("公历 " + date.getYear() + "年" + date.getMonthValue()
                    + "月" + date.getDayOfMonth() + "日");
        } else {
            load(date);
            int month = calendar.get(Calendar.MONTH) + 1;
            int y = date.getYear() - (date.getMonthValue() <= 2 && month >= 11 ? 1 : 0);
            preview.setText("农历 " + y + "年" + (calendar.get(Calendar.IS_LEAP_MONTH) == 1 ? "闰" : "")
                    + LUNAR_MONTH[month - 1] + LUNAR_DAY[calendar.get(Calendar.DAY_OF_MONTH) - 1]);
        }
    }

    private static void setValues(NumberPicker picker, String[] labels, int value) {
        picker.setDisplayedValues(null);
        picker.setMinValue(1);
        picker.setMaxValue(labels.length);
        picker.setDisplayedValues(labels);
        picker.setWrapSelectorWheel(true);
        picker.setValue(value);
    }

    private void styleTab(TextView tab, boolean active) {
        tab.setSelected(active);
        tab.setBackground(active ? rounded(GREEN, 11) : null);
        tab.setTextColor(active ? Color.WHITE : MUTED);
    }

    private NumberPicker picker(String description) {
        NumberPicker p = new NumberPicker(context);
        p.setContentDescription(description);
        p.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        if (Build.VERSION.SDK_INT >= 29) p.setTextColor(GREEN);
        return p;
    }

    private TextView label(String text, int size, int color) {
        TextView t = new TextView(context);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private LinearLayout layout(int direction) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(direction);
        row.setGravity(Gravity.CENTER);
        return row;
    }

    private LinearLayout.LayoutParams cell() { return new LinearLayout.LayoutParams(0, -1, 1f); }
    private int dp(int px) { return Math.round(px * context.getResources().getDisplayMetrics().density); }
    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }
}
