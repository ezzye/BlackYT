// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import uk.blackyt.app.RadarStore.ShowLink;

/** Programme listings only. The BBC broadcast, episode, playable item and series have different IDs. */
final class BbcSchedule {
    static final ZoneId UK = ZoneId.of("Europe/London");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.UK).withZone(UK);
    private static final String BBC = "https://www.bbc.co.uk/";
    private static final Pattern PID = Pattern.compile("[a-z0-9]{8,16}");
    private static final Pattern EPISODE = Pattern.compile("urn:bbc:radio:episode:([a-z0-9]{8,16})");
    private static final Pattern UNSAFE = Pattern.compile("[\\p{C}\\p{Zl}\\p{Zp}]");
    static final int MAX_BYTES = 1024 * 1024;
    private BbcSchedule() {}

    static final class Broadcast {
        final Instant start, end;
        final ShowLink show;
        final String title, subtitle;
        private final String live, episode;
        private final boolean playable;
        private final Instant availableFrom, availableUntil;

        Broadcast(BbcStation station, Instant start, Instant end, ShowLink show, String title,
                  String subtitle, String episode, JSONObject playableItem) {
            this.start = start;
            this.end = end;
            this.show = show;
            this.title = title;
            this.subtitle = subtitle;
            this.live = station.live;
            this.episode = episode;
            playable = !episode.isEmpty() && playableItem != null &&
                    ("urn:bbc:radio:episode:" + episode).equals(playableItem.optString("urn"));
            JSONObject availability = playable ? playableItem.optJSONObject("availability") : null;
            availableFrom = moment(availability, "from");
            availableUntil = moment(availability, "to");
        }

        boolean onAir(Instant now) { return !now.isBefore(start) && now.isBefore(end); }
        String time() { return CLOCK.format(start) + " – " + CLOCK.format(end); }

        private boolean canReplay(Instant now) {
            return playable && (availableFrom == null || !now.isBefore(availableFrom))
                    && (availableUntil == null || now.isBefore(availableUntil));
        }

        String action(Instant now) {
            if (onAir(now)) return "Live";
            if (canReplay(now)) return "Episode";
            return episode.isEmpty() ? "Show" : "Details";
        }

        String page(Instant now) {
            if (onAir(now)) return live;
            if (episode.isEmpty()) return show.page;
            return BBC + (canReplay(now) ? "sounds/play/" : "programmes/") + episode;
        }

        boolean matches(String query) {
            return StationSearch.matchesText(show.name + " " + title + " " + subtitle,query);
        }

        int relevance(String query) {
            if (query.isEmpty() || StationSearch.fold(show.name).equals(StationSearch.fold(query))) return 0;
            return StationSearch.matchesText(show.name,query) ? 1 : 2;
        }
    }

    /** Keep overlapping overnight broadcasts, but exclude one that ended exactly at midnight. */
    static List<Broadcast> parse(BbcStation station, LocalDate day, String json) throws JSONException {
        if (json.length() > MAX_BYTES) throw new JSONException("Schedule too large");
        JSONArray data = new JSONObject(json).getJSONArray("data");
        if (data.length() > 512) throw new JSONException("Too many broadcasts");
        Instant midnight = day.atStartOfDay(UK).toInstant();
        Instant tomorrow = day.plusDays(1).atStartOfDay(UK).toInstant();
        List<Broadcast> rows = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i=0; i<data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null || !station.code.equals(item.optString("service_id"))) continue;
            Instant start = moment(item,"start"), end = moment(item,"end");
            if (start == null || end == null || !end.isAfter(start) || !end.isAfter(midnight)
                    || !start.isBefore(tomorrow) || start.isBefore(midnight.minusSeconds(86400))
                    || end.isAfter(tomorrow.plusSeconds(86400))) continue;
            JSONObject titles = item.optJSONObject("titles");
            String title = text(titles,"primary"), subtitle = text(titles,"secondary");
            Matcher urn = EPISODE.matcher(item.optString("urn",""));
            String episode = urn.matches() ? urn.group(1) : "";
            JSONObject container = item.optJSONObject("container");
            String type = text(container,"type"), id = text(container,"id"), name = text(container,"title");
            boolean series = ("brand".equals(type) || "series".equals(type)) && PID.matcher(id).matches();
            if (!series && episode.isEmpty()) continue;
            if (name.isEmpty() || !series) name = title;
            if (name.isEmpty()) continue;
            if (title.isEmpty()) title = name;
            // Never follow URLs or play/download metadata returned in the response.
            String page = BBC + (series ? "sounds/" + type + "/" + id : "programmes/" + episode);
            if (!seen.add(start + "|" + page)) continue;
            ShowLink show = new ShowLink(station.name,name,page,!series);
            rows.add(new Broadcast(station,start,end,show,title,subtitle,episode,item.optJSONObject("playable_item")));
        }
        rows.sort(Comparator.comparing(row -> row.start));
        return Collections.unmodifiableList(rows);
    }

    /** One row per programme for a week. Prefer a current or upcoming slot over an earlier repeat. */
    static List<Broadcast> filter(List<Broadcast> listings, String query, boolean week, Instant now) {
        List<Broadcast> result = new ArrayList<>();
        Map<String,Broadcast> shows = new LinkedHashMap<>();
        for (Broadcast row : listings) {
            if (!row.matches(query)) continue;
            if (!week) result.add(row);
            else {
                Broadcast old = shows.get(row.show.key);
                if (old == null || !old.end.isAfter(now)) shows.put(row.show.key,row);
            }
        }
        if (week) {
            result.addAll(shows.values());
            Map<String,Integer> relevance = new LinkedHashMap<>();
            for (Broadcast row : result) relevance.put(row.show.key,row.relevance(query));
            result.sort(Comparator.comparingInt((Broadcast row) -> relevance.get(row.show.key))
                    .thenComparing(row -> !row.end.isAfter(now)).thenComparing(row -> row.start));
        }
        return result;
    }

    private static String text(JSONObject object, String key) {
        Object value = object == null ? null : object.opt(key);
        if (!(value instanceof String)) return "";
        String label = ((String)value).trim();
        return label.length() > 160 || UNSAFE.matcher(label).find() ? "" : label;
    }

    private static Instant moment(JSONObject object, String key) {
        if (object == null || !object.has(key)) return null;
        try { return Instant.parse(object.optString(key,"")); }
        catch (DateTimeException invalid) { return null; }
    }
}
