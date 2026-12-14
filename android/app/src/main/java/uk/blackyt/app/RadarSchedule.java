// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import uk.blackyt.app.BbcSchedule.Broadcast;

import static uk.blackyt.app.BbcSchedule.UK;
import static uk.blackyt.app.MainActivity.CREAM;
import static uk.blackyt.app.MainActivity.LIME;
import static uk.blackyt.app.MainActivity.MUTED;
import static uk.blackyt.app.MainActivity.PANEL;

/** A day-by-day UK schedule and a searchable, de-duplicated seven-day programme list. */
@androidx.media3.common.util.UnstableApi
final class RadarSchedule {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM",Locale.UK);
    private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEE d MMM",Locale.UK);
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("EEEE d MMMM",Locale.UK);
    private final MainActivity a;
    private final RadarPage page;
    private final BbcStation station;
    private final BbcScheduleClient client;
    private List<Broadcast> listings = Collections.emptyList();
    private LinearLayout dates;
    private TextView summary;
    private RadarResults rows;
    private LocalDate day, today;
    private long minute;
    private int days;
    private boolean week, loading, failed, closed;
    private AlertDialog calendar;

    RadarSchedule(MainActivity a, RadarPage page, BbcStation station) {
        this.a = a;
        this.page = page;
        this.station = station;
        client = new BbcScheduleClient(station);
    }

    View build(Bundle state) {
        Bundle b = state == null ? new Bundle() : state;
        today = LocalDate.now(UK);
        day = LocalDate.ofEpochDay(b.getLong("day",today.toEpochDay()));
        if (!inRange(day)) day = today;
        week = b.getBoolean("week");
        minute = Instant.now().getEpochSecond()/60;
        LinearLayout body = page.column();
        body.setPadding(a.dp(14),a.dp(7),a.dp(14),0);
        LinearLayout top = a.row();
        ImageButton back = a.iconButton(R.drawable.ic_back,"Back from schedule",CREAM);
        back.setOnClickListener(v -> page.finishSchedule());
        top.addView(back);
        top.addView(a.text(station.name,21,CREAM,true),page.weight());
        Button stars = page.action("★ Favourites","View show favourites",false,page::showFavourites);
        stars.setTextColor(LIME);
        top.addView(stars);
        body.addView(top);
        rows = new RadarResults(a,page,"Schedule search",b.getString("query",""),() -> render(false,false),null);
        rows.input.setHint("Find a show or presenter");
        body.addView(rows.field,a.lp(-1,-2,0,7,0,8));
        dates = a.row();
        body.addView(dates);
        LinearLayout help = a.row();
        summary = a.text("",13,MUTED,false);
        summary.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        help.addView(summary,page.weight());
        Button provider = page.action("BBC Sounds ↗","BBC schedule · " + station.name,false,() -> {
            rows.hideKeyboard();
            page.openPage(week || day.equals(LocalDate.now(UK)) ? station.schedule : station.schedule + "/" + day);
        });
        provider.setTextColor(LIME);
        provider.setTextSize(13);
        help.addView(provider);
        body.addView(help);
        body.addView(rows.list,new LinearLayout.LayoutParams(-1,0,1));
        load(b.getInt("first",-1),b.getInt("top",0));
        return body;
    }

    Bundle snapshot() {
        Bundle b = new Bundle();
        b.putString("station",station.live);
        b.putString("query",rows.input.getText().toString());
        b.putLong("day",day.toEpochDay());
        b.putBoolean("week",week);
        if (!loading) {
            b.putInt("first",rows.list.getFirstVisiblePosition());
            b.putInt("top",rows.topOffset());
        }
        return b;
    }

    void close() {
        closed = true;
        client.cancel();
        if (calendar != null) calendar.dismiss();
        rows.hideKeyboard();
    }

    /** Called by the activity's foreground ticker. Never polls the network. */
    void updateTime() {
        long current = Instant.now().getEpochSecond()/60;
        if (current == minute || closed) return;
        minute = current;
        if (!week && !today.equals(LocalDate.now(UK))) {
            today = LocalDate.now(UK);
            dates();
        }
        if (!loading && !listings.isEmpty()) render(true,false);
    }

    private boolean inRange(LocalDate date) {
        return !date.isBefore(today.minusDays(7)) && !date.isAfter(today.plusDays(7));
    }

    private void dates() {
        dates.removeAllViews();
        if (week) {
            TextView range = a.text(DATE.format(today) + " – " + DATE.format(today.plusDays(6)),16,CREAM,true);
            range.setGravity(Gravity.CENTER);
            dates.addView(range,page.weight());
        } else {
            dates.addView(arrow(-1));
            String label = (day.equals(today) ? "Today · " + DATE.format(day) : WEEKDAY.format(day)) + "  ▾";
            TextView date = page.section(label,false,this::pickDay);
            date.setContentDescription("Choose date · " + FULL.format(day));
            dates.addView(date,page.weight());
            dates.addView(arrow(1));
        }
        TextView toggle = page.section(week ? "Day view" : "7 days",week,() -> {
            week = !week;
            today = LocalDate.now(UK);
            if (!inRange(day)) day = today;
            change();
        });
        toggle.setContentDescription(week ? "Return to day schedule" : "Browse next 7 days");
        toggle.setPadding(a.dp(12),0,a.dp(12),0);
        dates.addView(toggle,a.lp(-2,-2,6,0,0,0));
    }

    private ImageButton arrow(int direction) {
        LocalDate next = day.plusDays(direction);
        boolean enabled = inRange(next);
        ImageButton button = a.iconButton(R.drawable.ic_back,direction < 0 ? "Previous day" : "Next day",
                enabled ? CREAM : MUTED);
        if (direction > 0) button.setRotation(180);
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.35f);
        button.setOnClickListener(v -> { day = next; change(); });
        return button;
    }

    private void pickDay() {
        rows.hideKeyboard();
        LocalDate base = LocalDate.now(UK);
        String[] labels = new String[15];
        for (int i=0;i<labels.length;i++) {
            LocalDate d = base.plusDays(i-7);
            String prefix = i==7 ? "Today · " : i==6 ? "Yesterday · " : i==8 ? "Tomorrow · " : "";
            labels[i] = prefix + FULL.format(d);
        }
        int chosen = Math.max(0,Math.min(14,(int)(day.toEpochDay()-base.toEpochDay())+7));
        calendar = new AlertDialog.Builder(a).setTitle("Choose a day · UK time")
                .setSingleChoiceItems(labels,chosen,(dialog,index) -> {
                    dialog.dismiss();
                    today = base;
                    day = base.plusDays(index-7);
                    change();
                }).setNegativeButton("Cancel",null).show();
    }

    private void change() {
        rows.hideKeyboard();
        load(-1,0);
    }

    private void load(int first, int top) {
        dates();
        listings = Collections.emptyList();
        days = 0;
        failed = false;
        loading = true;
        render(false,false);
        String prior = query();
        client.load(week ? today : day,week,(entries,received,unavailable) -> {
            if (closed) return;
            loading = false;
            failed = unavailable;
            listings = entries;
            days = received;
            render(false,first < 0);
            if (first >= 0 && prior.equals(query()) && !listings.isEmpty()) rows.display(first,top);
        });
    }

    private String query() { return rows.input.getText().toString().trim(); }

    private void render(boolean keepPosition, boolean jumpToLive) {
        if (closed) return;
        int first = keepPosition ? rows.list.getFirstVisiblePosition() : 0;
        int top = keepPosition ? rows.topOffset() : 0;
        rows.items.clear();
        if (loading) {
            summary.setText(week ? R.string.radar_week_loading : R.string.radar_bbc_loading);
        } else if (listings.isEmpty()) {
            summary.setText(R.string.radar_bbc_unavailable);
            hint(failed ? "Couldn’t load the schedule. Check your connection or open BBC Sounds."
                    : "No listings for this date. Try another day or open BBC Sounds.");
            retry();
        } else {
            Instant now = Instant.now();
            String query = query();
            List<Broadcast> results = BbcSchedule.filter(listings,query,week,now);
            if (week && days < 7) {
                hint("Showing " + days + " of 7 days. Some listings are unavailable.");
                retry();
            }
            if (week) summary.setText(a.getResources().getQuantityString(R.plurals.radar_week_summary,
                    results.size(),results.size()));
            else summary.setText(R.string.radar_day_summary);
            if (results.isEmpty()) {
                hint(week ? "No matching shows this week. Try another name." : "No matches this day. Try 7 days or another date.");
                if (!week) rows.items.add(() -> page.action("Search 7 days","Search 7 days",false,() -> {
                    week = true;
                    today = LocalDate.now(UK);
                    change();
                }));
            }
            for (Broadcast item : results) {
                if (jumpToLive && !week && query.isEmpty() && item.onAir(now))
                    first = Math.max(0,rows.items.size()-1);
                rows.items.add(() -> broadcast(item));
            }
        }
        rows.display(first,top);
    }

    private View broadcast(Broadcast item) {
        Instant now = Instant.now();
        boolean live = item.onAir(now);
        LinearLayout row = a.row();
        row.setBackground(a.background(live ? 0xff25351e : PANEL,15));
        row.setPadding(a.dp(9),a.dp(9),a.dp(6),a.dp(9));
        LinearLayout title = page.column();
        title.setMinimumHeight(a.dp(58));
        title.setGravity(Gravity.CENTER_VERTICAL);
        String stamp = (week ? WEEKDAY.format(item.start.atZone(UK)) + "  ·  " : "") + item.time();
        String action = week ? (item.show.episode ? "Episode" : "Show") : item.action(now);
        String tag = live && week ? "On air  ·  " : "";
        boolean series = !item.show.episode;
        boolean tracks = "Episode".equals(action);
        String target = tracks ? "Tracklist ›" : "Show".equals(action) && series ? "Episodes ›" : action + " ↗";
        title.addView(a.text(tag + stamp + "  ·  " + target,13,live ? LIME : MUTED,true));
        String name = week ? item.show.name : item.title;
        title.addView(a.text(name,17,CREAM,true),a.lp(-1,-2,0,3,0,0));
        String detail = item.show.episode ? "Episode only" : week ? "" : item.subtitle;
        if (week && !item.show.episode && item.relevance(query()) == 2)
            detail = item.title.equals(item.show.name) ? item.subtitle : item.title + " " + item.subtitle;
        if (!detail.isEmpty() && !detail.equals(name)) {
            TextView sub = a.text(detail,13,MUTED,false);
            sub.setMaxLines(2);
            sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.addView(sub,a.lp(-1,-2,0,2,0,0));
        }
        title.setContentDescription(action + " · " + name + " · " + stamp + " · " + target + " · BBC Sounds"
                + (detail.isEmpty() ? "" : " · " + detail));
        title.setOnClickListener(v -> {
            rows.hideKeyboard();
            if (tracks) page.openTracklist(item.replay());
            else if ("Show".equals(action) && series) page.openShow(item.show);
            else page.openPage(week ? item.show.page : item.page(Instant.now()));
        });
        a.touchFeedback(title,10);
        row.addView(title,page.weight());
        if (!week && series) {
            Button archive = page.action("Episodes","Episodes · " + item.show.name + " · " + stamp,false,
                    () -> { rows.hideKeyboard(); page.openShow(item.show); });
            archive.setTextColor(LIME);
            archive.setTextSize(13);
            row.addView(archive);
        }
        ImageButton star = page.showStar(item.show,() -> { rows.hideKeyboard(); render(true,false); });
        star.setContentDescription(star.getContentDescription() + " · " + stamp);
        row.addView(star);
        return row;
    }

    private void hint(String message) {
        rows.items.add(() -> {
            TextView hint = a.text(message,15,CREAM,false);
            hint.setPadding(a.dp(4),a.dp(14),a.dp(4),a.dp(8));
            return hint;
        });
    }

    private void retry() {
        rows.items.add(() -> page.action("Try again","Retry BBC schedule",false,this::change));
    }
}
