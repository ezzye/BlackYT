// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import uk.blackyt.app.RadarStore.Station;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class StationDirectoryTest {
    private JSONObject station(String name, String home) throws Exception {
        return new JSONObject().put("name",name).put("homepage",home).put("countrycode","GB")
                .put("url","https://audio.example/stream").put("lastcheckok",1);
    }

    @Test public void stationQueriesUseASeparateEscapedFieldAndOnlySendRequestedFilters() {
        HttpUrl url = StationDirectory.requestUrl("  R&B / 2-step ",true,true);
        assertEquals("https",url.scheme());
        assertEquals("all.api.radio-browser.info",url.host());
        assertEquals("/json/stations/search",url.encodedPath());
        assertEquals("r&b / 2-step",url.queryParameter("tag"));
        assertEquals("uk garage", StationDirectory.requestUrl("UK Garage", true, true).queryParameter("tag"));
        assertNull(url.queryParameter("name"));
        assertEquals("GB",url.queryParameter("countrycode"));
        assertEquals("true",url.queryParameter("hidebroken"));
        assertEquals("80",url.queryParameter("limit"));
        HttpUrl byName=StationDirectory.requestUrl("Jazz FM",false,false);
        assertEquals("Jazz FM",byName.queryParameter("name"));
        assertNull(byName.queryParameter("countrycode"));
        assertEquals("R&B UK radio station listen live official site",
                HttpUrl.get(StationDirectory.webSearch("R&B",true)).queryParameter("q"));
        for (String bad: new String[]{"", "x", "https://radio.example/", "ab\ncd"})
            assertThrows(IllegalArgumentException.class,()->StationDirectory.requestUrl(bad,false,false));
    }

    @Test public void parseKeepsDistinctStationWebsitesAndNeverImportsStreams() throws Exception {
        JSONArray rows = new JSONArray()
                .put(station("London","https://radio.example/live/").put("tags","garage, uk bass"))
                .put(station("Duplicate","https://radio.example/live?utm_source=other"))
                .put(station("Another channel","https://radio.example/live?channel=2"))
                .put(station("US","https://american.example").put("countrycode","US"))
                .put(station("Bogus label","https://www.bbc.co.uk/sounds/play/live:bbc_6music?ref=app"))
                .put(station("Unverified BBC alias","https://www.bbc.co.uk/unknown"))
                .put(station("Same as audio","https://audio.example/stream?name=FM"))
                .put(station("Resolved stream","https://player.example/play")
                        .put("url_resolved","https://player.example/play?token=abc"))
                .put(station("Broken","https://failed.example").put("lastcheckok",0))
                .put(station("","https://missing.example")).put(JSONObject.NULL);
        List<Station> stations = StationDirectory.parse(rows.toString(),true);
        assertEquals(3,stations.size());
        assertEquals("London",stations.get(0).name);
        assertEquals("GB · garage · uk bass",stations.get(0).note);
        assertEquals("https://radio.example/live/",stations.get(0).live);
        assertEquals("Another channel",stations.get(1).name);
        assertEquals("BBC Radio 6 Music",stations.get(2).name);
        assertEquals("https://www.bbc.co.uk/sounds/play/live/bbc_6music",stations.get(2).live);
        assertEquals(4,StationDirectory.parse(rows.toString(),false).size());
    }

    @Test public void skipsNonPagesAndBadEntriesWithoutDiscardingGoodResults() throws Exception {
        JSONArray rows = new JSONArray();
        for (String url : new String[]{"", "http://radio.example","intent://test.example","https://user:pw@radio.example",
                "https://192.168.1.1/list", "https://home.local/index","https://www.radio.example:8800/live",
                "https://a.example/music.mp3","https://play.example/all.PLS","https://audio.example/file.m3u8",
                "https://tokens.example/home?access_token=abc","https://bad.example/\u202Efoo"})
            rows.put(station("Ignore",url));
        rows.put(station("Original\u202Etrack","https://evil.example"));
        rows.put(station("Valid","https://good.example/"));
        List<Station> keep=StationDirectory.parse(rows.toString(),false);
        assertEquals(1,keep.size());
        assertEquals("Valid",keep.get(0).name);
        assertThrows(org.json.JSONException.class,()->StationDirectory.parse("<html>Unavailable</html>",false));
        assertThrows(org.json.JSONException.class,()->StationDirectory.parse(new String(new char[524289]),false));
    }

    @Test public void explicitRequestOnlyNoAutoFetchOfThirdPartyPages() throws Exception {
        String json=new JSONArray().put(station("One","https://station.example/")).toString();
        AtomicInteger requests=new AtomicInteger();
        AtomicReference<Request> rq=new AtomicReference<>();
        OkHttpClient client=new OkHttpClient.Builder().addInterceptor(chain->{
            requests.incrementAndGet();
            rq.set(chain.request());
            return response(chain.request(),200,json);
        }).build();
        StationDirectory d = new StationDirectory(client);
        assertEquals(0,requests.get());
        AtomicReference<List<Station>> result = new AtomicReference<>();
        d.search("one",false,false,(s,failed)->{ assertFalse(failed);result.set(s); });
        await(client);
        assertEquals(1,requests.get());
        assertEquals("all.api.radio-browser.info",rq.get().url().host());
        assertTrue(rq.get().header("User-Agent").startsWith("BlackbirdRadioClub/"));
        assertEquals("One",result.get().get(0).name);
    }

    @Test public void offlineErrorsOversizeAndInvalidResponsesAreRecoverable() throws Exception {
        for (int code : new int[]{0,503,302,200,413}) {
            OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain->{
                if (code==0) throw new IOException("Offline");
                if (code==413) return response(chain.request(),200,new String(new char[600000]));
                return response(chain.request(),code,"<html>no station data</html>");
            }).build();
            StationDirectory d = new StationDirectory(client);
            AtomicInteger errors=new AtomicInteger();
            d.search("station",false,true,(s,failed)->{ if (failed && s.isEmpty()) errors.incrementAndGet(); });
            await(client);
            assertEquals("Response "+code,1,errors.get());
        }
    }

    @Test public void cancellationPreventsAnOldResultFromReplacingASecondQuery() throws Exception {
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1);
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain->{
            if ("first".equals(chain.request().url().queryParameter("name"))) {
                started.countDown();
                try { release.await(4,TimeUnit.SECONDS); }
                catch (InterruptedException e) { throw new IOException(e); }
            }
            return response(chain.request(),200,"[]");
        }).build();
        StationDirectory d=new StationDirectory(client);
        AtomicInteger stale = new AtomicInteger(), good = new AtomicInteger();
        d.search("first",false,false,(s,failed)->stale.incrementAndGet());
        assertTrue(started.await(3,TimeUnit.SECONDS));
        d.search("second",false,false,(s,failed)->{ if (!failed) good.incrementAndGet(); });
        release.countDown();
        await(client);
        assertEquals(1,good.get());
        assertEquals(0,stale.get());
    }

    private Response response(Request request, int code, String value) {
        return new Response.Builder().code(code).message("Test").request(request).protocol(Protocol.HTTP_1_1)
                .body(ResponseBody.create(value,MediaType.get("application/json"))).build();
    }

    private void await(OkHttpClient client) throws Exception {
        for(int i=0; i<150 && client.dispatcher().runningCallsCount()>0; i++) Thread.sleep(20);
        assertEquals(0,client.dispatcher().runningCallsCount());
        shadowOf(Looper.getMainLooper()).idle();
        client.dispatcher().executorService().shutdown();
    }
}
