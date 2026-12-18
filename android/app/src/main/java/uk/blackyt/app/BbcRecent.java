// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import okhttp3.HttpUrl;
import okhttp3.Headers;
import uk.blackyt.app.RadarStore.Find;
import static uk.blackyt.app.RadioJson.text;

/** Station IDs come from the app catalogue. Only the first explicitly flagged credit can be current. */
final class BbcRecent {
    static final List<String> PICKS = Collections.unmodifiableList(Arrays.asList(
            "bbc_radio_one", "bbc_1xtra", "bbc_radio_two", "bbc_6music",
            "bbc_radio_one_dance", "bbc_radio_one_anthems", "bbc_asian_network",
            "bbc_radio_three_unwind", "bbc_radio_six_indie_forever"));
    final String artist, title, timing;
    final boolean onAir;

    private BbcRecent(String artist, String title, boolean onAir, String timing) {
        this.timing = timing;
        this.artist = artist;
        this.title = title;
        this.onAir = onAir;
    }

    static BbcStation station(String code) {
        for (BbcStation b : BbcStation.ALL) if (b.code.equals(code)) return b;
        return null;
    }

    static HttpUrl url(BbcStation b) {
        if (b == null || station(b.code) != b) throw new IllegalArgumentException("Choose a BBC station.");
        return new HttpUrl.Builder().scheme("https").host("rms.api.bbc.co.uk")
                .addPathSegments("v2/services").addPathSegment(b.code)
                .addPathSegments("segments/latest").addQueryParameter("limit","10").build();
    }

    static boolean recent(Headers headers, long now) {
        // The server permits hours of stale data on failure. A timestamp is required for a live label.
        java.util.Date date = headers.getDate("Date");
        if (date == null || Math.abs(now - date.getTime()) > 90000L) return false;
        String age = headers.get("Age");
        if (age == null) return true;
        try { long seconds = Long.parseLong(age); return seconds >= 0 && seconds <= 90; }
        catch (NumberFormatException ignored) { return false; }
    }

    static List<BbcRecent> parse(String json, boolean fresh) throws JSONException {
        if (json.length()>RadioJson.MAX_BYTES) throw new JSONException("Oversized station response");
        JSONArray list = new JSONObject(json).getJSONArray("data");
        if (list.length()>32) throw new JSONException("Unexpected station response");
        List<BbcRecent> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i=0; i<list.length() && out.size()<10; i++) {
            JSONObject row = list.optJSONObject(i);
            if (row==null || !"segment_item".equals(text(row,"type"))
                    || !"music".equals(text(row,"segment_type"))) continue;
            JSONObject titles = row.optJSONObject("titles");
            String artist = text(titles,"primary"), title = text(titles,"secondary");
            if (artist.isEmpty() || title.isEmpty() || artist.contains("://") || title.contains("://")
                    || !seen.add((artist+"\n"+title).toLowerCase(Locale.ROOT))) continue;
            JSONObject offset = row.optJSONObject("offset");
            boolean current = fresh && i == 0 && offset != null && Boolean.TRUE.equals(offset.opt("now_playing"));
            String label = text(offset,"label").toLowerCase(Locale.UK);
            // Credit labels are relative to the feed snapshot, never the phone's playhead.
            String timing = "Recent track";
            if (current) timing = "On air when checked";
            else if (fresh && label.matches("(?:[0-9]{1,3} minutes?|less than a minute) ago"))
                timing = label.replace(" ago"," before check");
            out.add(new BbcRecent(artist,title,current,timing));
        }
        return Collections.unmodifiableList(out);
    }

    Find find(BbcStation station,long checkedAt) {
        return new Find(null,station.name,station.live,artist,title,"","",checkedAt,false);
    }
}
