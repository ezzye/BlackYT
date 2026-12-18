// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.FrameLayout;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;

import uk.blackyt.app.RadarCatalogue.Episode;
import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.RadarStore.Show;
import uk.blackyt.app.RadarStore.ShowLink;
import uk.blackyt.app.RadarStore.Station;

import static uk.blackyt.app.MainActivity.CREAM;
import static uk.blackyt.app.MainActivity.LIME;
import static uk.blackyt.app.MainActivity.MUTED;
import static uk.blackyt.app.MainActivity.PANEL;
import static uk.blackyt.app.MainActivity.PANEL_LIGHT;

/** Native discovery and bookmarking. Only explicit Open actions launch a provider. */
@androidx.media3.common.util.UnstableApi
final class RadarPage {
    private static final int PAGE = 20;
    private final MainActivity a;
    private final RadarStore store;
    private final RadarForms forms;
    private final Consumer<String> search;
    private ScrollView scroll;
    private LinearLayout root, tabs, tools, layout;
    private FrameLayout shell;
    private RadarFinder finder;
    private RadarSchedule schedule;
    private RadarProgramme episodes, tracklist;
    private RadarPlaylist picker;
    private LiveRadio live;
    private final RadioJson recentFeed;
    private final RadarPlaylist.Lookup recording;
    private final Map<String,RadarPlaylist.Selection> selections = new java.util.LinkedHashMap<>();
    private final PlaylistStore playlists;
    private final ExecutorService searches;
    private Map<String,ShowLink> showStars = java.util.Collections.emptyMap();
    private int showLimit = PAGE;
    private Set<String> favourites;
    private boolean starredOnly, compact, showsCollapsed;
    private String openStation = "";
    private AlertDialog choice;
    private boolean saved;
    private int stationScroll, findScroll, limit = PAGE;
    private String expanded = "";
    private RadarLinks.Share pendingShare;
    private Toast feedback;
    private List<Find> finds;
    private List<Station> stations;

    RadarPage(MainActivity activity, Consumer<String> search, RadarStore store,
              PlaylistStore playlists, ExecutorService searches) {
        this(activity,search,store,playlists,searches,new RadioJson(),null);
    }

    RadarPage(MainActivity activity, Consumer<String> search, RadarStore store,
              PlaylistStore playlists, ExecutorService searches, RadioJson recentFeed,
              RadarPlaylist.Lookup recording) {
        this.recentFeed = recentFeed;
        this.recording = recording;
        this.playlists = playlists;
        this.searches = searches;
        a = activity;
        this.search = search;
        this.store = store;
        forms = new RadarForms(a, store, this);
    }

    View build() {
        shell = new FrameLayout(a);
        layout = column();
        layout.setPadding(a.dp(16), a.dp(8), a.dp(16), 0);
        LinearLayout head = a.row();
        head.addView(a.text("Music Radar", 27, CREAM, true), weight());
        Button add = action("＋ Add", "Add station or show", true, this::addMenu);
        add.setPadding(a.dp(14), a.dp(4), a.dp(14), a.dp(4));
        head.addView(add);
        layout.addView(head, a.lp(-1, -2, 0, 0, 0, 7));
        tabs = a.row();
        layout.addView(tabs, a.lp(-1, -2, 0, 0, 0, 7));
        tools = a.row();
        layout.addView(tools, a.lp(-1, -2, 0, 0, 0, 4));
        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        root = column();
        root.setPadding(0, 0, 0, a.dp(18));
        scroll.addView(root);
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        render(saved ? findScroll : stationScroll);
        shell.addView(layout, new FrameLayout.LayoutParams(-1,-1));
        return shell;
    }

    void detach() {
        selections.clear();
        dismissSchedule();
        dismissFinder();
        tools = null;
        layout = null;
        shell = null;
        if (scroll != null) {
            if (saved) findScroll = scroll.getScrollY();
            else stationScroll = scroll.getScrollY();
        }
        tabs = null;
        root = null;
        scroll = null;
    }

    void closeEditors() {
        dismissSchedule();
        dismissFinder();
        forms.close();
        if (choice != null) choice.dismiss();
        pendingShare = null;
    }

    void destroy() {
        closeEditors();
        if (feedback != null) feedback.cancel();
        detach();
    }

    void openSaved() { saved = true; findScroll = 0; }

    boolean back() {
        if (picker != null) {
            if (!picker.back()) finishPicker();
            return true;
        }
        if (live != null) {
            if (!live.back()) dismissSchedule();
            return true;
        }
        if (tracklist != null) { tracklist.close(); tracklist = null; pop(); return true; }
        if (episodes != null) { episodes.close(); episodes = null; pop(); return true; }
        if (schedule != null) { finishSchedule(); return true; }
        if (finder != null) { finishFinder(); return true; }
        if (saved) { switchSection(false); return true; }
        if (!expanded.isEmpty()) {
            expanded = "";
            render(scroll.getScrollY());
            return true;
        }
        if (compact && !openStation.isEmpty()) {
            openStation = "";
            render(scroll.getScrollY());
            return true;
        }
        if (starredOnly) { starredOnly = false; render(0); return true; }
        return false;
    }

    Bundle snapshot() {
        Bundle state = new Bundle();
        state.putBoolean("saved", saved);
        state.putInt("stations", !saved && scroll != null ? scroll.getScrollY() : stationScroll);
        state.putInt("finds", saved && scroll != null ? scroll.getScrollY() : findScroll);
        state.putInt("limit", limit);
        state.putString("expanded", expanded);
        state.putString("openStation", openStation);
        state.putBoolean("starredOnly", starredOnly);
        if (finder != null) state.putBundle("finder", finder.snapshot());
        if (schedule != null) state.putBundle("schedule", schedule.snapshot());
        if (episodes != null) state.putBundle("episodes",episodes.snapshot());
        if (tracklist != null) state.putBundle("tracks",tracklist.snapshot());
        if (live != null) state.putString("liveRadio",live.code());
        if (picker != null) state.putBundle("picker",picker.snapshot());
        state.putInt("showLimit",showLimit);
        state.putBoolean("showsCollapsed",showsCollapsed);
        state.putBundle("draft", forms.snapshot());
        if (pendingShare != null) state.putString("share", pendingShare.url);
        return state;
    }

    void restore(Bundle state) {
        if (state == null) return;
        saved = state.getBoolean("saved");
        stationScroll = state.getInt("stations");
        findScroll = state.getInt("finds");
        limit = state.getInt("limit", PAGE);
        expanded = state.getString("expanded", "");
        openStation = state.getString("openStation", "");
        starredOnly = state.getBoolean("starredOnly");
        showLimit = state.getInt("showLimit",PAGE);
        showsCollapsed = state.getBoolean("showsCollapsed");
        render(saved ? findScroll : stationScroll);
        if (state.getBundle("finder") != null) openFinder(state.getBundle("finder"));
        Bundle listing = state.getBundle("schedule");
        if (listing != null) {
            BbcStation bbc = BbcStation.fromPage(listing.getString("station",""));
            if (bbc != null) openSchedule(bbc,listing);
        }
        Bundle shows = state.getBundle("episodes"), tracks = state.getBundle("tracks");
        if (shows != null) {
            episodes = RadarProgramme.restore(a,this,shows);
            push(episodes.build(shows));
        }
        if (tracks != null) {
            tracklist = RadarProgramme.restore(a,this,tracks);
            push(tracklist.build(tracks));
        }
        if (state.containsKey("liveRadio")) openLive(state.getString("liveRadio",""));
        Bundle match = state.getBundle("picker");
        if (match != null) openPicker(RadarPlaylist.restore(match),match);
        if (state.getBundle("draft") != null) forms.open(state.getBundle("draft"));
        else if (state.containsKey("share")) receive(new RadarLinks.Share(state.getString("share"), "", ""));
    }

    private void switchSection(boolean showSaved) {
        if (saved) findScroll = scroll.getScrollY();
        else stationScroll = scroll.getScrollY();
        saved = showSaved;
        render(saved ? findScroll : stationScroll);
    }

    private void render(int y) {
        root.removeAllViews();
        try {
            stations = store.stations();
            finds = store.finds();
            favourites = store.favourites();
            compact = store.compact(stations.size());
            showStars = store.favouriteShows();
        } catch (IllegalStateException error) {
            root.addView(a.text(error.getMessage(), 15, CREAM, false));
            return;
        }
        tabs.removeAllViews();
        TextView browse = section("Stations · " + stations.size(), !saved && !starredOnly, () -> {
            if (starredOnly) {
                starredOnly = false;
                openStation = "";
                expanded = "";
                stationScroll = 0;
                saved = false;
                render(0);
            } else switchSection(false);
        });
        if (starredOnly) browse.setContentDescription("Show all stations");
        tabs.addView(browse,weight());
        TextView stars = section("★ Favourites",!saved && starredOnly,this::showFavourites);
        stars.setContentDescription("Show favourites, " + showStars.size() + " shows, " + favourites.size() + " stations");
        tabs.addView(stars,weight());
        tabs.addView(section("Saved finds · " + finds.size(), saved, () -> switchSection(true)), weight());
        tools.removeAllViews();
        tools.setVisibility(saved ? View.GONE : View.VISIBLE);
        if (saved) drawFinds();
        else drawStations();
        ScrollView current = scroll;
        current.post(() -> current.scrollTo(0, y));
    }

    private void drawStations() {
        drawStationTools();
        root.addView(action("Find live track","Find live track",true,() -> openLive("")),
                a.lp(-1,-2,0,4,0,6));
        if (starredOnly) drawFavouriteShows();
        if (!starredOnly && stations.isEmpty()) {
            root.addView(a.text("Add a station or a favourite show to get started.", 17, CREAM, true),
                    a.lp(-1, -2, 0, 18, 0, 12));
        }
        for (Station station : stations) {
            if (starredOnly && !favourites.contains(station.id)) continue;
            boolean row = compact && !openStation.equals(station.id);
            root.addView(row ? compactRow(station) : stationCard(station),
                    a.lp(-1, -2, 0, row ? 4 : 7, 0, row ? 2 : 4));
        }
        if (starredOnly) return;
        LinearLayout add = a.row();
        add.addView(action("Add station", "Add station", false, () -> forms.station(null, "", false)), weight());
        add.addView(action("Add show", "Add show", false, () -> chooseStation("")), weight());
        root.addView(add, a.lp(-1, -2, 0, 8, 0, 4));
        root.addView(section("Suggestions & removed stations", false, this::suggestions));
    }

    void showFavourites() {
        dismissSchedule();
        dismissFinder();
        saved = false;
        starredOnly = true;
        openStation = "";
        expanded = "";
        showLimit = PAGE;
        showsCollapsed = false;
        render(0);
    }

    private void drawFavouriteShows() {
        if (showStars.isEmpty() && favourites.isEmpty()) {
            root.addView(a.text("Keep your favourites here",21,CREAM,true),a.lp(-1,-2,2,20,2,8));
            root.addView(a.text("Tap ☆ beside a station or a show. Try Find shows to browse BBC schedules.",
                    15,MUTED,false),a.lp(-1,-2,2,0,2,12));
        }
        boolean canFold = !favourites.isEmpty() && showStars.size()>5;
        if (!canFold) showsCollapsed = false;
        if (!showStars.isEmpty()) {
            String label = "Favourite shows · " + showStars.size();
            TextView heading = a.text(label + (canFold ? showsCollapsed ? "  ▾" : "  ▴" : ""),16,LIME,true);
            if (canFold) {
                heading.setMinHeight(a.dp(48));
                heading.setGravity(Gravity.CENTER_VERTICAL);
                heading.setContentDescription((showsCollapsed ? "Expand" : "Collapse") + " favourite shows");
                heading.setOnClickListener(v -> { showsCollapsed = !showsCollapsed; render(0); });
                a.touchFeedback(heading,10);
            }
            root.addView(heading,a.lp(-1,-2,3,8,3,4));
        }
        if (!showsCollapsed) {
            int i = 0;
            for (ShowLink link : showStars.values()) {
                if (i++ >= showLimit) break;
                root.addView(showRow(link,() -> render(scroll.getScrollY())),a.lp(-1,-2,0,5,0,1));
            }
            if (showStars.size() > showLimit) root.addView(action("More shows","More favourite shows",false,() -> {
                showLimit += PAGE;
                render(scroll.getScrollY());
            }));
        }
        if (!favourites.isEmpty()) root.addView(a.text("Favourite stations · " + favourites.size(),16,LIME,true),
                a.lp(-1,-2,3,12,3,4));
    }

    Map<String,ShowLink> favouriteShows() { return java.util.Collections.unmodifiableMap(showStars); }

    private void toggleShow(ShowLink link, Runnable changed) {
        boolean on = store.toggleShow(link);
        showStars = store.favouriteShows();
        changed.run();
        toast((on ? "Added to favourites · " : "Removed from favourites · ") + link.name);
    }

    ImageButton showStar(ShowLink link, Runnable changed) {
        boolean pinned = showStars.containsKey(link.key);
        String type = link.episode ? "episode " : "show ";
        ImageButton button = a.iconButton(pinned ? R.drawable.ic_radar_starred : R.drawable.ic_radar_star,
                (pinned ? "Unfavourite " : "Favourite ") + type + link.name,pinned ? LIME : MUTED);
        button.setSelected(pinned);
        button.setOnClickListener(v -> run(() -> toggleShow(link,changed)));
        return button;
    }

    View showRow(ShowLink link, Runnable changed) {
        LinearLayout row = a.row();
        row.setPadding(a.dp(10),a.dp(6),a.dp(6),a.dp(6));
        row.setBackground(a.background(PANEL,14));
        LinearLayout info = column();
        info.setMinimumHeight(a.dp(57));
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.addView(a.text(link.name,16,CREAM,true));
        String target = !RadioProgramme.series(link).isEmpty() ? "Episodes ›"
                : RadioProgramme.fromPage(link.page) != null ? "Tracklist ›" : link.episode ? "Episode only ↗" : "Show ↗";
        info.addView(a.text(link.station + "  ·  " + target,13,MUTED,false),a.lp(-1,-2,0,2,0,0));
        info.setContentDescription("Open " + (link.episode ? "episode " : "show ") + link.name + " · "
                + link.station + " · " + RadarLinks.host(link.page));
        info.setOnClickListener(v -> openShow(link));
        a.touchFeedback(info,10);
        row.addView(info,weight());
        row.addView(showStar(link,changed));
        return row;
    }

    private void drawStationTools() {
        tools.addView(findButton("Find stations","Find stations and shows",R.drawable.ic_nav_search,
                () -> openFinder(null)),weight());
        tools.addView(findButton("Find shows","Find shows",R.drawable.ic_radar_schedule,
                () -> openFinder(RadarFinder.shows())),weight());
        ImageButton mode = a.iconButton(compact ? R.drawable.ic_radar_cards : R.drawable.ic_radar_rows,
                compact ? "Show station cards" : "Use compact station list", CREAM);
        mode.setBackground(a.background(PANEL,13));
        mode.setOnClickListener(v -> {
            store.setCompact(!compact);
            openStation = "";
            expanded = "";
            render(0);
        });
        tools.addView(mode);
    }

    private Button findButton(String label, String description, int icon, Runnable click) {
        Button find = action(label,description,false,click);
        find.setBackground(a.background(PANEL,13));
        if (a.getResources().getConfiguration().screenWidthDp >= 360) {
            find.setCompoundDrawablesWithIntrinsicBounds(icon,0,0,0);
            find.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(LIME));
            find.setCompoundDrawablePadding(a.dp(4));
            find.setPadding(a.dp(9),a.dp(3),a.dp(6),a.dp(3));
        }
        return find;
    }

    private ImageButton star(Station s) {
        boolean pinned = favourites.contains(s.id);
        ImageButton star = a.iconButton(pinned ? R.drawable.ic_radar_starred : R.drawable.ic_radar_star,
                (pinned ? "Unfavourite " : "Favourite ") + s.name, pinned ? LIME : MUTED);
        star.setSelected(pinned);
        star.setOnClickListener(v -> run(() -> {
            boolean on = store.toggleFavourite(s.id);
            render(scroll.getScrollY());
            toast((on ? "Added to favourites · " : "Removed from favourites · ") + s.name);
        }));
        return star;
    }

    private View compactRow(Station s) {
        LinearLayout row = a.row();
        row.setTag("station:" + s.id);
        row.setBackground(a.background(PANEL,14));
        row.setPadding(a.dp(4),a.dp(6),a.dp(7),a.dp(6));
        row.addView(star(s));
        LinearLayout info = column();
        info.setMinimumHeight(a.dp(48));
        info.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = a.text(s.name,16,CREAM,true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(name);
        String detail = s.shows.isEmpty() ? (s.note.isEmpty() ? RadarLinks.host(s.live) : s.note)
                : s.shows.get(0).name + (s.shows.size()>1 ? "  +" + (s.shows.size()-1) : "");
        TextView note = a.text(detail,13,MUTED,false);
        note.setMaxLines(1);
        note.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(note);
        info.setContentDescription("Expand " + s.name + " · " + detail);
        info.setOnClickListener(v -> {
            openStation = s.id; expanded = "";
            render(0);
            scrollTo(root.findViewWithTag("station:" + s.id));
        });
        a.touchFeedback(info,10);
        row.addView(info, weight());
        String title = s.live.isEmpty() ? "Catch-up" : s.unsigned() ? "Open" : "Live";
        Button launch = external(title,s.name,s.live.isEmpty() ? s.shows.get(0).page : s.live,false);
        launch.setTextColor(LIME);
        launch.setPadding(a.dp(12),0,a.dp(12),0);
        BbcStation bbc = BbcStation.fromPage(s.live);
        if (bbc != null && a.getResources().getConfiguration().screenWidthDp >= 360) {
            ImageButton calendar = a.iconButton(R.drawable.ic_radar_schedule,"Schedule · " + s.name,CREAM);
            calendar.setOnClickListener(v -> openSchedule(bbc,null));
            row.addView(calendar);
        }
        row.addView(launch);
        row.addView(more("Manage " + s.name,() -> stationMenu(s)));
        return row;
    }

    private void openFinder(Bundle state) {
        if (stations == null) { toast("The station list could not be read."); return; }
        dismissSchedule();
        dismissFinder();
        finder = new RadarFinder(a,this,store,forms);
        shell.addView(finder.build(state), new FrameLayout.LayoutParams(-1,-1));
        layout.setVisibility(View.GONE);
    }

    private void dismissFinder() {
        if (finder == null) return;
        finder.close();
        finder = null;
        shell.removeViewAt(1);
        layout.setVisibility(View.VISIBLE);
    }

    void finishFinder() {
        if (finder == null) return;
        String last = finder.lastAdded();
        dismissFinder();
        if (!last.isEmpty()) reveal(last,null);
        else render(scroll.getScrollY());
    }

    private Button scheduleButton(Station s, BbcStation bbc) {
        return action("Schedule","Schedule · " + s.name,false,() -> openSchedule(bbc,null));
    }

    void openLive(String code) {
        dismissSchedule();
        dismissFinder();
        live = new LiveRadio(a,this,recentFeed);
        push(live.build(code));
    }

    void openSchedule(BbcStation bbc, Bundle state) {
        dismissSchedule();
        schedule = new RadarSchedule(a,this,bbc);
        push(schedule.build(state));
    }

    private void dismissSchedule() {
        if (picker != null) { picker.close(); picker = null; pop(); }
        if (tracklist != null) { tracklist.close(); tracklist = null; pop(); }
        if (episodes != null) { episodes.close(); episodes = null; pop(); }
        if (live != null) { live.close(); live = null; pop(); }
        if (schedule == null) return;
        schedule.close();
        schedule = null;
        pop();
    }

    private void push(View view) {
        shell.getChildAt(shell.getChildCount()-1).setVisibility(View.GONE);
        shell.addView(view,new FrameLayout.LayoutParams(-1,-1));
    }

    private void pop() {
        shell.removeViewAt(shell.getChildCount()-1);
        shell.getChildAt(shell.getChildCount()-1).setVisibility(View.VISIBLE);
    }

    void openShow(ShowLink link) {
        if (!RadioProgramme.series(link).isEmpty()) {
            episodes = new RadarProgramme(a,this,link,null);
            push(episodes.build(null));
        } else {
            RadioProgramme.Episode episode = RadioProgramme.fromPage(link.page);
            if (episode == null) openPage(link.page);
            else openTracklist(episode);
        }
    }

    void openTracklist(RadioProgramme.Episode episode) {
        tracklist = new RadarProgramme(a,this,null,episode);
        push(tracklist.build(null));
    }

    private String creditKey(Find find) { return find.artist.length() + ":" + find.artist + find.title; }

    RadarPlaylist.Selection selection(Find f) { return selections.get(creditKey(f)); }

    void remember(Find f, RadarPlaylist.Selection choice) {
        selections.put(creditKey(f),choice);
        if (selections.size() > 40) selections.remove(selections.keySet().iterator().next());
    }

    Button playlistButton(Find f) {
        Button add = action("＋ Playlist","Add to playlist · " + f.title + " by " + f.artist,false,
                () -> openPicker(f,null));
        add.setTextColor(LIME);
        return add;
    }

    private void openPicker(Find find, Bundle state) {
        if (tracklist != null) tracklist.hideKeyboard();
        picker = recording == null ? new RadarPlaylist(a,this,playlists,searches,find)
                : new RadarPlaylist(a,this,playlists,searches,find,recording);
        push(picker.build(state));
    }

    void finishPicker() {
        if (picker == null) return;
        picker.close();
        picker = null;
        pop();
        if (tracklist != null) tracklist.resume();
    }

    private Button catchUp(Station station, Show show, boolean primary) {
        ShowLink link = new ShowLink(station,show);
        String action = !BbcProgramme.series(link).isEmpty() ? "Episodes"
                : RadioProgramme.fromPage(link.page) != null ? "Tracklist" : "";
        return action.isEmpty() ? external("Catch-up",show.name,show.page,primary)
                : action(action,action + " · " + show.name,primary,() -> openShow(link));
    }

    void finishSchedule() {
        dismissSchedule();
        if (finder != null) finder.resume();
        else render(scroll.getScrollY());
    }

    void updateScheduleTime() {
        if (schedule != null) schedule.updateTime();
    }

    private View stationCard(Station s) {
        LinearLayout card = panel();
        card.setTag("station:" + s.id);
        LinearLayout top = a.row();
        RadarArtwork sleeve = new RadarArtwork(a, s.id);
        int size = a.getResources().getConfiguration().screenWidthDp <= 360 ? 43 : 53;
        top.addView(sleeve, a.lp(a.dp(size), a.dp(size), 0, 0, 10, 0));
        LinearLayout names = column();
        boolean hasShow = !s.shows.isEmpty();
        String band = hasShow ? s.name : RadarLinks.host(s.live);
        TextView label = a.text(band.toUpperCase(Locale.ROOT), 12, sleeve.accent(), true);
        label.setLetterSpacing(0.075f);
        names.addView(label);
        names.addView(a.text(hasShow ? s.shows.get(0).name : s.name, 19, CREAM, true),
                a.lp(-1, -2, 0, 2, 0, 0));
        if (!s.note.isEmpty()) names.addView(a.text(s.note, 13, MUTED, false), a.lp(-1, -2, 0, 3, 0, 0));
        top.addView(names, weight());
        top.addView(star(s));
        top.addView(more("Manage " + s.name, () -> stationMenu(s)));
        card.addView(top);
        LinearLayout buttons = a.row();
        if (!s.live.isEmpty()) buttons.addView(external(s.unsigned() ? "Open station" : "Live", s.name, s.live, true), weight());
        BbcStation bbc = BbcStation.fromPage(s.live);
        if (bbc != null && !hasShow) buttons.addView(scheduleButton(s,bbc), weight());
        if (hasShow) buttons.addView(catchUp(s,s.shows.get(0),s.live.isEmpty()), weight());
        if (s.unsigned()) buttons.addView(action("Save track link", "Save track link from " + s.name, false,
                () -> forms.track(s.name, "", "", "", false, true)), weight());
        else if (!s.live.isEmpty()) buttons.addView(action("Mark live", "Mark live on " + s.name, false,
                () -> quickSave(Find.mark(s, System.currentTimeMillis()))), weight());
        card.addView(buttons, a.lp(-1, -2, 0, 10, 0, 0));
        if (bbc != null) card.addView(action("Find live track","Recent tracks · " + s.name,
                false,() -> openLive(bbc.code)),a.lp(-1,-2,0,7,0,0));
        if (bbc != null && hasShow) card.addView(scheduleButton(s,bbc), a.lp(-1,-2,0,7,0,0));
        if (!s.tracks.isEmpty()) card.addView(external("Station playlist", s.name, s.tracks, false), a.lp(-1, -2, 0, 7, 0, 0));
        for (int j=0; j<s.shows.size(); j++) {
            Show show = s.shows.get(j);
            if (j > 0) {
                LinearLayout row = a.row();
                row.setTag("show:" + show.id);
                row.addView(a.text(show.name, 17, CREAM, true), weight());
                row.addView(more("Manage show " + show.name, () -> showMenu(s, show)));
                card.addView(row, a.lp(-1, -2, 0, 12, 0, 0));
                card.addView(catchUp(s,show,false), a.lp(-1, -2, 0, 4, 0, 0));
            }
            episode(card, s, show, sleeve.accent());
        }
        if (compact) card.addView(action("Collapse", "Collapse " + s.name, false, () -> {
            openStation = ""; expanded = ""; render(scroll.getScrollY());
        }), a.lp(-1,-2,0,7,0,0));
        return card;
    }

    private void episode(LinearLayout card, Station station, Show show, int accent) {
        Episode e = RadarCatalogue.example(show);
        if (!NtsProgramme.series(show.page).isEmpty()) {
            Button episodes = action("Browse episodes","Episodes · "+show.name,false,
                    () -> openShow(new ShowLink(station,show)));
            episodes.setTextColor(LIME);
            card.addView(episodes,a.lp(-1,-2,0,7,0,0));
        }
        if (!show.tracks.isEmpty()) card.addView(external("Tracklist", show.name, show.tracks, false),
                a.lp(-1, -2, 0, 6, 0, 0));
        if (e == null) return;
        boolean shown = expanded.equals(show.id);
        String title = (e.selections.length == 0 ? "Episode" : "Track picks") + " · " + e.date;
        TextView toggle = a.text(title + (shown ? "    −" : "    ＋"), 14, accent, true);
        toggle.setGravity(Gravity.CENTER_VERTICAL);
        toggle.setMinHeight(a.dp(48));
        toggle.setContentDescription((shown ? "Hide " : "Show ") + title + " for " + show.name);
        toggle.setOnClickListener(v -> {
            expanded = shown ? "" : show.id;
            int top = card.getTop();
            render(shown ? scroll.getScrollY() : Math.max(0, top - a.dp(6)));
        });
        a.touchFeedback(toggle, 10);
        card.addView(toggle, a.lp(-1, -2, 3, 0, 0, 0));
        if (!shown) return;
        String label = station.name + " · " + show.name + " · " + e.date;
        String copy = e.selections.length == 0 ? "No tracklist confirmed. Mark the elapsed time so you can return to this mix."
                : "A few selections from this episode. Tap Full tracklist to see more.";
        card.addView(a.text(copy, 13, MUTED, false));
        for (String[] song : e.selections) {
            Find candidate = new Find(null, label, e.url, song[0], song[1], "", "", System.currentTimeMillis(), false);
            boolean already = isSaved(candidate);
            LinearLayout row = a.row();
            LinearLayout description = column();
            description.addView(a.text(song[1], 15, CREAM, true));
            description.addView(a.text(song[0], 13, MUTED, false));
            card.addView(description,a.lp(-1,-2,3,10,3,0));
            row.addView(playlistButton(candidate),weight());
            if (already) row.addView(action("✓ Saved", "View saved finds for " + song[1], false, () -> switchSection(true)),weight());
            else row.addView(action("Save track", "Save track " + song[1] + " by " + song[0], false,
                    () -> quickSave(new Find(null, label, e.url, song[0], song[1], "", "", System.currentTimeMillis(), false))),weight());
            card.addView(row, a.lp(-1, -2, 0, 9, 0, 0));
        }
        LinearLayout actions = a.row();
        RadioProgramme.Episode archive = RadioProgramme.fromPage(e.url);
        actions.addView(archive == null
                ? external(e.selections.length == 0 ? "Episode" : "Full tracklist",show.name,e.url,false)
                : action("Full tracklist","Full tracklist · "+show.name,false,() -> openTracklist(archive)),weight());
        actions.addView(action("Mark time", "Mark episode time for " + show.name, false,
                () -> forms.track(label, e.url, "", "", true, false)), weight());
        card.addView(actions, a.lp(-1, -2, 0, 10, 0, 4));
    }

    private void drawFinds() {
        if (finds.isEmpty()) {
            root.addView(a.text("Keep a song for later", 21, CREAM, true), a.lp(-1, -2, 0, 19, 0, 7));
            root.addView(a.text("Open a show’s track picks to save a tune. If you don’t know the name, mark live radio or save a note.", 15, MUTED, false));
            root.addView(action("Browse stations", "Browse stations", true, () -> switchSection(false)),
                    a.lp(-1, -2, 0, 17, 0, 0));
            return;
        }
        root.addView(a.text("Links and notes stay on this phone. Check the mix before adding it to a playlist.", 13, MUTED, false));
        SimpleDateFormat clock = new SimpleDateFormat("d MMM yyyy · HH:mm:ss z", Locale.UK);
        clock.setTimeZone(TimeZone.getTimeZone("Europe/London"));
        for (int i=0; i<Math.min(limit, finds.size()); i++) {
            Find f = finds.get(i);
            LinearLayout card = panel();
            LinearLayout head = a.row();
            head.addView(a.text(f.label, 13, LIME, true), weight());
            head.addView(more("Manage find " + findName(f), () -> findMenu(f)));
            card.addView(head);
            card.addView(a.text(findName(f), 19, CREAM, true));
            if (!f.artist.isEmpty() && !f.title.isEmpty()) card.addView(a.text(f.artist, 15, CREAM, false));
            if (!f.note.isEmpty()) card.addView(a.text(f.note, 15, CREAM, false), a.lp(-1, -2, 0, 4, 0, 0));
            String stamp = (f.offset.isEmpty() ? "" : "At " + f.offset + " · ") + clock.format(new Date(f.time));
            card.addView(a.text(stamp, 13, MUTED, false), a.lp(-1, -2, 0, 5, 0, 0));
            if (!f.artist.isEmpty() && !f.title.isEmpty())
                card.addView(playlistButton(f),a.lp(-1,-2,3,8,3,0));
            if (!f.query().isEmpty()) {
                LinearLayout lookup = a.row();
                lookup.addView(action("Find in BRC", "Find in BRC: " + f.query(), true, () -> search.accept(f.query())), weight());
                lookup.addView(external("Spotify", "Search Spotify for " + f.query(), RadarLinks.spotify(f.query()), false), weight());
                card.addView(lookup, a.lp(-1, -2, 0, 10, 0, 0));
            }
            LinearLayout links = a.row();
            RadioProgramme.Episode episode = RadioProgramme.fromPage(f.url);
            if (episode != null) links.addView(action("Tracklist","Reopen tracklist · " + findName(f),false,
                    () -> openTracklist(episode)),weight());
            if (!f.url.isEmpty()) links.addView(external("Source", f.label, f.url, false), weight());
            links.addView(action(f.query().isEmpty() ? "Add details" : "Edit", "Edit find " + findName(f), false, () -> forms.edit(f)), weight());
            card.addView(links, a.lp(-1, -2, 0, 7, 0, 0));
            root.addView(card, a.lp(-1, -2, 0, 9, 0, 3));
        }
        if (finds.size() > limit)
            root.addView(action("More finds", "Show more saved finds", false, () -> {
                limit += PAGE; render(scroll.getScrollY());
            }));
    }

    private static String findName(Find f) {
        if (!f.title.isEmpty()) return f.title;
        if (!f.artist.isEmpty()) return f.artist;
        if (f.live) return "Live moment";
        if (!f.offset.isEmpty()) return "Episode moment";
        if (!BbcProgramme.episodeId(f.url).isEmpty()) return "BBC episode";
        if (NtsProgramme.fromPage(f.url) != null) return "NTS episode";
        if (RadarLinks.isUnsignedTrack(f.url))
            return Uri.parse(f.url).getLastPathSegment().replace('-', ' ');
        return "Saved find";
    }

    private void addMenu() {
        new Menu("Add to Music Radar")
                .add("Find stations", () -> openFinder(null))
                .add("Find shows", () -> openFinder(RadarFinder.shows()))
                .add("BBC Sounds", () -> openFinder(RadarFinder.bbc()))
                .add("Add station", () -> forms.station(null, "", false))
                .add("Add show", () -> chooseStation(""))
                .add("Save a track or note", () -> forms.track("Music Radar", "", "", "", false, false))
                .add("Suggestions & removed stations", this::suggestions).show();
    }

    private void chooseStation(String url) {
        if (stations.size() > 6) { openFinder(RadarFinder.forShow(url)); return; }
        Menu menu = new Menu("Which station carries this show?");
        for (Station s : stations) menu.add(s.name, () -> addShow(s,url));
        menu.add("＋ New station and show", () -> forms.station(null, url, true)).show();
    }

    void addShow(Station station, String url) {
        BbcStation bbc = BbcStation.fromPage(station.live);
        if (bbc == null || !url.isEmpty()) { forms.show(station,null,url); return; }
        new Menu("Add a show on " + station.name)
                .add("Browse schedule",() -> openSchedule(bbc,null))
                .add("Enter show link",() -> forms.show(station,null,"")).show();
    }

    private void suggestions() {
        List<Station> options = RadarCatalogue.starters();
        options.add(RadarCatalogue.miSoul());
        Menu menu = new Menu("Choose a station or archive show");
        for (Station preset : options) {
            Station found = null;
            for (Station s : stations) if (s.id.equals(preset.id)
                    || RadarLinks.key(s.live).equals(RadarLinks.key(preset.live))) { found = s; break; }
            if (found == null) {
                menu.add(preset.name, () -> { store.putStation(preset); stationSaved(preset.id, "Station added"); });
            } else {
                for (Show show : preset.shows) suggestShow(menu, found, show);
                if (preset.id.equals("nts")) suggestShow(menu, found, RadarCatalogue.garage());
            }
        }
        if (menu.actions.isEmpty()) toast("All suggestions are already on Radar");
        else menu.show();
    }

    private void suggestShow(Menu menu, Station station, Show show) {
        for (Station item : stations) for (Show current : item.shows)
            if (current.id.equals(show.id) || RadarLinks.key(current.page).equals(RadarLinks.key(show.page))) return;
        menu.add(station.name + " · " + show.name, () -> {
            store.putShow(station.id, show);
            stationSaved(station.id, "Show added");
        });
    }

    private void stationMenu(Station s) {
        Menu menu = new Menu(s.name);
        BbcStation bbc = BbcStation.fromPage(s.live);
        String webpage = RadarCatalogue.schedulePage(s.live);
        if (bbc != null) menu.add("Schedule",() -> openSchedule(bbc,null));
        else if (!webpage.isEmpty()) menu.add("Schedule ↗",() -> openPage(webpage));
        menu.add("Add show", () -> addShow(s,""));
        menu.add("Save a track or note", () -> forms.track(s.name, s.live, "", "", false, false));
        if (!s.shows.isEmpty()) showOptions(menu, s, s.shows.get(0));
        menu.add("Edit station", () -> forms.station(s, "", false));
        if (!stations.get(0).id.equals(s.id)) menu.add("Move to top", () -> {
            store.changeStation(s.id, true); stationSaved(s.id, "Moved to top");
        });
        menu.add("Remove station", () -> confirm("Remove " + s.name + " and its shows?",
                "Your saved finds and favourite show links will stay on this phone.", () -> {
                    store.changeStation(s.id, false); render(scroll.getScrollY());
                }));
        menu.show();
    }

    private void showMenu(Station s, Show show) {
        Menu menu = new Menu(show.name);
        showOptions(menu, s, show);
        menu.show();
    }

    private void showOptions(Menu menu, Station s, Show show) {
        ShowLink link = new ShowLink(s,show);
        menu.add((showStars.containsKey(link.key) ? "Unfavourite show · " : "Favourite show · ") + show.name,
                () -> toggleShow(link,() -> render(scroll.getScrollY())));
        menu.add("Mark episode time", () -> forms.track(s.name + " · " + show.name, show.page, "", "", true, false));
        if (!s.shows.get(0).id.equals(show.id)) menu.add("Make first show", () -> {
            store.preferShow(s.id, show.id);
            stationSaved(s.id, "First show updated");
        });
        menu.add("Edit show · " + show.name, () -> forms.show(s, show, ""));
        menu.add("Remove show · " + show.name, () -> confirm("Remove " + show.name + "?",
                "Your saved finds and favourite show links will stay on this phone.", () -> {
                    store.removeShow(s.id, show.id); render(scroll.getScrollY());
                }));
    }

    private void findMenu(Find f) {
        new Menu(findName(f)).add("Edit details", () -> forms.edit(f))
                .add("Remove find", () -> confirm("Remove this find?", findName(f), () -> {
                    store.removeFind(f.id); render(scroll.getScrollY());
                })).show();
    }

    void receive(RadarLinks.Share shared) {
        closeEditors();
        if (shared.url.isEmpty()) {
            forms.track("Shared tracklist", "", shared.artist, shared.title, false, false);
            return;
        }
        if (RadarLinks.isUnsignedTrack(shared.url)) {
            forms.track(RadarCatalogue.UNSIGNED, shared.url, shared.artist, shared.title, false, true);
            return;
        }
        if (stations == null) return;
        String host = RadarLinks.host(shared.url);
        Menu menu = new Menu("From " + host);
        if (RadarLinks.showKey(shared.url).startsWith("bbc:"))
            menu.add("Browse episodes",() -> openShow(new ShowLink("BBC","BBC Sounds",shared.url,false)));
        if (!NtsProgramme.series(shared.url).isEmpty())
            menu.add("Browse episodes",() -> openShow(new ShowLink("NTS","NTS",shared.url,false)));
        RadioProgramme.Episode episode = RadioProgramme.fromPage(shared.url);
        if (episode != null) menu.add("View tracklist",() -> openTracklist(episode));
        BbcStation found = BbcStation.fromPage(shared.url);
        if (found != null) {
            if (BbcStation.pageDate(shared.url) == null)
                menu.add("Find live track on " + found.name,() -> openLive(found.code));
            menu.add("Browse " + found.name + " schedule",() -> {
                java.time.LocalDate date = BbcStation.pageDate(shared.url);
                Bundle listing = new Bundle();
                if (date != null) listing.putLong("day",date.toEpochDay());
                openSchedule(found,listing);
            });
            Station existing = StationSearch.byPage(stations).get(found.live);
            if (existing != null) menu.add("View " + existing.name, () -> reveal(existing.id, null));
            else menu.add("Add " + found.name, () -> {
                Station candidate = found.station();
                store.putStation(candidate);
                stationSaved(candidate.id, "Station added");
            });
        }
        if (stations.size() <= 6 && found == null) for (Station s : stations) {
            if (!s.live.isEmpty() && RadarLinks.host(s.live).equals(host))
                menu.add("Add show on " + s.name, () -> forms.show(s, null, shared.url));
        }
        if (found == null) menu.add("Favourite show",() -> favouritePage(shared.url));
        menu.add("Add station", () -> forms.station(null, shared.url, false));
        menu.add("Add show", () -> chooseStation(shared.url));
        menu.add("Save track or episode", () -> forms.sharedPage(host, shared.url));
        pendingShare = shared;
        menu.show();
    }

    private void favouritePage(String url) {
        String key = RadarLinks.showKey(url);
        if (showStars.containsKey(key)) {
            showFavourites();
            toast("Already in favourites");
            return;
        }
        for (Station s : stations) for (Show show : s.shows) {
            if (RadarLinks.showKey(show.page).equals(key)) {
                forms.favouriteShow(show.page,show.name,s.name);
                return;
            }
        }
        String host = RadarLinks.host(url);
        String name = "";
        for (Station s : stations) if (!s.live.isEmpty() && RadarLinks.host(s.live).equals(host)) {
            if (!name.isEmpty()) { name = ""; break; }
            name = s.name;
        }
        if (key.startsWith("bbc:")) name = "BBC Sounds";
        forms.favouriteShow(url,"",name);
    }

    void stationSaved(String id, String message) {
        reveal(id, null);
        toast(message);
    }

    void reveal(String id, Show show) {
        dismissFinder();
        starredOnly = false;
        saved = false;
        openStation = id;
        expanded = "";
        render(0);
        View target = show == null ? null : root.findViewWithTag("show:" + show.id);
        scrollTo(target != null ? target : root.findViewWithTag("station:" + id));
    }

    private void scrollTo(View target) {
        if (target == null) return;
        ScrollView current = scroll;
        current.post(() -> {
            if (current != scroll || !target.isAttachedToWindow()) return;
            android.graphics.Rect rect = new android.graphics.Rect();
            target.getDrawingRect(rect);
            current.offsetDescendantRectToMyCoords(target, rect);
            current.scrollTo(0, Math.max(0, rect.top - a.dp(4)));
        });
    }

    void findSaved(Find f, boolean edit) {
        Find result = store.putFind(f);
        saved = true;
        render(edit ? scroll.getScrollY() : 0);
        toast(result != f ? "Already in Saved finds" : edit ? "Find updated" : "Saved on this phone");
    }

    boolean isSaved(Find find) {
        if (finds == null) return false;
        boolean unsigned = RadarLinks.isUnsignedTrack(find.url);
        for (Find other : finds) {
            if (find.id.equals(other.id)) return true;
            if (!unsigned && (!find.artist.equalsIgnoreCase(other.artist) || !find.title.equalsIgnoreCase(other.title))) continue;
            if (find.sameAs(other)) return true;
        }
        return false;
    }

    void saveCredit(Find f) {
        run(() -> {
            quickSave(f);
            if (tracklist != null && picker == null) tracklist.resume();
        });
    }

    void quickSave(Find f) {
        Find result = store.putFind(f);
        render(scroll.getScrollY());
        toast(result != f ? "Already in Saved finds" : f.live
                ? "Time saved for " + f.label + ". Add a clue in Saved finds." : f.query().isEmpty()
                ? "Episode saved in Saved finds" : "Track saved in Saved finds");
    }

    void toast(String message) {
        if (feedback != null) feedback.cancel();
        feedback = Toast.makeText(a, message, Toast.LENGTH_SHORT);
        feedback.show();
    }

    private void run(Runnable action) {
        try { action.run(); }
        catch (IllegalArgumentException | IllegalStateException invalid) { toast(invalid.getMessage()); }
    }

    private void confirm(String title, String message, Runnable onRemove) {
        choice = new AlertDialog.Builder(a).setTitle(title).setMessage(message)
                .setNegativeButton("Cancel", null).setPositiveButton("Remove", (d, which) -> run(onRemove)).show();
    }

    private final class Menu {
        final String title;
        final ArrayList<String> labels = new ArrayList<>();
        final ArrayList<Runnable> actions = new ArrayList<>();
        Menu(String title) { this.title = title; }
        Menu add(String label, Runnable action) { labels.add(label); actions.add(action); return this; }
        void show() {
            AlertDialog opened = new AlertDialog.Builder(a).setTitle(title)
                    .setItems(labels.toArray(new String[0]), (d, which) -> {
                        pendingShare = null; run(actions.get(which));
                    }).setNegativeButton("Cancel", null).show();
            choice = opened;
            opened.setOnDismissListener(d -> {
                if (choice == opened) { choice = null; pendingShare = null; }
            });
        }
    }

    Button external(String title, String name, String url, boolean primary) {
        return action(title + " ↗", title + " · " + name + " · " + RadarLinks.host(url), primary,
                () -> openPage(url));
    }

    void openPage(String url) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(RadarLinks.url(url)))
                    .addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException unavailable) {
            toast("No app could open this web page.");
        }
    }

    Button action(String label, String description, boolean primary, Runnable click) {
        Button b = a.button(label, primary);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setTextSize(14);
        b.setPadding(a.dp(5), a.dp(4), a.dp(5), a.dp(4));
        b.setContentDescription(description);
        b.setOnClickListener(v -> run(click));
        return b;
    }

    TextView section(String label, boolean selected, Runnable click) {
        TextView tab = a.text(label, 14, selected ? LIME : CREAM, true);
        tab.setGravity(Gravity.CENTER);
        tab.setMinHeight(a.dp(48));
        tab.setSelected(selected);
        tab.setBackground(a.background(selected ? 0xff26341d : PANEL_LIGHT, 12));
        tab.setOnClickListener(v -> run(click));
        a.touchFeedback(tab, 12);
        return tab;
    }

    private ImageButton more(String description, Runnable click) {
        ImageButton more = a.iconButton(R.drawable.ic_more, description, MUTED);
        more.setOnClickListener(v -> run(click));
        return more;
    }

    LinearLayout column() {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    private LinearLayout panel() {
        LinearLayout card = column();
        card.setBackground(a.background(PANEL, 18));
        int p = a.dp(13);
        card.setPadding(p, p, p, a.dp(10));
        return card;
    }

    LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        p.setMargins(a.dp(3), 0, a.dp(3), 0);
        return p;
    }
}
