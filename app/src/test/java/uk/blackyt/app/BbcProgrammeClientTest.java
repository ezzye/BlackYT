// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Looper;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import uk.blackyt.app.RadioProgramme.Episode;
import uk.blackyt.app.RadioProgramme.Episodes;
import uk.blackyt.app.RadioProgramme.Tracklist;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import static uk.blackyt.app.BbcProgrammeTest.*;
import static uk.blackyt.app.BbcScheduleTest.json;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class BbcProgrammeClientTest {
    private static final String API = "https://rms.api.bbc.co.uk/v2/";
    private static final String EMPTY = "{\"data\":[]}";
    private static final Episode WED = new Episode("m0034ycq","p0psgfn6","DJ Target","WhatsApp Wednesday!","","");
    private final List<Request> requests = new ArrayList<>();
    private OkHttpClient http;

    private BbcProgrammeClient feed(Object... responses) {
        http = new OkHttpClient.Builder().addInterceptor(chain -> {
            Object next = responses[requests.size() % responses.length];
            requests.add(chain.request());
            int code = next instanceof Integer ? (Integer)next : 200;
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(code).message("Test").body(ResponseBody.create(next.toString(),
                            MediaType.get("application/json"))).build();
        }).build();
        return new BbcProgrammeClient(new RadioJson(http));
    }

    private void await() throws Exception {
        for (int i=0;i<400;i++) {
            shadowOf(Looper.getMainLooper()).idle();
            if (http.dispatcher().runningCallsCount()==0) {
                shadowOf(Looper.getMainLooper()).idle();
                if (http.dispatcher().runningCallsCount()==0) return;
            }
            Thread.sleep(10);
        }
        fail("Programme request timed out");
    }

    @After public void close() {
        if (http != null) {
            http.dispatcher().cancelAll();
            http.dispatcher().executorService().shutdownNow();
        }
    }

    @Test public void oneAnonymousRequestPerSelectionNoExternalProviderLinks() throws Exception {
        BbcProgrammeClient client = feed(json(item()),json(chip()));
        AtomicReference<Episodes> list = new AtomicReference<>();
        AtomicReference<Tracklist> result = new AtomicReference<>();
        assertTrue(requests.isEmpty());
        client.episodes(SHOW,0,list::set);
        await();
        assertEquals(1,requests.size());
        assertEquals(API+"programmes/playable?container="+SHOW+"&sort=sequential&type=episode&experience=domestic&limit=30&offset=0",
                requests.get(0).url().toString());
        client.tracks(list.get().rows.get(0),result::set);
        await();
        assertEquals(2,requests.size());
        assertEquals(API+"versions/"+VERSION+"/segments",requests.get(1).url().toString());
        assertEquals(MIX,result.get().rows.get(0).title);
        assertFalse(result.get().original);
        for (Request req : requests) {
            assertEquals("GET",req.method());
            assertEquals("application/json",req.header("Accept"));
            assertNull(req.header("Authorization"));
            assertNull(req.header("Cookie"));
        }
    }

    @Test public void emptyEditedReplayChecksOnlyItsOriginalAndLabelsTheSource() throws Exception {
        BbcProgrammeClient client = feed(EMPTY,original("m0034ycq","m0034ycn"),json(chip()));
        AtomicReference<Tracklist> found = new AtomicReference<>();
        client.tracks(WED,found::set);
        await();
        assertEquals(3,requests.size());
        assertEquals(API+"versions/p0psgfn6/segments",requests.get(0).url().toString());
        assertEquals("https://www.bbc.co.uk/programmes/m0034ycq.json",requests.get(1).url().toString());
        assertEquals(API+"versions/m0034ycn/segments",requests.get(2).url().toString());
        assertSame(WED,found.get().episode);
        assertTrue(found.get().original);
        assertEquals(1,found.get().rows.size());
    }

    @Test public void sharedEpisodeWithoutVersionUsesVerifiedMetadata() throws Exception {
        BbcProgrammeClient client = feed(original("m0034ycq","m0034ycn"),json(chip()));
        AtomicReference<Tracklist> found = new AtomicReference<>();
        client.tracks(new Episode(WED.pid,"","BBC","BBC Sounds","",""),found::set);
        await();
        assertEquals(2,requests.size());
        assertEquals("DJ Target",found.get().episode.show);
        assertEquals("WhatsApp Wednesday!",found.get().episode.title);
        assertTrue(found.get().original);
    }

    @Test public void noCreditsDoesNotLoopOrTreatErrorsAsEmpty() throws Exception {
        BbcProgrammeClient client = feed(404,original(WED.pid,WED.version),503,"bad json",302,
                new String(new char[BbcSchedule.MAX_BYTES+2]),EMPTY,original("m0034yss","m0034ysr"));
        AtomicReference<Tracklist> result = new AtomicReference<>();
        client.tracks(WED,result::set);
        await();
        assertTrue(result.get().rows.isEmpty());
        assertEquals(2,requests.size());
        for (int i=0; i<5; i++) {
            AtomicBoolean delivered = new AtomicBoolean();
            client.tracks(WED,tracks -> { delivered.set(true); assertNull(tracks); });
            await();
            assertTrue(delivered.get());
        }
        assertEquals(8,requests.size());
    }

    @Test public void cancellationPreventsFallbackAndLatePresentation() throws Exception {
        BbcProgrammeClient client = feed(EMPTY);
        AtomicBoolean delivered = new AtomicBoolean();
        client.tracks(WED,rows -> delivered.set(true));
        client.cancel();
        await();
        assertFalse(delivered.get());
        assertTrue(requests.size() <= 1);
        assertThrows(IllegalArgumentException.class,() -> client.episodes("../../secret",0,rows -> fail()));
        assertThrows(IllegalArgumentException.class,() -> client.episodes(SHOW,-1,rows -> fail()));
        assertThrows(IllegalArgumentException.class,() -> new Episode("../bad",VERSION,"a","b","",""));
    }
}
