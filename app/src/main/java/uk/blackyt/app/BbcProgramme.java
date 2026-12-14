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
import java.util.regex.Matcher;

import okhttp3.HttpUrl;
import uk.blackyt.app.RadarStore.ShowLink;
import uk.blackyt.app.RadioProgramme.Episode;
import uk.blackyt.app.RadioProgramme.Episodes;
import uk.blackyt.app.RadioProgramme.Credit;

import static uk.blackyt.app.RadioProgramme.date;
import static uk.blackyt.app.BbcSchedule.PID;
import static uk.blackyt.app.RadioJson.text;

/** Only public programme text and identifiers. Never consume stream, artwork or commercial URIs. */
final class BbcProgramme {
    static final int PAGE = 30;
    private BbcProgramme() {}

    static String series(ShowLink show) {
        return show.key.startsWith("bbc:") ? show.key.substring(4) : "";
    }

    static String episodeId(String page) {
        if (page.isEmpty()) return "";
        HttpUrl url = HttpUrl.get(page);
        if (!url.isHttps() || url.port() != 443 || !url.username().isEmpty() || !url.password().isEmpty()
                || !"bbc.co.uk".equals(RadarLinks.host(page))
                || !url.encodedPath().matches("/(?:sounds/play|programmes)/[a-z0-9]{8,16}/?")) return "";
        return url.pathSegments().get(url.encodedPath().startsWith("/sounds/") ? 2 : 1);
    }

    private static JSONObject root(String json) throws JSONException {
        if (json.length() > RadioJson.MAX_BYTES) throw new JSONException("Programme data too large");
        return new JSONObject(json);
    }

    static Episodes episodes(String json, String series, int offset) throws JSONException {
        JSONObject root = root(json);
        JSONArray data = root.getJSONArray("data");
        if (data.length() > PAGE || root.optInt("offset",offset) != offset)
            throw new JSONException("Unexpected series page");
        List<Episode> rows = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i=0; i<data.length(); i++) {
            JSONObject row = data.optJSONObject(i);
            if (row == null || !"playable_item".equals(text(row,"type"))) continue;
            JSONObject container = row.optJSONObject("container");
            if (!series.equals(text(container,"id"))) continue;
            Matcher urn = BbcSchedule.EPISODE.matcher(text(row,"urn"));
            String version = text(row,"id");
            if (!urn.matches() || !PID.matcher(version).matches()) continue;
            JSONObject titles = row.optJSONObject("titles");
            String name = text(container,"title");
            if (name.isEmpty()) name = text(titles,"primary");
            String title = text(titles,"entity_title");
            if (title.isEmpty()) title = text(titles,"secondary");
            if (title.isEmpty()) title = text(titles,"primary");
            if (name.isEmpty() || title.isEmpty() || !seen.add(urn.group(1))) continue;
            String date = date(RadioJson.moment(row.optJSONObject("release"),"date"));
            rows.add(new Episode(urn.group(1),version,name,title,date,text(row.optJSONObject("duration"),"label")));
        }
        int next = offset + data.length();
        return new Episodes(rows,data.length() > 0 && next < root.optInt("total",0) ? next : -1);
    }

    /** Some edited replays have no segments. Use only this episode's canonical audio version. */
    static Episode original(String json, String pid) throws JSONException {
        JSONObject row = root(json).getJSONObject("programme");
        if (!pid.equals(text(row,"pid")) || !"episode".equals(text(row,"type"))
                || !"audio".equals(text(row,"media_type"))) throw new JSONException("Unrelated programme");
        JSONArray versions = row.getJSONArray("versions");
        if (versions.length() > 64) throw new JSONException("Unexpected version list");
        for (int i=0; i<versions.length(); i++) {
            JSONObject version = versions.optJSONObject(i);
            if (version == null || version.optInt("canonical",0) != 1) continue;
            String id = text(version,"pid");
            if (!PID.matcher(id).matches()) continue;
            JSONObject names = row.optJSONObject("display_title");
            String show = text(names,"title"), title = text(names,"subtitle");
            if (show.isEmpty()) show = "BBC Sounds";
            if (title.isEmpty()) title = text(row,"title");
            return new Episode(pid,id,show,title.isEmpty() ? show : title,
                    date(RadioJson.moment(row,"first_broadcast_date")),"");
        }
        return null;
    }

    static List<Credit> credits(String json) throws JSONException {
        JSONArray data = root(json).getJSONArray("data");
        if (data.length() > 1024) throw new JSONException("Too many credits");
        List<Credit> rows = new ArrayList<>();
        for (int i=0; i<data.length(); i++) {
            JSONObject row = data.optJSONObject(i);
            if (row == null || !"music".equals(text(row,"segment_type"))) continue;
            JSONObject titles = row.optJSONObject("titles");
            String artist = text(titles,"primary"), title = text(titles,"secondary");
            if (artist.isEmpty() || title.isEmpty() || artist.contains("://") || title.contains("://")) continue;
            JSONObject offset = row.optJSONObject("offset");
            Object raw = offset == null ? null : offset.opt("start");
            int start = raw instanceof Integer ? (Integer)raw : -1;
            rows.add(new Credit(artist,title,start));
        }
        return Collections.unmodifiableList(rows);
    }
}
