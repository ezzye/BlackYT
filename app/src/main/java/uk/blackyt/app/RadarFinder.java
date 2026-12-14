// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import okhttp3.HttpUrl;
import uk.blackyt.app.RadarStore.Station;
import uk.blackyt.app.RadarStore.Show;
import uk.blackyt.app.RadarStore.ShowLink;
import static uk.blackyt.app.MainActivity.CREAM;
import static uk.blackyt.app.MainActivity.LIME;
import static uk.blackyt.app.MainActivity.MUTED;
import static uk.blackyt.app.MainActivity.PANEL;

/** One station chooser for saved stations, BBC Sounds, web discovery and picking a show's parent. */
@androidx.media3.common.util.UnstableApi
final class RadarFinder {
    private static final int ALL = 0, BBC = 1, NET = 2, SHOWS = 3;
    private final MainActivity a;
    private final RadarPage page;
    private final RadarStore store;
    private final RadarForms forms;
    private final StationDirectory directory = new StationDirectory();
    private RadarResults rows;
    private List<Station> stations, online = Collections.emptyList();
    private Map<String,Station> saved;
    private EditText input;
    private ListView list;
    private LinearLayout tabs, filters;
    private int mode;
    private BbcStation.Region region;
    private String forShow, lastAdded = "", message = "";
    private boolean genre, uk, busy, closed, allSchedules;

    RadarFinder(MainActivity a, RadarPage page, RadarStore store, RadarForms forms) {
        this.a = a;
        this.page = page;
        this.store = store;
        this.forms = forms;
    }

    static Bundle bbc() {
        Bundle b = new Bundle();
        b.putInt("mode",BBC);
        return b;
    }

    static Bundle shows() {
        Bundle b = new Bundle();
        b.putInt("mode",SHOWS);
        return b;
    }

    static Bundle forShow(String url) {
        Bundle b = new Bundle();
        b.putString("forShow",url);
        return b;
    }

    String lastAdded() { return lastAdded; }

    Bundle snapshot() {
        Bundle b = new Bundle();
        b.putInt("mode",mode);
        b.putString("input",text());
        if (region != null) b.putString("region",region.name());
        if (forShow != null) b.putString("forShow",forShow);
        b.putString("lastAdded",lastAdded);
        b.putBoolean("allSchedules",allSchedules);
        b.putBoolean("genre",genre);
        b.putBoolean("uk",uk);
        b.putInt("first",list.getFirstVisiblePosition());
        return b;
    }

    View build(Bundle state) {
        refresh();
        Bundle b = state == null ? new Bundle() : state;
        mode = b.getInt("mode",ALL);
        if (b.containsKey("region")) region = BbcStation.Region.valueOf(b.getString("region"));
        forShow = b.getString("forShow");
        lastAdded = b.getString("lastAdded","");
        allSchedules = b.getBoolean("allSchedules");
        genre = b.getBoolean("genre");
        uk = b.getBoolean("uk");

        LinearLayout body = page.column();
        body.setPadding(a.dp(15),a.dp(7),a.dp(15),0);
        LinearLayout top = a.row();
        ImageButton back = a.iconButton(R.drawable.ic_back,"Back to Music Radar",CREAM);
        back.setOnClickListener(v -> page.finishFinder());
        top.addView(back);
        top.addView(a.text(mode == SHOWS ? "Find shows" : forShow == null ? "Find stations" : "Choose a station",23,CREAM,true),page.weight());
        Button done = page.action("Done","Finish finding stations",false,page::finishFinder);
        done.setTextColor(LIME);
        done.setPadding(a.dp(12),0,a.dp(12),0);
        if (mode == SHOWS) {
            Button stars = page.action("★ Favourites","View show favourites",false,page::showFavourites);
            stars.setTextColor(LIME);
            top.addView(stars);
        } else if (forShow == null) top.addView(done);
        body.addView(top);

        rows = new RadarResults(a,page,mode == SHOWS ? "Show search" : "Station search",b.getString("input",""),
                () -> { resetInternet(); render(false); },
                () -> { if (mode == NET) queryInternet(); else hideKeyboard(); });
        input = rows.input;
        list = rows.list;
        body.addView(rows.field,a.lp(-1,-2,0,7,0,8));
        tabs = a.row();
        filters = a.row();
        body.addView(tabs,a.lp(-1,-2,0,0,0,7));
        body.addView(filters,a.lp(-1,-2,0,0,0,6));
        body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        controls();
        render(false);
        if (mode != NET && b.getInt("first",0)>0) list.setSelection(b.getInt("first"));
        return body;
    }

    void close() {
        closed = true;
        directory.cancel();
        hideKeyboard();
    }

    private void hideKeyboard() { rows.hideKeyboard(); }

    void resume() { render(true); }

    private void refresh() {
        stations = store.stations();
        saved = StationSearch.byPage(stations);
    }

    private String text() { return input.getText().toString().trim(); }

    private void resetInternet() {
        directory.cancel();
        message = "";
        online = Collections.emptyList();
        busy = false;
    }

    private void switchMode(int next) {
        hideKeyboard();
        resetInternet();
        mode = next;
        region = null;
        controls();
        render(false);
    }

    private void controls() {
        tabs.removeAllViews();
        filters.removeAllViews();
        if (mode == SHOWS) {
            input.setHint("Show or station, e.g. 1Xtra");
            tabs.setVisibility(View.GONE);
            filters.setVisibility(View.GONE);
            return;
        }
        tabs.setVisibility(forShow == null ? View.VISIBLE : View.GONE);
        filters.setVisibility(mode == ALL ? View.GONE : View.VISIBLE);
        input.setHint(mode == NET ? (genre ? "Genre, e.g. UK garage" : "Station name, e.g. Jazz FM")
                : mode == BBC ? "BBC station or place" : "Station, show or genre");
        if (forShow != null) return;
        option(tabs,"All",mode == ALL,()->switchMode(ALL));
        option(tabs,"BBC Sounds",mode == BBC,()->switchMode(BBC));
        option(tabs,"Internet",mode == NET,()->switchMode(NET));
        if (mode == BBC) {
            for (BbcStation.Region area : BbcStation.Region.values()) {
                option(filters,area.title,region==area,()->{
                    region = region==area ? null : area;
                    controls();
                    render(false);
                });
            }
        } else if (mode == NET) {
            option(filters,"Name",!genre,()->changeFilter(false,uk));
            option(filters,"Genre",genre,()->changeFilter(true,uk));
            option(filters,uk ? "✓ UK only" : "UK only",uk,()->changeFilter(genre,!uk));
        }
    }

    private void changeFilter(boolean byGenre, boolean ukOnly) {
        resetInternet();
        genre = byGenre;
        uk = ukOnly;
        controls();
        render(false);
    }

    private void option(LinearLayout holder, String label, boolean selected, Runnable action) {
        TextView item = page.section(label, selected, action);
        item.setContentDescription((holder==tabs?"Search in ":"Filter by ") + label);
        if (holder == filters) {
            item.setTextSize(13);
            item.setMinHeight(a.dp(46));
            item.setBackground(a.background(selected ? 0xff243419 : 0xff181918,12));
        }
        holder.addView(item,page.weight());
    }

    private void render(boolean keepPosition) {
        if (closed) return;
        int first = keepPosition ? list.getFirstVisiblePosition() : 0;
        int top = keepPosition ? rows.topOffset() : 0;
        String query = text();
        rows.items.clear();
        if (mode == SHOWS) showRows(query);
        else if (mode == NET) internetRows(query);
        else if (mode == BBC) bbcRows(query,true);
        else localRows(query);
        rows.display(first,top);
    }

    private void localRows(String query) {
        List<StationSearch.Match> mine = StationSearch.mine(stations,query);
        if (forShow == null && !query.isEmpty()) favouriteRows(query);
        if (forShow != null) {
            rows.items.add(() -> page.action("＋ New station and show","New station and show",false,
                    () -> forms.station(null,forShow,true)));
        }
        if (query.length() >= 2 && forShow == null && !query.contains("://")) {
            label("Search Radio Browser online");
            rows.items.add(() -> {
                LinearLayout lookup = a.row();
                lookup.addView(page.section("By station name",false,()->quickSearch(false)),page.weight());
                lookup.addView(page.section("By genre",false,()->quickSearch(true)),page.weight());
                return lookup;
            });
        }
        label("Your stations · " + mine.size());
        if (mine.isEmpty()) hint("No saved station or show matches.");
        for (StationSearch.Match match : mine) {
            Station station = match.station;
            String detail = match.show != null ? match.show.name : !station.shows.isEmpty() ?
                    station.shows.get(0).name : !station.note.isEmpty() ? station.note : RadarLinks.host(station.live);
            rows.items.add(() -> row(station.name,detail,"View "+station.name+" · "+detail,
                    () -> {
                        if (forShow != null) { hideKeyboard(); page.addShow(station,forShow); }
                        else page.reveal(station.id,match.show);
                    },null));
        }
        if (forShow != null) return;
        if (!query.isEmpty()) bbcRows(query,false);
        else {
            label("Discover more");
            rows.items.add(() -> row("BBC Sounds",BbcStation.ALL.size()+" stations · UK, nations and local",
                    "Browse BBC Sounds",()->switchMode(BBC),null));
        }
    }

    private void favouriteRows(String query) {
        boolean heading = false;
        for (ShowLink link : page.favouriteShows().values()) {
            if (!StationSearch.matchesText(link.name + " " + link.station,query)) continue;
            if (!heading) { label("Favourite shows"); heading = true; }
            rows.items.add(() -> page.showRow(link,this::resume));
        }
    }

    private void showRows(String query) {
        if (!query.isEmpty()) favouriteRows(query);
        List<BbcStation> bbc = StationSearch.bbc(query,null);
        // Saved services come first. A programme can also be starred without adding its station.
        bbc.sort(java.util.Comparator.comparingInt(item -> saved.containsKey(item.live) ? 0 :
                query.isEmpty() && (item.code.equals("bbc_1xtra") || item.code.equals("bbc_6music")) ? 1 : 2));
        if (!bbc.isEmpty()) {
            label("BBC schedules");
            int preview = query.isEmpty() ? 3 : 5;
            int count = allSchedules ? bbc.size() : Math.min(bbc.size(),preview);
            for (int i=0; i<count; i++) {
                BbcStation item = bbc.get(i);
                rows.items.add(() -> row(item.name,saved.containsKey(item.live) ? "On Radar · Browse shows" :
                        item.region.title + " · Browse shows","Browse schedule · " + item.name, () -> {
                    hideKeyboard();
                    page.openSchedule(item,null);
                },null));
            }
            if (bbc.size() > preview) rows.items.add(() -> page.action(
                    allSchedules ? "Show fewer" : "All " + bbc.size() + " BBC schedules",
                    allSchedules ? "Show fewer schedules" : "Show all BBC schedules",false,() -> {
                allSchedules = !allSchedules;
                hideKeyboard();
                render(false);
            }));
        }
        if (query.isEmpty()) favouriteRows(query);
        else if (bbc.isEmpty() && !query.contains("://")) {
            List<BbcStation> options = new ArrayList<>();
            for (BbcStation station : BbcStation.ALL)
                if (saved.containsKey(station.live)) options.add(station);
            if (!options.isEmpty()) {
                label("Search 7 days on a station");
                int count = allSchedules ? options.size() : Math.min(options.size(),3);
                for (int i=0; i<count; i++) {
                    BbcStation station = options.get(i);
                    rows.items.add(() -> row(station.name,"Search for “" + query + "”",
                            "Search 7 days · " + station.name,() -> {
                        hideKeyboard();
                        Bundle search = new Bundle();
                        search.putBoolean("week",true);
                        search.putString("query",query);
                        page.openSchedule(station,search);
                    },null));
                }
                if (options.size() > 3) rows.items.add(() -> page.action(allSchedules ? "Show fewer" : "More stations",
                        "Choose more stations",false,() -> { allSchedules = !allSchedules; render(false); }));
            }
        }
        boolean heading = false;
        Map<String,ShowLink> favourites = page.favouriteShows();
        for (Station station : stations) for (Show show : station.shows) {
            if (!StationSearch.matchesText(show.name + " " + station.name,query)
                    || (!favourites.isEmpty() && favourites.containsKey(RadarLinks.showKey(show.page)))) continue;
            if (!heading) { label("Shows on Radar"); heading = true; }
            rows.items.add(() -> page.showRow(new ShowLink(station,show),this::resume));
        }
        boolean sites = false;
        for (Station station : stations) {
            String url = RadarCatalogue.schedulePage(station.live);
            if (url.isEmpty() || !StationSearch.matchesText(station.name,query)) continue;
            if (!sites) { label("Station websites"); sites = true; }
            rows.items.add(() -> row(station.name,"Schedule ↗","Open schedule · " + station.name,
                    () -> open(url),null));
        }
        if (rows.items.isEmpty()) hint("No match on Radar. Search for the station, then browse its schedule.");
        if (query.length() >= 2 && !query.contains("://")) {
            String url = new HttpUrl.Builder().scheme("https").host("www.google.com").addPathSegment("search")
                    .addQueryParameter("q",query + " radio show catch up official site").build().toString();
            rows.items.add(() -> page.external("Search Google for shows",query,url,false));
        }
        hint("Open a BBC schedule to search by presenter. On another website, share a show page to Blackbird Radio Club and choose Favourite show.");
    }

    private void bbcRows(String query, boolean full) {
        List<BbcStation> matches = StationSearch.bbc(query,region);
        if (!full) matches.removeIf(b -> saved.containsKey(b.live));
        if (matches.isEmpty() && !full) return;
        label("BBC Sounds · " + matches.size());
        if (matches.isEmpty()) hint(region == null ? "No BBC match. Try a place or station name."
                : "No match in this group. Tap the selected group to see all regions.");
        int total = full ? matches.size() : Math.min(5,matches.size());
        for (int i=0;i<total;i++) {
            BbcStation b = matches.get(i);
            rows.items.add(() -> bbcRow(b));
        }
        if (total < matches.size()) rows.items.add(() -> page.action("See all BBC matches","See all BBC matches",false,
                () -> switchMode(BBC)));
        if (full) rows.items.add(() -> page.external("BBC station guide","BBC Sounds",BbcStation.DIRECTORY,false));
    }

    private View bbcRow(BbcStation b) {
        Station already = saved.get(b.live);
        Button button = already != null ? page.action("✓ Added","View saved "+b.name,false,()->page.reveal(already.id,null))
                : page.action("＋ Add","Add "+b.name,true,()->{
                    Station candidate = b.station();
                    store.putStation(candidate);
                    lastAdded = candidate.id;
                    refresh();
                    hideKeyboard();
                    render(true);
                    page.toast(b.name+" added");
                });
        return row(b.name,b.region.title + " · BBC Sounds ↗","Preview "+b.name,()->open(b.live),button);
    }

    private void quickSearch(boolean byGenre) {
        genre = byGenre;
        switchMode(NET);
        queryInternet();
    }

    private void queryInternet() {
        hideKeyboard();
        resetInternet();
        try {
            directory.search(text(), genre, uk, (result, unavailable) -> {
                if (closed) return;
                busy = false;
                online = result;
                message = unavailable ? "Radio Browser is unavailable. Retry or search the web."
                        : result.isEmpty() ? "No compatible station pages found. Try another name or genre."
                        : result.size() + (result.size()==1 ? " station page" : " station pages");
                render(false);
            });
            busy = true;
        } catch (IllegalArgumentException badQuery) { message = badQuery.getMessage(); }
        render(false);
    }

    private void internetRows(String query) {
        rows.items.add(() -> {
            Button button = page.action(busy ? "Searching…" : "Search online","Search online",true,this::queryInternet);
            button.setEnabled(!busy);
            return button;
        });
        if (!message.isEmpty()) label(message);
        if (online.isEmpty()) {
            hint("Search sends your terms to Radio Browser. Tap a result to check the station’s website before adding it.");
            if (query.isEmpty()) {
                label("Try a search");
                rows.items.add(() -> example("UK garage",true));
                rows.items.add(() -> example("Jazz FM",false));
                rows.items.add(() -> example("Reggae",true));
            }
        } else {
            hint("Radio Browser · Tap the name to check the website.");
            for (Station station : online) {
                rows.items.add(() -> {
                    Station already = saved.get(RadarLinks.stationKey(station.live));
                    Button add = already != null
                            ? page.action("✓ Added","View saved "+already.name,false,()->page.reveal(already.id,null))
                            : page.action("＋ Add","Review "+station.name,true,()->{
                                hideKeyboard();
                                forms.stationSuggestion(station);
                            });
                    return row(station.name,RadarLinks.host(station.live)+" ↗"
                                    + (station.note.isEmpty() ? "" : " · "+station.note),
                            "Preview "+station.name+" · "+RadarLinks.host(station.live),
                            ()->open(station.live),add);
                });
            }
        }
        if (!busy && query.length()>=2 && !query.contains("://")) {
            rows.items.add(() -> page.external("Search Google instead",query,
                    StationDirectory.webSearch(query,uk),false));
            hint("Found the right page? Share it to Blackbird Radio Club and choose Add station.");
        }
    }

    private View example(String value, boolean byGenre) {
        return row(value,byGenre ? "Genre" : "Station name","Use example "+value,()->{
            changeFilter(byGenre,uk);
            input.setText(value);
            input.setSelection(value.length());
        },null);
    }

    private void open(String pageUrl) {
        hideKeyboard();
        page.openPage(pageUrl);
    }

    private View row(String title, String detail, String description, Runnable tap, Button action) {
        LinearLayout row = a.row();
        row.setBackground(a.background(PANEL,14));
        row.setPadding(a.dp(10),a.dp(7),a.dp(9),a.dp(7));
        LinearLayout text = page.column();
        text.setMinimumHeight(a.dp(57));
        text.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = a.text(title,16,CREAM,true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        text.addView(name);
        TextView note = a.text(detail,13,MUTED,false);
        note.setEllipsize(TextUtils.TruncateAt.END);
        note.setMaxLines(2);
        text.addView(note,a.lp(-1,-2,0,2,0,0));
        text.setContentDescription(description);
        text.setFocusable(true);
        text.setOnClickListener(v -> tap.run());
        a.touchFeedback(text,10);
        row.addView(text,page.weight());
        if (action == null) {
            TextView arrow = a.text("›",24,LIME,true);
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(arrow,a.lp(-2,-2,5,0,6,0));
            row.setOnClickListener(v -> tap.run());
        } else {
            action.setPadding(a.dp(13),a.dp(4),a.dp(13),a.dp(4));
            row.addView(action);
        }
        return row;
    }

    private void label(String text) {
        rows.items.add(() -> {
            TextView t = a.text(text,15,LIME,true);
            t.setPadding(a.dp(4),a.dp(8),a.dp(4),a.dp(4));
            t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            return t;
        });
    }

    private void hint(String text) {
        rows.items.add(() -> {
            TextView t = a.text(text,14,MUTED,false);
            t.setPadding(a.dp(5),a.dp(6),a.dp(5),a.dp(6));
            return t;
        });
    }
}
