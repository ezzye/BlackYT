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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.function.Consumer;

import uk.blackyt.app.RadarCatalogue.Episode;
import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.RadarStore.Show;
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
    private LinearLayout root, tabs;
    private AlertDialog choice;
    private boolean saved;
    private int stationScroll, findScroll, limit = PAGE;
    private String expanded = "";
    private RadarLinks.Share pendingShare;
    private Toast feedback;
    private List<Find> finds;
    private List<Station> stations;

    RadarPage(MainActivity activity, Consumer<String> search) {
        a = activity;
        this.search = search;
        store = new RadarStore(activity);
        forms = new RadarForms(a, store, this);
    }

    View build() {
        LinearLayout layout = column();
        layout.setPadding(a.dp(16), a.dp(8), a.dp(16), 0);
        LinearLayout head = a.row();
        head.addView(a.text("Music Radar", 27, CREAM, true), weight());
        Button add = action("＋ Add", "Add station or show", true, this::addMenu);
        add.setPadding(a.dp(14), a.dp(4), a.dp(14), a.dp(4));
        head.addView(add);
        layout.addView(head, a.lp(-1, -2, 0, 0, 0, 7));
        tabs = a.row();
        layout.addView(tabs, a.lp(-1, -2, 0, 0, 0, 8));
        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        root = column();
        root.setPadding(0, 0, 0, a.dp(18));
        scroll.addView(root);
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        render(saved ? findScroll : stationScroll);
        return layout;
    }

    void detach() {
        if (scroll != null) {
            if (saved) findScroll = scroll.getScrollY();
            else stationScroll = scroll.getScrollY();
        }
        tabs = null;
        root = null;
        scroll = null;
    }

    void closeEditors() {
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
        if (saved) { switchSection(false); return true; }
        if (!expanded.isEmpty()) {
            expanded = "";
            render(scroll.getScrollY());
            return true;
        }
        return false;
    }

    Bundle snapshot() {
        Bundle state = new Bundle();
        state.putBoolean("saved", saved);
        state.putInt("stations", !saved && scroll != null ? scroll.getScrollY() : stationScroll);
        state.putInt("finds", saved && scroll != null ? scroll.getScrollY() : findScroll);
        state.putInt("limit", limit);
        state.putString("expanded", expanded);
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
        render(saved ? findScroll : stationScroll);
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
        } catch (IllegalStateException error) {
            root.addView(a.text(error.getMessage(), 15, CREAM, false));
            return;
        }
        tabs.removeAllViews();
        tabs.addView(section("Stations · " + stations.size(), !saved, () -> switchSection(false)), weight());
        tabs.addView(section("Saved finds · " + finds.size(), saved, () -> switchSection(true)), weight());
        if (saved) drawFinds();
        else drawStations();
        ScrollView current = scroll;
        current.post(() -> current.scrollTo(0, y));
    }

    private void drawStations() {
        root.addView(a.text("Listen on the station’s site. Mark live saves the time you tap.", 13, MUTED, false),
                a.lp(-1, -2, 2, 0, 2, 6));
        if (stations.isEmpty()) {
            root.addView(a.text("Add a station or a favourite show to get started.", 17, CREAM, true),
                    a.lp(-1, -2, 0, 18, 0, 12));
        }
        for (Station station : stations) root.addView(stationCard(station), a.lp(-1, -2, 0, 8, 0, 4));
        LinearLayout add = a.row();
        add.addView(action("Add station", "Add station", false, () -> forms.station(null, "", false)), weight());
        add.addView(action("Add show", "Add show", false, () -> chooseStation("")), weight());
        root.addView(add, a.lp(-1, -2, 0, 8, 0, 4));
        root.addView(section("Suggestions & removed stations", false, this::suggestions));
    }

    private View stationCard(Station s) {
        LinearLayout card = panel();
        card.setTag("station:" + s.id);
        LinearLayout top = a.row();
        RadarArtwork sleeve = new RadarArtwork(a, s.id);
        top.addView(sleeve, a.lp(a.dp(61), a.dp(61), 0, 0, 12, 0));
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
        top.addView(more("Manage " + s.name, () -> stationMenu(s)));
        card.addView(top);
        LinearLayout buttons = a.row();
        if (!s.live.isEmpty()) buttons.addView(external(s.unsigned() ? "Open station" : "Live", s.name, s.live, true), weight());
        if (hasShow) buttons.addView(external("Catch-up", s.shows.get(0).name, s.shows.get(0).page, s.live.isEmpty()), weight());
        if (s.unsigned()) buttons.addView(action("Save track link", "Save track link from " + s.name, false,
                () -> forms.track(s.name, "", "", "", false, true)), weight());
        else if (!s.live.isEmpty()) buttons.addView(action("Mark live", "Mark live on " + s.name, false,
                () -> quickSave(Find.mark(s, System.currentTimeMillis()))), weight());
        card.addView(buttons, a.lp(-1, -2, 0, 10, 0, 0));
        if (!s.tracks.isEmpty()) card.addView(external("Station playlist", s.name, s.tracks, false), a.lp(-1, -2, 0, 7, 0, 0));
        for (int j=0; j<s.shows.size(); j++) {
            Show show = s.shows.get(j);
            if (j > 0) {
                LinearLayout row = a.row();
                row.addView(a.text(show.name, 17, CREAM, true), weight());
                row.addView(more("Manage show " + show.name, () -> showMenu(s, show)));
                card.addView(row, a.lp(-1, -2, 0, 12, 0, 0));
                card.addView(external("Catch-up", show.name, show.page, false), a.lp(-1, -2, 0, 4, 0, 0));
            }
            episode(card, s, show, sleeve.accent());
        }
        return card;
    }

    private void episode(LinearLayout card, Station station, Show show, int accent) {
        Episode e = RadarCatalogue.example(show);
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
                : "A few selections from this episode. Open the station’s page for the full list.";
        card.addView(a.text(copy, 13, MUTED, false));
        for (String[] song : e.selections) {
            Find candidate = new Find(null, label, e.url, song[0], song[1], "", "", System.currentTimeMillis(), false);
            boolean already = false;
            for (Find f : finds) if (candidate.sameAs(f)) { already = true; break; }
            LinearLayout row = a.row();
            LinearLayout description = column();
            description.addView(a.text(song[1], 15, CREAM, true));
            description.addView(a.text(song[0], 13, MUTED, false));
            row.addView(description, weight());
            if (already) row.addView(action("✓ Saved", "View saved finds for " + song[1], false, () -> switchSection(true)));
            else row.addView(action("Save track", "Save track " + song[1] + " by " + song[0], false,
                    () -> quickSave(new Find(null, label, e.url, song[0], song[1], "", "", System.currentTimeMillis(), false))));
            card.addView(row, a.lp(-1, -2, 0, 9, 0, 0));
        }
        LinearLayout actions = a.row();
        actions.addView(external(e.selections.length == 0 ? "Episode" : "Full tracklist", show.name, e.url, false), weight());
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
            if (!f.query().isEmpty()) {
                LinearLayout lookup = a.row();
                lookup.addView(action("Find in BlackYT", "Find in BlackYT: " + f.query(), true, () -> search.accept(f.query())), weight());
                lookup.addView(external("Spotify", "Search Spotify for " + f.query(), RadarLinks.spotify(f.query()), false), weight());
                card.addView(lookup, a.lp(-1, -2, 0, 10, 0, 0));
            }
            LinearLayout links = a.row();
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
        if (RadarLinks.isUnsignedTrack(f.url))
            return Uri.parse(f.url).getLastPathSegment().replace('-', ' ');
        return "Saved find";
    }

    private void addMenu() {
        new Menu("Add to Music Radar")
                .add("Add station", () -> forms.station(null, "", false))
                .add("Add show", () -> chooseStation(""))
                .add("Save a track or note", () -> forms.track("Music Radar", "", "", "", false, false))
                .add("Suggestions & removed stations", this::suggestions).show();
    }

    private void chooseStation(String url) {
        Menu menu = new Menu("Which station carries this show?");
        for (Station s : stations) menu.add(s.name, () -> forms.show(s, null, url));
        menu.add("＋ New station and show", () -> forms.station(null, url, true)).show();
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
        menu.add("Add show", () -> forms.show(s, null, ""));
        menu.add("Save a track or note", () -> forms.track(s.name, s.live, "", "", false, false));
        if (!s.shows.isEmpty()) showOptions(menu, s, s.shows.get(0));
        menu.add("Edit station", () -> forms.station(s, "", false));
        if (!stations.get(0).id.equals(s.id)) menu.add("Move to top", () -> {
            store.changeStation(s.id, true); stationSaved(s.id, "Moved to top");
        });
        menu.add("Remove station", () -> confirm("Remove " + s.name + " and its shows?",
                "Your saved finds will stay in the Library.", () -> {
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
        menu.add("Mark episode time", () -> forms.track(s.name + " · " + show.name, show.page, "", "", true, false));
        if (!s.shows.get(0).id.equals(show.id)) menu.add("Make first show", () -> {
            store.preferShow(s.id, show.id);
            stationSaved(s.id, "First show updated");
        });
        menu.add("Edit show · " + show.name, () -> forms.show(s, show, ""));
        menu.add("Remove show · " + show.name, () -> confirm("Remove " + show.name + "?",
                "Your saved finds will stay in the Library.", () -> {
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
        for (Station s : stations) {
            if (!s.live.isEmpty() && RadarLinks.host(s.live).equals(host))
                menu.add("Add show on " + s.name, () -> forms.show(s, null, shared.url));
        }
        menu.add("Add station", () -> forms.station(null, shared.url, false));
        menu.add("Add show", () -> chooseStation(shared.url));
        menu.add("Save track or episode", () -> forms.sharedPage(host, shared.url));
        pendingShare = shared;
        menu.show();
    }

    void stationSaved(String id, String message) {
        saved = false;
        render(0);
        View target = root.findViewWithTag("station:" + id);
        ScrollView current = scroll;
        if (target != null) current.post(() -> current.scrollTo(0, Math.max(0, target.getTop() - a.dp(4))));
        toast(message);
    }

    void findSaved(Find f, boolean edit) {
        Find result = store.putFind(f);
        saved = true;
        render(edit ? scroll.getScrollY() : 0);
        toast(result != f ? "Already in Saved finds" : edit ? "Find updated" : "Saved on this phone");
    }

    private void quickSave(Find f) {
        Find result = store.putFind(f);
        render(scroll.getScrollY());
        toast(result != f ? "Already in Saved finds" : f.live
                ? "Time saved for " + f.label + ". Add a clue in Saved finds." : "Track saved in Saved finds");
    }

    private void toast(String message) {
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

    private Button external(String title, String name, String url, boolean primary) {
        return action(title + " ↗", title + " · " + name + " · " + RadarLinks.host(url), primary, () -> {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(RadarLinks.url(url)))
                        .addCategory(Intent.CATEGORY_BROWSABLE));
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                toast("No app could open this web page.");
            }
        });
    }

    private Button action(String label, String description, boolean primary, Runnable click) {
        Button b = a.button(label, primary);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setTextSize(14);
        b.setPadding(a.dp(5), a.dp(4), a.dp(5), a.dp(4));
        b.setContentDescription(description);
        b.setOnClickListener(v -> run(click));
        return b;
    }

    private TextView section(String label, boolean selected, Runnable click) {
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

    private LinearLayout column() {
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

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        p.setMargins(a.dp(3), 0, a.dp(3), 0);
        return p;
    }
}
