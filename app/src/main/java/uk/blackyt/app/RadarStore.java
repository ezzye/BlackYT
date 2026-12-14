// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Small local catalogue and independent bookmarks. Never adds radio URLs to the media queue. */
final class RadarStore {
    static final String FILE = "blackyt_music_radar";
    private static final String STATIONS = "stations_v1", FINDS = "finds_v1";
    private static final String STARS = "favourites_v1", COMPACT = "compact_v1";
    private static final String SHOW_STARS = "favourite_shows_v1";
    private static final Object LOCK = new Object();
    private final SharedPreferences prefs;

    RadarStore(Context context) {
        this(context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE));
    }

    RadarStore(SharedPreferences preferences) {
        prefs = preferences;
    }

    private static String clean(String input, int max) {
        String s = input == null ? "" : input.trim();
        if (s.length() > max) throw new IllegalArgumentException("Use at most " + max + " characters.");
        return s;
    }

    private static String id(String key) {
        return key == null || key.isEmpty() ? UUID.randomUUID().toString() : key;
    }

    static final class Show {
        final String id, name, page, tracks;
        Show(String id, String name, String page, String tracks) {
            this.id = id(id);
            this.name = clean(name, 120);
            this.page = RadarLinks.url(page);
            this.tracks = RadarLinks.url(tracks);
            if (this.name.isEmpty() || this.page.isEmpty())
                throw new IllegalArgumentException("Enter a show name and its show or catch-up page.");
        }
        JSONObject json() throws JSONException {
            return new JSONObject().put("id", id).put("name", name).put("page", page).put("tracks", tracks);
        }
        static Show from(JSONObject value) throws JSONException {
            return new Show(value.getString("id"), value.getString("name"), value.getString("page"),
                    value.optString("tracks"));
        }
    }

    /** A show favourite is an independent bookmark, even when its parent isn't on Radar. */
    static final class ShowLink {
        final String station, name, page, key;
        final boolean episode;

        ShowLink(String station, String name, String page, boolean episode) {
            this.station = clean(station, 90);
            this.name = clean(name, 160);
            this.page = RadarLinks.url(page);
            if (this.station.isEmpty() || this.name.isEmpty() || this.page.isEmpty())
                throw new IllegalArgumentException("This show has no page to save.");
            this.key = RadarLinks.showKey(this.page);
            this.episode = episode;
        }

        ShowLink(Station station, Show show) { this(station.name, show.name, show.page, false); }

        JSONObject json() throws JSONException {
            return new JSONObject().put("station",station).put("name",name)
                    .put("page",page).put("episode",episode);
        }

        static ShowLink from(JSONObject row) throws JSONException {
            return new ShowLink(row.getString("station"),row.getString("name"),
                    row.getString("page"),row.optBoolean("episode"));
        }
    }

    static final class Station {
        final String id, name, live, note, tracks;
        final List<Show> shows;
        Station(String id, String name, String live, String note, String tracks, List<Show> shows) {
            this.id = id(id);
            this.name = clean(name, 90);
            this.live = RadarLinks.url(live);
            this.note = clean(note, 180);
            this.tracks = RadarLinks.url(tracks);
            this.shows = Collections.unmodifiableList(new ArrayList<>(shows));
            if (this.name.isEmpty()) throw new IllegalArgumentException("Enter a station name.");
            if (this.live.isEmpty() && shows.isEmpty())
                throw new IllegalArgumentException("Add a station link or a show with a catch-up page.");
        }
        Station withShows(List<Show> updated) {
            return new Station(id, name, live, note, tracks, updated);
        }
        boolean unsigned() {
            return !live.isEmpty() && RadarLinks.host(live).equals("streamit2.me");
        }
        JSONObject json() throws JSONException {
            JSONArray rows = new JSONArray();
            for (Show s : shows) rows.put(s.json());
            return new JSONObject().put("id", id).put("name", name).put("live", live)
                    .put("note", note).put("tracks", tracks).put("shows", rows);
        }
        static Station from(JSONObject value) throws JSONException {
            JSONArray rows = value.getJSONArray("shows");
            List<Show> shows = new ArrayList<>();
            for (int i=0; i<rows.length(); i++) shows.add(Show.from(rows.getJSONObject(i)));
            return new Station(value.getString("id"), value.getString("name"), value.optString("live"),
                    value.optString("note"), value.optString("tracks"), shows);
        }
    }

    /** A snapshot, deliberately independent of subsequent changes to the station and show. */
    static final class Find {
        final String id, label, url, artist, title, note, offset;
        final long time;
        final boolean live;
        Find(String id, String label, String url, String artist, String title, String note,
             String offset, long time, boolean live) {
            this.id = id(id);
            this.label = clean(label, 300);
            this.url = RadarLinks.url(url);
            this.artist = clean(artist, 200);
            this.title = clean(title, 200);
            this.note = clean(note, 500);
            this.offset = RadarLinks.offset(offset);
            this.time = time;
            this.live = live;
            if (!live && this.artist.isEmpty() && this.title.isEmpty() && this.note.isEmpty()
                    && this.offset.isEmpty() && this.url.isEmpty())
                throw new IllegalArgumentException("Add a track, link or note.");
            if (this.label.isEmpty()) throw new IllegalArgumentException("A source name is required.");
        }
        static Find mark(Station s, long now) {
            if (s.live.isEmpty() || s.unsigned()) throw new IllegalArgumentException("Use a station with live radio.");
            return new Find(null, s.name, s.live, "", "", "", "", now, true);
        }
        String query() { return (artist + " " + title).trim(); }
        boolean sameAs(Find other) {
            if (live || other.live) return false;
            if (!RadarLinks.key(url).equals(RadarLinks.key(other.url))) return false;
            if (RadarLinks.isUnsignedTrack(url)) return true;
            return artist.equalsIgnoreCase(other.artist) && title.equalsIgnoreCase(other.title)
                    && offset.equals(other.offset) && (!query().isEmpty() || note.equals(other.note));
        }
        JSONObject json() throws JSONException {
            return new JSONObject().put("id", id).put("label", label).put("url", url)
                    .put("artist", artist).put("title", title).put("note", note)
                    .put("offset", offset).put("time", time).put("live", live);
        }
        static Find from(JSONObject value) throws JSONException {
            return new Find(value.getString("id"), value.getString("label"), value.optString("url"),
                    value.optString("artist"), value.optString("title"), value.optString("note"),
                    value.optString("offset"), value.getLong("time"), value.optBoolean("live"));
        }
    }

    List<Station> stations() {
        synchronized (LOCK) {
            String raw = prefs.getString(STATIONS, null);
            if (raw == null) return RadarCatalogue.starters();
            try {
                JSONArray rows = new JSONArray(raw);
                List<Station> result = new ArrayList<>();
                for (int i=0; i<rows.length(); i++) result.add(Station.from(rows.getJSONObject(i)));
                return result;
            } catch (JSONException | IllegalArgumentException error) {
                throw new IllegalStateException("Could not read Radar stations. Your data has been kept.", error);
            }
        }
    }

    List<Find> finds() {
        synchronized (LOCK) {
            try {
                JSONArray rows = new JSONArray(prefs.getString(FINDS, "[]"));
                List<Find> result = new ArrayList<>();
                for (int i=0; i<rows.length(); i++) result.add(Find.from(rows.getJSONObject(i)));
                return result;
            } catch (JSONException | IllegalArgumentException error) {
                throw new IllegalStateException("Could not read saved finds. Your data has been kept.", error);
            }
        }
    }

    private void writeStations(List<Station> stations) {
        JSONArray rows = new JSONArray();
        java.util.Set<String> live = new java.util.HashSet<>(), shows = new java.util.HashSet<>();
        try {
            for (Station station : stations) {
                if (!station.live.isEmpty() && !live.add(RadarLinks.key(station.live)))
                    throw new IllegalArgumentException("Station already added. Choose Add show on its card.");
                for (Show show : station.shows) {
                    if (!shows.add(RadarLinks.key(show.page)))
                        throw new IllegalArgumentException("This show page is already on Radar.");
                }
                rows.put(station.json());
            }
            prefs.edit().putString(STATIONS, rows.toString()).apply();
        } catch (JSONException error) { throw new IllegalStateException("Could not save stations.", error); }
    }

    Set<String> favourites() {
        return new HashSet<>(prefs.getStringSet(STARS, Collections.emptySet()));
    }

    boolean toggleFavourite(String id) {
        synchronized (LOCK) {
            if (stations().stream().noneMatch(s -> s.id.equals(id)))
                throw new IllegalArgumentException("This station is no longer on Radar.");
            Set<String> starred = favourites();
            if (!starred.remove(id)) starred.add(id);
            prefs.edit().putStringSet(STARS, starred).apply();
            return starred.contains(id);
        }
    }

    Map<String,ShowLink> favouriteShows() {
        synchronized (LOCK) {
            try {
                JSONArray rows = new JSONArray(prefs.getString(SHOW_STARS,"[]"));
                Map<String,ShowLink> result = new LinkedHashMap<>();
                for (int i=0; i<rows.length(); i++) {
                    ShowLink link = ShowLink.from(rows.getJSONObject(i));
                    result.put(link.key,link);
                }
                return result;
            } catch (JSONException | IllegalArgumentException error) {
                throw new IllegalStateException("Could not read favourite shows. Your data has been kept.", error);
            }
        }
    }

    boolean toggleShow(ShowLink link) { return updateShow(link,true); }
    boolean saveFavouriteShow(ShowLink link) { return updateShow(link,false); }

    private boolean updateShow(ShowLink link, boolean toggle) {
        synchronized (LOCK) {
            Map<String,ShowLink> saved = favouriteShows();
            boolean adding = saved.remove(link.key) == null;
            if (!adding && !toggle) return false;
            try {
                JSONArray rows = new JSONArray();
                if (adding) {
                    if (saved.size() >= 500) throw new IllegalArgumentException("Radar holds up to 500 favourite shows.");
                    rows.put(link.json());
                }
                for (ShowLink item : saved.values()) rows.put(item.json());
                prefs.edit().putString(SHOW_STARS, rows.toString()).apply();
                return adding;
            } catch (JSONException error) { throw new IllegalStateException("Could not update favourite shows.", error); }
        }
    }

    boolean compact(int count) {
        return prefs.getBoolean(COMPACT, count > 6);
    }

    void setCompact(boolean compact) { prefs.edit().putBoolean(COMPACT, compact).apply(); }

    void putStation(Station station) {
        synchronized (LOCK) {
            List<Station> rows = stations();
            // Compare aliases only on a new or edited URL. Old lists remain editable.
            if (!station.live.isEmpty() && rows.stream().noneMatch(
                    old -> old.id.equals(station.id) && old.live.equals(station.live))) {
                String key = RadarLinks.stationKey(station.live);
                for (Station s : rows)
                    if (!s.id.equals(station.id) && key.equals(RadarLinks.stationKey(s.live)))
                        throw new IllegalArgumentException("Station already added. Choose Add show on its card.");
            }
            for (int i=0; i<rows.size(); i++) {
                if (rows.get(i).id.equals(station.id)) {
                    rows.set(i, station);
                    writeStations(rows);
                    return;
                }
            }
            if (rows.size() >= 100) throw new IllegalArgumentException("Radar holds up to 100 stations.");
            rows.add(station);
            writeStations(rows);
        }
    }

    void changeStation(String stationId, boolean moveToTop) {
        synchronized (LOCK) {
            List<Station> rows = stations();
            for (int i=0; i<rows.size(); i++) {
                if (rows.get(i).id.equals(stationId)) {
                    Station item = rows.remove(i);
                    if (moveToTop) rows.add(0, item);
                    writeStations(rows);
                    if (!moveToTop) {
                        Set<String> starred = favourites();
                        if (starred.remove(stationId)) prefs.edit().putStringSet(STARS, starred).apply();
                    }
                    return;
                }
            }
            throw new IllegalArgumentException("This station is no longer on Radar.");
        }
    }

    void putShow(String stationId, Show show) {
        synchronized (LOCK) {
            for (Station s : stations()) if (s.id.equals(stationId)) {
                List<Show> next = new ArrayList<>(s.shows);
                for (int i=0; i<next.size(); i++) if (next.get(i).id.equals(show.id)) {
                    next.set(i, show);
                    putStation(s.withShows(next));
                    return;
                }
                if (next.size() >= 50) throw new IllegalArgumentException("A station holds up to 50 shows.");
                next.add(show);
                putStation(s.withShows(next));
                return;
            }
            throw new IllegalArgumentException("Choose a station first.");
        }
    }

    void preferShow(String stationId, String showId) {
        synchronized (LOCK) {
            for (Station s : stations()) if (s.id.equals(stationId)) {
                List<Show> next = new ArrayList<>(s.shows);
                for (int i=0; i<next.size(); i++) if (next.get(i).id.equals(showId)) {
                    next.add(0, next.remove(i));
                    putStation(s.withShows(next));
                    return;
                }
            }
            throw new IllegalArgumentException("This show is no longer on Radar.");
        }
    }

    void removeShow(String stationId, String showId) {
        synchronized (LOCK) {
            for (Station s : stations()) if (s.id.equals(stationId)) {
                List<Show> next = new ArrayList<>(s.shows);
                next.removeIf(show -> show.id.equals(showId));
                if (s.live.isEmpty() && next.isEmpty())
                    throw new IllegalArgumentException("Add a station link first or remove this station.");
                putStation(s.withShows(next));
                return;
            }
        }
    }

    /** A repeated track save returns the original bookmark, including any personal notes. */
    Find putFind(Find find) {
        synchronized (LOCK) {
            List<Find> rows = finds();
            int index = -1;
            Find duplicate = null;
            for (int i=0; i<rows.size(); i++) {
                Find prior = rows.get(i);
                if (prior.id.equals(find.id)) index = i;
                else if (prior.sameAs(find)) duplicate = prior;
            }
            if (duplicate != null) {
                if (index < 0) return duplicate;
                throw new IllegalArgumentException("That track is already saved.");
            }
            if (index >= 0) rows.set(index, find);
            else {
                if (rows.size() >= 500) throw new IllegalArgumentException("Saved finds holds up to 500 entries.");
                rows.add(0, find);
            }
            writeFinds(rows);
            return find;
        }
    }

    void removeFind(String id) {
        synchronized (LOCK) {
            List<Find> rows = finds();
            rows.removeIf(f -> f.id.equals(id));
            writeFinds(rows);
        }
    }

    private void writeFinds(List<Find> rows) {
        try {
            JSONArray data = new JSONArray();
            for (Find find : rows) data.put(find.json());
            prefs.edit().putString(FINDS, data.toString()).apply();
        } catch (JSONException error) { throw new IllegalStateException("Could not save your find.", error); }
    }
}
