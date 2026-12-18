// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.AlertDialog;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.graphics.drawable.Icon;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Locale;

import uk.blackyt.app.RadarStore.Find;
import static uk.blackyt.app.MainActivity.CREAM;
import static uk.blackyt.app.MainActivity.LIME;
import static uk.blackyt.app.MainActivity.MUTED;
import static uk.blackyt.app.MainActivity.PANEL;

/** One visible, user-initiated snapshot. No observer, automatic recording lookup or playlist write. */
@androidx.media3.common.util.UnstableApi
final class LiveRadio {
    private final MainActivity a;
    private final RadarPage page;
    private final RadioJson http;
    private final ScrollView scroll;
    private final LinearLayout body;
    private AlertDialog notice;
    private BbcStation station;
    private LinearLayout preview;

    LiveRadio(MainActivity a, RadarPage page, RadioJson http) {
        this.a = a;
        this.page = page;
        this.http = http;
        scroll = new ScrollView(a);
        body = page.column();
        body.setPadding(a.dp(16),a.dp(10),a.dp(16),a.dp(24));
        scroll.addView(body);
    }

    View build(String code) {
        BbcStation requested = BbcRecent.station(code);
        if (requested == null) choose();
        else load(requested);
        return scroll;
    }

    String code() { return station == null ? "" : station.code; }

    boolean back() {
        if (station == null) return false;
        choose();
        return true;
    }

    void close() {
        http.cancel();
        if (notice != null) notice.dismiss();
    }

    private void header(String title) {
        http.cancel();
        body.removeAllViews();
        scroll.scrollTo(0,0);
        LinearLayout top = a.row();
        ImageButton back = a.iconButton(R.drawable.ic_back,"Back from live tracks",CREAM);
        back.setOnClickListener(v -> page.back());
        top.addView(back);
        top.addView(a.text(title,22,CREAM,true),page.weight());
        body.addView(top);
    }

    private void info(String text) {
        body.addView(a.text(text,15,MUTED,false),a.lp(-1,-2,0,8,0,7));
    }

    private void choose() {
        station = null;
        header("Find live track");
        preview = null;
        if (Build.VERSION.SDK_INT >= 27) {
            info("Listening in another app? Check its song details, or pick a BBC station below.");
            body.addView(page.action("Read player","Read player",true,this::read));
            preview = page.column();
            body.addView(preview);
            if (RadioPlayer.enabled(a)) manage();
        }
        body.addView(a.text("BBC Sounds",19,CREAM,true),a.lp(-1,-2,0,20,0,0));
        info("Pick a station for recent tracks. No player access needed.");
        for (String id : BbcRecent.PICKS) {
            BbcStation b = BbcRecent.station(id);
            if (b != null) body.addView(page.action(b.name,"Recent tracks · " + b.name,false,
                    () -> load(b)),a.lp(-1,-2,0,3,0,3));
        }
        info("For other BBC stations, open a station card in Radar and tap Find live track.");
        body.addView(a.text("From the pull-down panel",19,CREAM,true),a.lp(-1,-2,0,18,0,0));
        info("Edit Quick Settings and add BRC Find track for a shortcut to this screen.");
        if (Build.VERSION.SDK_INT >= 33) body.addView(page.action("Add to Quick Settings",
                "Add BRC Find track to Quick Settings",false,this::addShortcut));
    }

    private void addShortcut() {
        if (Build.VERSION.SDK_INT < 33) return;
        String hint = "You can add BRC Find track by editing Quick Settings.";
        try {
            StatusBarManager bar = a.getSystemService(StatusBarManager.class);
            if (bar == null) { page.toast(hint); return; }
            bar.requestAddTileService(new ComponentName(a,RadioTrackTile.class),"BRC Find track",
                    Icon.createWithResource(a,R.drawable.ic_nav_radar),a.getMainExecutor(),status -> {
                        if (a.isDestroyed() || a.isFinishing()) return;
                        if (status == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED
                                || status == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
                            page.toast("BRC Find track is in Quick Settings.");
                        else if (status != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED)
                            page.toast(hint);
                    });
        } catch (RuntimeException unsupported) { page.toast(hint); }
    }

    private void manage() {
        body.addView(page.action("Manage player access","Manage player access",false,this::settings),
                a.lp(-1,-2,0,5,0,0));
    }

    private void read() {
        if (!RadioPlayer.enabled(a)) {
            if (preview != null) preview.removeAllViews();
            notice = new AlertDialog.Builder(a).setTitle("Allow player lookup?")
                    .setMessage("Android requires notification access. This broad permission can expose private notifications. "
                            + "BRC ignores notification content. It checks for one playing app only when you tap Read player. "
                            + "You can turn access off in Settings at any time.\n\n"
                            + "For BBC stations you can cancel and choose a station instead. "
                            + "If you enable access, return here and tap Read player again.")
                    .setNegativeButton("Cancel",null)
                    .setPositiveButton("Open settings",(dialog,which) -> settings()).show();
            return;
        }
        Find song;
        try { song = RadioPlayer.read(a); }
        catch (RuntimeException unavailable) { song = null; }
        choose();
        if (preview == null) return;
        if (song == null) {
            preview.addView(a.text("No clear song details. Check that one station is playing, "
                    + "or choose a BBC station below. A show name, date or rewind time can hide the song.",15,CREAM,false));
        } else {
            playerCard(song);
        }
        preview.setPadding(0,a.dp(12),0,a.dp(8));
    }

    private void playerCard(Find song) {
        preview.removeAllViews();
        preview.addView(a.text("Check the title and artist. + Playlist searches YouTube Music.",14,MUTED,false));
        card(preview,song,"Possible match · title first",false);
        preview.addView(page.action("Swap artist and title","Swap artist and title",false,() ->
                playerCard(new Find(null,song.label,"",song.title,song.artist,"","",song.time,false))));
    }

    private void settings() {
        try { a.startActivity(RadioPlayer.settings(a)); }
        catch (ActivityNotFoundException | SecurityException unsupported) {
            try { a.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
            catch (ActivityNotFoundException | SecurityException unavailable) {
                page.toast("Player access unavailable here. Try a station instead.");
            }
        }
    }

    private void load(BbcStation b) {
        station = b;
        preview = null;
        header(b.name);
        LinearLayout actions = a.row();
        actions.addView(page.action("Stations","Choose another station",false,this::choose),page.weight());
        actions.addView(page.action("Refresh","Refresh recent tracks",true,() -> load(b)),page.weight());
        body.addView(actions);
        View loading = a.text("Checking BBC track credits…",15,MUTED,false);
        body.addView(loading,a.lp(-1,-2,0,16,0,0));
        http.getResponse(BbcRecent.url(b),
                (json,headers) -> BbcRecent.parse(json,BbcRecent.recent(headers,System.currentTimeMillis())),
                Collections.<BbcRecent>emptyList(), rows -> {
                    body.removeView(loading);
                    long time = System.currentTimeMillis();
                    if (rows == null || rows.isEmpty()) {
                        info(rows == null ? "Couldn’t reach the BBC track list. Try Refresh."
                                : "No recent music credits available. Try again after the next song.");
                        info("Mark live saves the current time on this phone, even if you rewound the radio.");
                        body.addView(page.action("Mark live","Mark live on " + b.name,false,() ->
                                page.saveCredit(Find.mark(b.station(),System.currentTimeMillis()))));
                        return;
                    }
                    String clock = DateTimeFormatter.ofPattern("HH:mm:ss",Locale.UK)
                            .withZone(ZoneId.of("Europe/London")).format(Instant.ofEpochMilli(time));
                    info("Checked at " + clock + " UK time. Rewound or delayed? Check earlier songs below. "
                            + "+ Playlist searches YouTube Music.");
                    for (BbcRecent row : rows) card(body,row.find(b,time),
                            row.timing,row.onAir);
                });
    }

    private void card(LinearLayout into, Find song, String label, boolean playing) {
        LinearLayout item = page.column();
        item.setPadding(a.dp(14),a.dp(13),a.dp(14),a.dp(10));
        item.setBackground(a.background(playing ? 0xff25351e : PANEL,16));
        item.addView(a.text(label,13,playing ? LIME : MUTED,true));
        item.addView(a.text(song.title,20,CREAM,true),a.lp(-1,-2,0,4,0,2));
        item.addView(a.text(song.artist,16,CREAM,false));
        LinearLayout buttons = a.row();
        buttons.addView(page.playlistButton(song),page.weight());
        Button save = page.action("Save find","Save find · " + song.title,false,() -> {});
        save.setOnClickListener(view -> {
            page.saveCredit(song);
            if (page.isSaved(song)) saved(save);
        });
        if (page.isSaved(song)) saved(save);
        buttons.addView(save,page.weight());
        item.addView(buttons,a.lp(-1,-2,0,8,0,0));
        into.addView(item,a.lp(-1,-2,0,6,0,4));
    }

    private void saved(Button button) {
        button.setText(R.string.live_track_saved);
        button.setContentDescription("Saved in Radar");
        button.setEnabled(false);
    }
}
