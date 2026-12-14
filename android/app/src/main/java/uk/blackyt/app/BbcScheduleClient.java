// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.SystemClock;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.HttpUrl;
import uk.blackyt.app.BbcSchedule.Broadcast;

/** The only external input is a bundled service ID and a calendar day. No lookup uses a search term. */
final class BbcScheduleClient {
    private static final long TTL = TimeUnit.MINUTES.toMillis(5);
    private static final class Day {
        final long fetched = SystemClock.elapsedRealtime();
        final List<Broadcast> rows;
        Day(List<Broadcast> rows) { this.rows = rows; }
    }

    interface Listener {
        void loaded(List<Broadcast> entries, int daysAvailable, boolean unavailable);
    }

    private final BbcStation station;
    private final RadioJson client;
    // Scoped to one open schedule. Avoid downloading today's listings twice when switching to a week.
    private final Map<LocalDate,Day> cache = new HashMap<>();

    BbcScheduleClient(BbcStation station) { this(station,new RadioJson()); }
    BbcScheduleClient(BbcStation station, Call.Factory calls) { this(station,new RadioJson(calls)); }
    private BbcScheduleClient(BbcStation station, RadioJson client) {
        this.station = station;
        this.client = client;
    }

    void cancel() { client.cancel(); }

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
        client.get(url,json -> BbcSchedule.parse(station,day,json),Collections.<Broadcast>emptyList(),result -> {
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
}
