// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Handler;
import android.os.Looper;
import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Dns;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import uk.blackyt.app.RadarStore.Station;

/** Anonymous, explicit lookups of website metadata. Never fetch a candidate link or a stream. */
final class StationDirectory {
    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_ROWS = 80;
    private static final Pattern MEDIA = Pattern.compile("(?i).+\\.(?:m3u8?|pls|mp3|aacp?|flac|ogg|opus|wma|wav|mp4|m4a|asx|mpd)(?:/.*)?$");
    private static final Pattern TEXT_CONTROLS = Pattern.compile("[\\p{C}\\p{Zl}\\p{Zp}]+");
    private static final Pattern IP_OR_PRIVATE = Pattern.compile(
            "(?:[0-9.]+|(?:.*\\.)?(?:localhost|lan|internal|local|localdomain|onion|invalid|arpa|home|test))");
    interface Listener {
        void results(List<Station> stations, boolean unavailable);
    }

    private static final class Network {
        // Radio Browser publishes its current mirrors in the all.api DNS pool.
        static final OkHttpClient CLIENT = new OkHttpClient.Builder()
                .dns(host -> {
                    List<InetAddress> pool = new ArrayList<>(Dns.SYSTEM.lookup(host));
                    Collections.shuffle(pool);
                    return pool;
                })
                .followRedirects(false).followSslRedirects(false)
                .retryOnConnectionFailure(true)
                .connectTimeout(5, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS)
                .callTimeout(12, TimeUnit.SECONDS).build();
    }
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Call.Factory calls;
    private Call active;

    StationDirectory() { this(request -> Network.CLIENT.newCall(request)); }
    StationDirectory(Call.Factory calls) { this.calls = calls; }

    static HttpUrl requestUrl(String input, boolean genre, boolean ukOnly) {
        String text = input.trim();
        if (text.length()<2 || text.length()>80 || TEXT_CONTROLS.matcher(text).find() || text.contains("://"))
            throw new IllegalArgumentException("Enter a name or genre of 2 to 80 characters.");
        HttpUrl.Builder url = new HttpUrl.Builder().scheme("https").host("all.api.radio-browser.info")
                .addPathSegments("json/stations/search")
                // Radio Browser matches genre tags case-sensitively and stores them in lower case.
                .addQueryParameter(genre ? "tag" : "name", genre ? text.toLowerCase(Locale.ROOT) : text)
                .addQueryParameter("hidebroken","true")
                .addQueryParameter("order","clickcount").addQueryParameter("reverse","true")
                .addQueryParameter("limit",String.valueOf(MAX_ROWS));
        if (ukOnly) url.addQueryParameter("countrycode","GB");
        return url.build();
    }

    static String webSearch(String query, boolean uk) {
        return new HttpUrl.Builder().scheme("https").host("www.google.com").addPathSegment("search")
                .addQueryParameter("q", query.trim() + (uk ? " UK" : "") + " radio station listen live official site")
                .build().toString();
    }

    void cancel() {
        if (active != null) { active.cancel(); active = null; }
    }

    void search(String query, boolean genre, boolean ukOnly, Listener listener) {
        cancel();
        Request request = new Request.Builder().url(requestUrl(query,genre,ukOnly))
                .header("User-Agent","BlackbirdRadioClub/" + BuildConfig.VERSION_NAME)
                .header("Accept","application/json").build();
        active = calls.newCall(request);
        active.enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException error) { deliver(call, null); }
            @Override public void onResponse(Call call, Response response) {
                List<Station> result = null;
                try (Response r = response) {
                    ResponseBody body = r.body();
                    if (r.isSuccessful() && body != null && body.contentLength() <= MAX_BYTES
                            && !body.source().request(MAX_BYTES+1L)) {
                        result = parse(body.string(),ukOnly);
                    }
                } catch (IOException | JSONException | RuntimeException ignored) {
                    // Never send the query, response or a user's station list to the logs.
                }
                deliver(call, result);
            }
            private void deliver(Call call, List<Station> result) {
                main.post(() -> {
                    if (call != active || call.isCanceled()) return;
                    active = null;
                    listener.results(result == null ? Collections.emptyList() : result, result == null);
                });
            }
        });
    }

    static List<Station> parse(String json, boolean ukOnly) throws JSONException {
        if (json.length() > MAX_BYTES) throw new JSONException("Station list too large");
        JSONArray data = new JSONArray(json);
        List<Station> stations = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i=0; i<Math.min(MAX_ROWS, data.length()); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null || item.optInt("lastcheckok",0)!=1) continue;
            String country = string(item, "countrycode").toUpperCase(Locale.ROOT);
            if (ukOnly && !country.equals("GB")) continue;
            String name = string(item,"name");
            String link = string(item,"homepage");
            if (name.isEmpty() || name.length()>90 || !link.regionMatches(true,0,"https://",0,8)) continue;
            try {
                String page = RadarLinks.url(link);
                if (!publicPage(page) || pointsToStream(page, string(item, "url"))
                        || pointsToStream(page, string(item, "url_resolved"))) continue;
                BbcStation bbc = BbcStation.fromPage(page);
                if (bbc == null && (RadarLinks.host(page).equals("bbc.co.uk") || RadarLinks.host(page).equals("bbc.com")))
                    continue;
                if (!seen.add(RadarLinks.stationKey(page))) continue;
                String note = country.matches("[A-Z]{2}") ? country : "";
                String tags = string(item,"tags").replaceAll("\\s*,\\s*", " · ");
                if (!tags.isEmpty() && tags.length() <= 84)
                    note = note.isEmpty() ? tags : note + " · " + tags;
                stations.add(bbc != null ? bbc.station()
                        : new Station(null, name, page, note, "", Collections.emptyList()));
            } catch (IllegalArgumentException invalid) {
                // A bad row does not hide the other stations.
            }
        }
        return stations;
    }

    private static String string(JSONObject item, String key) {
        Object value = item.opt(key);
        if (!(value instanceof String)) return "";
        String raw = ((String)value).trim();
        return TEXT_CONTROLS.matcher(raw).find() ? "" : raw;
    }

    private static boolean pointsToStream(String page, String audio) {
        if (audio.isEmpty()) return false;
        HttpUrl stream = HttpUrl.parse(audio);
        if (stream == null) return false;
        HttpUrl website = HttpUrl.get(page);
        return website.host().equals(stream.host()) && website.encodedPath().equals(stream.encodedPath());
    }

    private static boolean publicPage(String url) {
        HttpUrl parsed = HttpUrl.get(url);
        if (parsed.port() != 443 || IP_OR_PRIVATE.matcher(parsed.host()).matches()
                || MEDIA.matcher(parsed.encodedPath()).matches()) return false;
        for (String key : parsed.queryParameterNames())
            if (key.matches("(?i)token|access_token|auth|password|key|api_key|signature")) return false;
        return true;
    }
}
