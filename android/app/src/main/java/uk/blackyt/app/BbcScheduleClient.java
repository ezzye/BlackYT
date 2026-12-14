// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONException;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import uk.blackyt.app.BbcSchedule.Broadcast;

/** The only external input is a bundled service ID and a calendar day. No lookup uses a search term. */
final class BbcScheduleClient {
    private static final long TTL = TimeUnit.MINUTES.toMillis(5);
    private static final class Network {
        static final OkHttpClient CLIENT = new OkHttpClient.Builder()
                .followRedirects(false).followSslRedirects(false)
                .connectTimeout(5,TimeUnit.SECONDS).readTimeout(8,TimeUnit.SECONDS)
                .callTimeout(12,TimeUnit.SECONDS).build();
    }
    private static final class Day {
        final long fetched = SystemClock.elapsedRealtime();
        final List<Broadcast> rows;
        Day(List<Broadcast> rows) { this.rows = rows; }
    }

    interface Listener {
        void loaded(List<Broadcast> entries, int daysAvailable, boolean unavailable);
    }

    private final BbcStation station;
    private final Call.Factory calls;
    private final Handler main = new Handler(Looper.getMainLooper());
    // Scoped to one open schedule. Avoid downloading today's listings twice when switching to a week.
    private final Map<LocalDate,Day> cache = new HashMap<>();
    private Call active;

    BbcScheduleClient(BbcStation station) { this(station,request -> Network.CLIENT.newCall(request)); }
    BbcScheduleClient(BbcStation station, Call.Factory calls) {
        this.station = station;
        this.calls = calls;
    }

    void cancel() {
        if (active != null) { active.cancel(); active = null; }
    }

    void load(LocalDate first, boolean week, Listener listener) {
        cancel();
        next(first,week ? 7 : 1,0,new ArrayList<>(),0,listener);
    }

    /** Fetch requested days serially. On a network error stop promptly and keep any usable days. */
    private void next(LocalDate day, int count, int done, List<Broadcast> rows, int available, Listener listener) {
        if (done == count) {
            listener.loaded(Collections.unmodifiableList(rows),available,false);
            return;
        }
        Day cached = cache.get(day);
        if (cached != null && SystemClock.elapsedRealtime() - cached.fetched < TTL) {
            rows.addAll(cached.rows);
            next(day.plusDays(1),count,done+1,rows,available+1,listener);
            return;
        }
        HttpUrl url = new HttpUrl.Builder().scheme("https").host("rms.api.bbc.co.uk")
                .addPathSegments("v2/broadcasts/schedules").addPathSegment(station.code)
                .addPathSegment(day.toString()).build();
        Request request = new Request.Builder().url(url).header("User-Agent","BlackYT/" + BuildConfig.VERSION_NAME)
                .header("Accept","application/json").build();
        active = calls.newCall(request);
        active.enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException error) { deliver(call,null); }
            @Override public void onResponse(Call call, Response response) {
                List<Broadcast> listings = null;
                try (Response r = response) {
                    ResponseBody body = r.body();
                    if (r.isSuccessful() && body != null && body.contentLength() <= BbcSchedule.MAX_BYTES
                            && !body.source().request(BbcSchedule.MAX_BYTES + 1L)) {
                        listings = BbcSchedule.parse(station,day,body.string());
                    } else if (r.code() == 404) listings = Collections.emptyList();
                } catch (IOException | JSONException | RuntimeException ignored) {
                    // A failed or changed feed must leave the BBC website and saved favourites usable.
                }
                deliver(call,listings);
            }
            private void deliver(Call call, List<Broadcast> result) {
                main.post(() -> {
                    if (call != active || call.isCanceled()) return;
                    active = null;
                    if (result == null) {
                        listener.loaded(Collections.unmodifiableList(rows),available,true);
                        return;
                    }
                    if (!result.isEmpty()) {
                        cache.put(day,new Day(result));
                        rows.addAll(result);
                    }
                    next(day.plusDays(1),count,done+1,rows,available+(result.isEmpty()?0:1),listener);
                });
            }
        });
    }
}
