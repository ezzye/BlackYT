// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import okhttp3.HttpUrl;
import uk.blackyt.app.RadioProgramme.Credit;
import uk.blackyt.app.RadioProgramme.Episode;
import uk.blackyt.app.RadioProgramme.Episodes;
import uk.blackyt.app.RadioProgramme.Tracklist;

/** Construct links locally from validated BBC IDs. One tap only loads the requested page or episode. */
final class BbcProgrammeClient implements RadioProgramme.Client {
    private final RadioJson client;
    BbcProgrammeClient() { this(new RadioJson()); }
    BbcProgrammeClient(RadioJson client) { this.client = client; }

    @Override public int pageSize() { return BbcProgramme.PAGE; }
    @Override public void cancel() { client.cancel(); }

    private static HttpUrl.Builder api() {
        return new HttpUrl.Builder().scheme("https").host("rms.api.bbc.co.uk").addPathSegment("v2");
    }

    @Override public void episodes(String series, int offset, Consumer<Episodes> callback) {
        if (!BbcSchedule.PID.matcher(series).matches() || offset < 0 || offset > Integer.MAX_VALUE - BbcProgramme.PAGE)
            throw new IllegalArgumentException("Invalid BBC series page.");
        HttpUrl url = api().addPathSegments("programmes/playable")
                .addQueryParameter("container",series).addQueryParameter("sort","sequential")
                .addQueryParameter("type","episode").addQueryParameter("experience","domestic")
                .addQueryParameter("limit",String.valueOf(BbcProgramme.PAGE))
                .addQueryParameter("offset",String.valueOf(offset)).build();
        client.get(url,json -> BbcProgramme.episodes(json,series,offset),new Episodes(Collections.emptyList(),-1),callback);
    }

    @Override public void tracks(Episode episode, Consumer<Tracklist> callback) {
        if (!episode.ntsShow.isEmpty()) throw new IllegalArgumentException("Expected a BBC episode.");
        if (episode.version.isEmpty()) {
            original(episode,callback);
            return;
        }
        segments(episode.version,rows -> {
            if (rows == null) callback.accept(null);
            else if (rows.isEmpty()) original(episode,callback);
            else callback.accept(new Tracklist(episode,rows,false));
        });
    }

    private void original(Episode replay, Consumer<Tracklist> callback) {
        HttpUrl url = HttpUrl.get(replay.programme() + ".json");
        client.get(url,json -> {
            Episode original = BbcProgramme.original(json,replay.pid);
            return original == null ? replay : original;
        },replay,original -> {
            if (original == null) callback.accept(null);
            else if (original.version.equals(replay.version))
                callback.accept(new Tracklist(replay,Collections.emptyList(),false));
            else segments(original.version,rows -> callback.accept(rows == null ? null :
                    new Tracklist(replay.version.isEmpty() ? original : replay,rows,true)));
        });
    }

    private void segments(String version, Consumer<List<Credit>> callback) {
        HttpUrl url = api().addPathSegment("versions").addPathSegment(version).addPathSegment("segments").build();
        client.get(url,BbcProgramme::credits,Collections.emptyList(),callback);
    }
}
