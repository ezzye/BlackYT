// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.HttpUrl;
import uk.blackyt.app.RadioProgramme.Credit;
import uk.blackyt.app.RadioProgramme.Episode;
import uk.blackyt.app.RadioProgramme.Episodes;
import uk.blackyt.app.RadioProgramme.Tracklist;

/** NTS public archive. Only use published names, dates, slugs, artists and titles. */
final class NtsProgramme implements RadioProgramme.Client {
    private static final int PAGE = 12;
    private static final String SLUG = "[a-z0-9][a-z0-9_-]{0,159}";
    private static final Pattern ALIAS = Pattern.compile(SLUG);
    private static final Pattern PAGE_URL = Pattern.compile("/shows/("+SLUG+")(?:/episodes/("+SLUG+"))?/?");
    private final RadioJson client;

    NtsProgramme() { this(new RadioJson()); }
    NtsProgramme(RadioJson client) { this.client = client; }

    static boolean slug(String value) { return ALIAS.matcher(value).matches(); }

    private static Matcher path(String url) {
        if (url.isEmpty()) return null;
        HttpUrl p = HttpUrl.get(url);
        if (!p.isHttps() || p.port() != 443 || !p.username().isEmpty() || !p.password().isEmpty()
                || !RadarLinks.host(url).equals("nts.live")) return null;
        Matcher match = PAGE_URL.matcher(p.encodedPath());
        return match.matches() ? match : null;
    }

    static String series(String url) {
        Matcher m = path(url);
        return m != null && m.group(2) == null ? m.group(1) : "";
    }

    static Episode fromPage(String url) {
        Matcher m = path(url);
        return m == null || m.group(2) == null ? null : new Episode(m.group(2),"","NTS","Episode","","",m.group(1));
    }

    private static HttpUrl.Builder archive(String alias) {
        if (!slug(alias)) throw new IllegalArgumentException("Invalid NTS show.");
        return new HttpUrl.Builder().scheme("https").host("www.nts.live")
                .addPathSegments("api/v2/shows").addPathSegment(alias).addPathSegment("episodes");
    }

    @Override public int pageSize() { return PAGE; }
    @Override public void cancel() { client.cancel(); }

    @Override public void episodes(String series, int offset, Consumer<Episodes> callback) {
        if (offset < 0 || offset > Integer.MAX_VALUE - PAGE) throw new IllegalArgumentException("Invalid NTS page.");
        HttpUrl url = archive(series).addQueryParameter("limit",String.valueOf(PAGE))
                .addQueryParameter("offset",String.valueOf(offset)).build();
        client.get(url,json -> parsePage(json,series,offset),new Episodes(Collections.emptyList(),-1),callback);
    }

    @Override public void tracks(Episode episode, Consumer<Tracklist> callback) {
        HttpUrl url = archive(episode.ntsShow).addPathSegment(episode.pid).build();
        if (!episode.date.isEmpty()) loadTracks(url,episode,callback);
        else {
            // A shared link has no display metadata. Resolve its published episode before requesting credits.
            client.get(url,json -> {
                Episode resolved = parseEpisode(new JSONObject(json),episode.ntsShow);
                if (resolved == null || !episode.pid.equals(resolved.pid)) throw new JSONException("Unrelated episode");
                return resolved;
            },null,resolved -> {
                if (resolved == null) callback.accept(null);
                else loadTracks(url,resolved,callback);
            });
        }
    }

    private void loadTracks(HttpUrl page, Episode episode, Consumer<Tracklist> callback) {
        HttpUrl url = page.newBuilder().addPathSegment("tracklist").build();
        client.get(url,NtsProgramme::credits,Collections.<Credit>emptyList(),rows ->
                callback.accept(rows == null ? null : new Tracklist(episode,rows,false)));
    }

    private static Episode parseEpisode(JSONObject item, String series) {
        if (item == null || !"published".equals(text(item,"status")) || !series.equals(text(item,"show_alias")))
            return null;
        String alias = text(item,"episode_alias"), name = text(item,"name");
        if (!slug(alias) || name.isEmpty()) return null;
        String date = RadioProgramme.date(RadioJson.moment(item,"broadcast"));
        return new Episode(alias,"","NTS",name,date,"",series);
    }

    static Episodes parsePage(String json, String series, int offset) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONObject pagination = root.getJSONObject("metadata").getJSONObject("resultset");
        JSONArray items = root.getJSONArray("results");
        if (items.length() > PAGE || pagination.getInt("offset") != offset)
            throw new JSONException("Unexpected NTS page");
        Set<String> seen = new HashSet<>();
        List<Episode> rows = new ArrayList<>();
        for (int i=0; i<items.length(); i++) {
            Episode item = parseEpisode(items.optJSONObject(i),series);
            if (item != null && seen.add(item.pid)) rows.add(item);
        }
        int next = offset + items.length();
        return new Episodes(rows,items.length()>0 && next<pagination.getInt("count") ? next : -1);
    }

    private static String text(JSONObject obj, String key) {
        String value = RadioJson.text(obj,key);
        return value.contains("://") ? "" : value;
    }

    static List<Credit> credits(String json) throws JSONException {
        JSONArray items = new JSONObject(json).getJSONArray("results");
        if (items.length() > 1024) throw new JSONException("Too many NTS credits");
        List<Credit> rows = new ArrayList<>();
        for (int i=0; i<items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            String artist = text(item,"artist"), title = text(item,"title");
            // Archive timestamps belong to the NTS supporter experience. Never read or display them.
            if (!artist.isEmpty() && !title.isEmpty()) rows.add(new Credit(artist,title,-1));
        }
        return Collections.unmodifiableList(rows);
    }
}
