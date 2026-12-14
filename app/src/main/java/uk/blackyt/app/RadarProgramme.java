// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import uk.blackyt.app.RadioProgramme.Credit;
import uk.blackyt.app.RadioProgramme.Episode;
import uk.blackyt.app.RadioProgramme.Episodes;
import uk.blackyt.app.RadioProgramme.Tracklist;
import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.RadarStore.ShowLink;

import static uk.blackyt.app.RadioProgramme.join;
import static uk.blackyt.app.MainActivity.CREAM;
import static uk.blackyt.app.MainActivity.LIME;
import static uk.blackyt.app.MainActivity.MUTED;
import static uk.blackyt.app.MainActivity.PANEL;

/** A local filter over one radio episode page or one episode's ordered music credits. */
@androidx.media3.common.util.UnstableApi
final class RadarProgramme {
    private final MainActivity a;
    private final RadarPage page;
    private final RadioProgramme.Client client;
    private final boolean nts;
    private final String provider;
    private final ShowLink series;
    private final Episode requested;
    private Episode episode;
    private RadarResults rows;
    private TextView heading, subtitle, summary;
    private Button player;
    private Episodes episodes;
    private Tracklist tracks;
    private boolean loading;
    private int offset;
    private final boolean songs;

    RadarProgramme(MainActivity a, RadarPage page, ShowLink series, Episode episode) {
        this.a = a;
        this.page = page;
        this.series = series;
        this.requested = episode;
        this.episode = episode;
        this.songs = episode != null;
        nts = songs ? !episode.ntsShow.isEmpty() : !NtsProgramme.series(series.page).isEmpty();
        client = nts ? new NtsProgramme() : new BbcProgrammeClient();
        provider = nts ? "NTS" : "BBC Sounds";
    }

    static RadarProgramme restore(MainActivity a, RadarPage page, Bundle b) {
        if (b.containsKey("pid")) {
            return new RadarProgramme(a,page,null,new Episode(b.getString("pid"),b.getString("version"),
                    b.getString("show"),b.getString("title"),b.getString("date"),b.getString("duration"),
                    b.getString("nts","")));
        }
        return new RadarProgramme(a,page,new ShowLink(b.getString("station"),b.getString("show"),
                b.getString("page"),false),null);
    }

    Bundle snapshot() {
        Bundle b = new Bundle();
        if (songs) {
            b.putString("pid",episode.pid);
            b.putString("nts",episode.ntsShow);
            b.putString("version",requested.version);
            b.putString("show",episode.show);
            b.putString("title",episode.title);
            b.putString("date",episode.date);
            b.putString("duration",episode.duration);
        } else {
            b.putString("station",series.station);
            b.putString("show",series.name);
            b.putString("page",series.page);
            b.putInt("offset",offset);
        }
        b.putString("query",query());
        b.putInt("first",rows.list.getFirstVisiblePosition());
        b.putInt("top",rows.topOffset());
        return b;
    }

    View build(Bundle state) {
        Bundle b = state == null ? new Bundle() : state;
        offset = b.getInt("offset");
        LinearLayout body = page.column();
        body.setPadding(a.dp(14),a.dp(7),a.dp(14),0);
        LinearLayout top = a.row();
        ImageButton back = a.iconButton(R.drawable.ic_back,songs ? "Back from tracklist" : "Back from episodes",CREAM);
        back.setOnClickListener(v -> page.back());
        top.addView(back);
        heading = a.text("",20,CREAM,true);
        heading.setMaxLines(2);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(heading,page.weight());
        player = page.external(provider,songs ? episode.title : series.name,
                songs ? episode.player() : series.page,false);
        player.setTextColor(LIME);
        player.setTextSize(13);
        top.addView(player);
        body.addView(top);
        subtitle = a.text("",14,MUTED,false);
        subtitle.setMaxLines(2);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        body.addView(subtitle,a.lp(-1,-2,4,2,2,9));
        rows = new RadarResults(a,page,songs ? "Track search" : "Episode search",b.getString("query",""),
                () -> render(0,0),null);
        rows.input.setHint(songs ? "Find an artist or track" : "Find an episode or date");
        body.addView(rows.field);
        summary = a.text("",13,LIME,true);
        summary.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(summary,a.lp(-1,-2,4,9,2,9));
        body.addView(rows.list,new LinearLayout.LayoutParams(-1,0,1));
        load(b.getInt("first"),b.getInt("top"));
        return body;
    }

    void close() {
        client.cancel();
        rows.hideKeyboard();
    }

    void hideKeyboard() { rows.hideKeyboard(); }

    void resume() { render(rows.list.getFirstVisiblePosition(),rows.topOffset()); }

    private void load(int first, int top) {
        loading = true;
        render(0,0);
        String before = query();
        if (songs) client.tracks(requested,result -> {
            tracks = result;
            if (tracks != null) episode = tracks.episode;
            loaded(before,first,top);
        });
        else client.episodes(RadioProgramme.series(series),offset,result -> {
            episodes = result;
            loaded(before,first,top);
        });
    }

    private void loaded(String before, int first, int top) {
        loading = false;
        if (before.equals(query())) render(first,top);
        else render(0,0);
    }

    private String query() { return rows.input.getText().toString().trim(); }

    private void render(int first, int top) {
        rows.items.clear();
        String title = songs ? episode.title : series.name;
        if (!songs && episodes != null && !episodes.rows.isEmpty() && "BBC Sounds".equals(series.name))
            title = episodes.rows.get(0).show;
        heading.setText(title);
        player.setContentDescription(provider+" · "+title+" · "+RadarLinks.host(songs ? episode.player() : series.page));
        subtitle.setText(songs ? join(episode.show,episode.detail()) : join(series.station,"Episodes"));
        String status;
        if (loading) status = songs ? "Loading tracklist…" : "Loading episodes…";
        else if (songs ? tracks == null : episodes == null) {
            status = songs ? "Tracklist unavailable" : "Episodes unavailable";
            hint("Check your connection and try again, or open " + provider + ".");
            rows.items.add(() -> page.action("Try again","Retry "+provider+" programme",false,() -> load(0,0)));
            if (songs) source();
            else if (offset > 0) navigation();
        } else if (songs) status = trackRows();
        else status = episodeRows();
        if (!status.contentEquals(summary.getText())) summary.setText(status);
        rows.display(first,top);
    }

    private String episodeRows() {
        String filter = query();
        for (Episode item : episodes.rows) {
            if (StationSearch.matchesText(item.title + " " + item.detail(),filter))
                rows.items.add(() -> episodeRow(item));
        }
        int count = rows.items.size();
        if (episodes.rows.isEmpty()) hint("No available episodes here. Check " + provider + " for other ways to listen.");
        else if (count == 0) hint("No matching episodes on this page. Try another date or title.");
        navigation();
        return count(count,"episode") + (count == 0 ? "" : "  ·  Tap for tracklist");
    }

    private void navigation() {
        if (offset > 0) rows.items.add(0,() -> page.action("‹ Newer episodes","Newer episodes",false,
                () -> changePage(Math.max(0,offset - client.pageSize()))));
        if (episodes != null && episodes.next >= 0) rows.items.add(() -> page.action(
                "Older episodes ›","Older episodes",false,() -> changePage(episodes.next)));
    }

    private void changePage(int start) {
        rows.hideKeyboard();
        offset = start;
        episodes = null;
        load(0,0);
    }

    private View episodeRow(Episode item) {
        LinearLayout row = a.row();
        row.setBackground(a.background(PANEL,15));
        row.setPadding(a.dp(10),a.dp(12),a.dp(12),a.dp(12));
        row.setMinimumHeight(a.dp(70));
        LinearLayout info = page.column();
        info.addView(a.text(item.title,17,CREAM,true));
        if (!item.detail().isEmpty()) info.addView(a.text(item.detail(),14,MUTED,false),a.lp(-1,-2,0,3,0,0));
        row.addView(info,page.weight());
        row.addView(a.text("Tracks  ›",14,LIME,true));
        row.setContentDescription("Tracklist · " + join(item.title,item.detail()));
        row.setOnClickListener(v -> { rows.hideKeyboard(); page.openTracklist(item); });
        row.setFocusable(true);
        a.touchFeedback(row,15);
        return row;
    }

    private String trackRows() {
        String filter = query();
        List<Credit> credits = tracks.rows;
        for (Credit item : credits) {
            if (StationSearch.matchesText(item.artist + " " + item.title,filter))
                rows.items.add(() -> creditRow(item));
        }
        int count = rows.items.size();
        if (credits.isEmpty()) {
            hint("No music credits are listed here. Check " + provider + " for more information.");
            Find mark = new Find(null,episode.source(),episode.player(),"","","","",System.currentTimeMillis(),false);
            if (page.isSaved(mark)) hint("✓ Episode in Saved finds");
            else rows.items.add(() -> page.action("Save episode","Save this episode for later",false,
                    () -> page.saveCredit(mark)));
        } else if (count == 0) hint("No matches in this episode. Try another artist or track.");
        source();
        return count(count,"track") + (credits.isEmpty() ? "" : tracks.original
                ? "  ·  Original broadcast. Replay timings may differ." : "  ·  In broadcast order");
    }

    private static String count(int n, String label) { return n + " " + label + (n == 1 ? "" : "s"); }

    private View creditRow(Credit credit) {
        Find find = tracks.find(credit);
        LinearLayout row = a.row();
        row.setBackground(a.background(PANEL,15));
        row.setPadding(a.dp(9),a.dp(9),a.dp(3),a.dp(9));
        row.setMinimumHeight(a.dp(75));
        LinearLayout info = page.column();
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.addView(a.text(credit.title,16,CREAM,true));
        info.addView(a.text(credit.artist,14,MUTED,false),a.lp(-1,-2,0,2,0,0));
        if (!credit.offset.isEmpty()) info.addView(a.text(credit.offset,12,MUTED,false),a.lp(-1,-2,0,3,0,0));
        RadarPlaylist.Selection selection = page.selection(find);
        if (selection != null)
            info.addView(a.text("✓ " + selection.playlist,13,LIME,true),a.lp(-1,-2,0,3,0,0));
        row.addView(info,page.weight());
        Button add = page.playlistButton(find);
        add.setPadding(a.dp(8),0,a.dp(8),0);
        row.addView(add);
        boolean saved = page.isSaved(find);
        String description = (saved ? "Saved in finds · " : "Save for later · ") + credit.title + " by " + credit.artist;
        ImageButton save = a.iconButton(saved ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark,
                description,saved ? LIME : MUTED);
        save.setSelected(saved);
        save.setOnClickListener(v -> {
            if (saved) page.toast("Already in Saved finds");
            else page.saveCredit(find);
        });
        row.addView(save);
        return row;
    }

    private void hint(String message) {
        rows.items.add(() -> {
            TextView view = a.text(message,15,CREAM,false);
            view.setPadding(a.dp(5),a.dp(13),a.dp(5),a.dp(10));
            return view;
        });
    }

    private void source() {
        rows.items.add(() -> page.external(nts ? "NTS episode" : "BBC programme page",
                episode.title,episode.programme(),false));
    }
}
