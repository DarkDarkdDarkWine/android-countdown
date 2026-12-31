package cn.local.daysnote;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A non-interactive date list with one click target, usable by stock and OEM launchers. */
public final class DaysWidget extends AppWidgetProvider {
    private static final String NEW_DAY = "cn.local.daysnote.WIDGET_NEW_DAY";
    private static final int FLAGS = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA);
    private static final String WEEK = "一二三四五六日";

    public static void refresh(Context ctx) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        int[] ids = manager.getAppWidgetIds(new ComponentName(ctx, DaysWidget.class));
        if (ids.length == 0) {
            cancel(ctx);
            return;
        }
        update(ctx, manager, ids);
    }

    @Override public void onReceive(Context ctx, Intent intent) {
        String action = intent.getAction();
        if (NEW_DAY.equals(action) || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            refresh(ctx);
        } else {
            super.onReceive(ctx, intent);
        }
    }

    @Override public void onUpdate(Context ctx, AppWidgetManager manager, int[] ids) {
        if (ids != null && ids.length != 0) update(ctx, manager, ids);
    }

    @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager manager,
            int id, Bundle options) {
        update(ctx, manager, new int[]{id});
    }

    @Override public void onDisabled(Context ctx) {
        cancel(ctx);
    }

    private static PendingIntent midnight(Context ctx) {
        return PendingIntent.getBroadcast(ctx, 0,
                new Intent(ctx, DaysWidget.class).setAction(NEW_DAY), FLAGS);
    }

    private static void cancel(Context ctx) {
        AlarmManager alarms = ctx.getSystemService(AlarmManager.class);
        if (alarms != null) alarms.cancel(midnight(ctx));
    }

    private static void schedule(Context ctx, ZoneId zone, LocalDate today) {
        AlarmManager alarms = ctx.getSystemService(AlarmManager.class);
        if (alarms == null) return;
        // Use the next local day rather than a repeating 24 h alarm, including DST changes.
        // RTC is inexact and non-waking. A delayed alarm runs when the device is awake again.
        long trigger = today.plusDays(1).atStartOfDay(zone).plusSeconds(15).toInstant().toEpochMilli();
        alarms.set(AlarmManager.RTC, Math.min(trigger, System.currentTimeMillis() + 86_400_000L),
                midnight(ctx));
    }

    private static final class Entry {
        final Event event;
        final LocalDate date;
        final long remaining;
        Entry(Event event, LocalDate date, LocalDate today) {
            this.event = event;
            this.date = date;
            remaining = ChronoUnit.DAYS.between(today, date);
        }
    }

    private static List<Entry> upcoming(Context ctx, LocalDate today, boolean starred) {
        List<Entry> entries = new ArrayList<>(4);
        // Store orders by next occurrence. Retain its stable ordering within each tie.
        for (Event e : Store.upcoming(ctx, starred)) {
            if (e == null || (starred && !e.star)) continue;
            LocalDate d = e.next(today);
            if (d == null || d.isBefore(today)) continue;
            int pos = entries.size();
            if (e.star) {
                while (pos > 0 && d.equals(entries.get(pos - 1).date)
                        && !entries.get(pos - 1).event.star) pos--;
            }
            if (pos < 4) {
                entries.add(pos, new Entry(e, d, today));
                if (entries.size() > 4) entries.remove(4);
            }
            if (entries.size() == 4 && d.isAfter(entries.get(3).date)) break;
        }
        return entries;
    }

    /** Inflate a detached, read-only copy. No widget host, click intent or alarms are created. */
    public static View preview(Context ctx, int widthDp, int heightDp) {
        LocalDate today = LocalDate.now();
        boolean starred = Store.onlyStarred(ctx);
        RemoteViews view = render(ctx, widthDp, heightDp, today, upcoming(ctx, today, starred),
                starred, null);
        return view.apply(ctx, new FrameLayout(ctx));
    }

    private static void update(Context ctx, AppWidgetManager manager, int[] ids) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        boolean starred = Store.onlyStarred(ctx);
        List<Entry> entries = upcoming(ctx, today, starred);
        Intent intent = new Intent(ctx, MainActivity.class)
                .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent open = PendingIntent.getActivity(ctx, 0, intent, FLAGS);
        boolean landscape = ctx.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        for (int id : ids) {
            Bundle options = manager.getAppWidgetOptions(id);
            int height = options.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                    : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            int width = options.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                    : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
            if (height <= 0) height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
            RemoteViews view = render(ctx, width, height, today, entries, starred, open);
            manager.updateAppWidget(id, view);
        }
        schedule(ctx, zone, today);
    }

    private static int px(Context ctx, int dp) {
        return Math.round(ctx.getResources().getDisplayMetrics().density * dp);
    }

    private static void size(RemoteViews view, int id, float sp, float maxDp, float scale) {
        view.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, Math.min(sp, maxDp / scale));
    }

    private static RemoteViews render(Context ctx, int width, int height, LocalDate today,
            List<Entry> entries, boolean starred, PendingIntent open) {
        Configuration config = ctx.getResources().getConfiguration();
        if (height <= 0) height = 134;
        if (width <= 0) width = 268;
        boolean compact = height < 123;
        boolean narrow = width < 255;
        float scale = Math.max(1f, config.fontScale);
        int maxRows = height >= 230 ? 4 : height >= 94 ? 3 : 2;
        int count = Math.min(entries.size(), maxRows);
        int side = px(ctx, narrow ? 11 : 16);
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_days);
        if (open != null) v.setOnClickPendingIntent(R.id.wd_open, open);
        v.setViewPadding(R.id.wd_open, side, px(ctx, compact ? 6 : 11), side, px(ctx, compact ? 4 : 7));
        v.setViewPadding(R.id.wd_heading, 0, 0, 0, px(ctx, compact ? 4 : 7));
        v.setTextViewText(R.id.wd_date, MD.format(today) + "  周" + WEEK.charAt(today.getDayOfWeek().getValue() - 1));
        size(v, R.id.wd_caption, compact || narrow ? 15 : 16, narrow ? 16 : 18, scale);
        size(v, R.id.wd_date, narrow ? 12 : 13, narrow ? 13 : 15, scale);
        v.setViewVisibility(R.id.wd_empty_state, count == 0 ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.wd_list, count == 0 ? View.GONE : View.VISIBLE);
        v.removeAllViews(R.id.wd_list);
        if (count == 0) {
            v.setTextViewText(R.id.wd_empty_title, ctx.getString(starred ? R.string.wd_star_empty : R.string.wd_empty));
            v.setTextViewText(R.id.wd_empty_hint_text, ctx.getString(starred ? R.string.wd_star_hint : R.string.wd_empty_hint));
            size(v, R.id.wd_empty_title, 15, 17, scale);
            size(v, R.id.wd_empty_hint_text, 13, 15, scale);
        }
        int rowHeight = (height - (compact ? 35 : 47)) / Math.max(count, 1);
        for (int i = 0; i < count; i++) {
            Entry item = entries.get(i);
            RemoteViews row = new RemoteViews(ctx.getPackageName(), R.layout.widget_day_row);
            row.setTextViewText(R.id.wd_title, item.event.title);
            row.setViewVisibility(R.id.wd_star, item.event.star ? View.VISIBLE : View.GONE);
            row.setTextViewText(R.id.wd_when, MD.format(item.date));
            row.setTextViewText(R.id.wd_count, countdown(ctx, item.remaining));
            row.setTextColor(R.id.wd_count, item.remaining <= 1 || i == 0 ? 0xffbd422d : 0xff16594f);
            row.setViewVisibility(R.id.wd_rule, i == count - 1 ? View.GONE : View.VISIBLE);
            int label = rowHeight < 24 ? 14 : rowHeight < 34 ? 15 : 16;
            int number = rowHeight < 24 ? 16 : rowHeight < 32 ? 18 : 20;
            if (item.remaining > 9999) number = 14;
            else if (item.remaining > 999) number = 16;
            size(row, R.id.wd_title, label, label + 2, scale);
            size(row, R.id.wd_when, narrow ? 11 : 12, narrow ? 12 : 14, scale);
            size(row, R.id.wd_count, number, number + (compact ? 0 : 2), scale);
            v.addView(R.id.wd_list, row);
        }
        return v;
    }

    private static CharSequence countdown(Context ctx, long days) {
        if (days == 0) return ctx.getString(R.string.wd_today);
        if (days == 1) return ctx.getString(R.string.wd_tomorrow);
        SpannableString label = new SpannableString(days + "\u2009" + ctx.getString(R.string.wd_unit));
        label.setSpan(new RelativeSizeSpan(0.70f), label.length() - 1, label.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return label;
    }
}
