// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import uk.blackyt.app.BbcSchedule.Broadcast;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class BbcScheduleTest {
    static final LocalDate DAY = LocalDate.parse("2026-12-14");
    static final BbcStation XTRA = BbcStation.fromPage("https://www.bbc.co.uk/sounds/play/live/bbc_1xtra");
    private static final String BBC = "https://www.bbc.co.uk/";
    private static final String SEANI = "1Xtra's Dancehall Show with Seani B";
    private static final Instant NOW = Instant.parse("2026-12-14T00:30:00Z");

    // Reduced public field structure. Three IDs for a single broadcast must never be confused.
    static JSONObject slot(String episode, String name, String pid, String start, String end) throws Exception {
        return new JSONObject().put("id","p0pmtx1s").put("service_id","bbc_1xtra")
                .put("urn","urn:bbc:radio:episode:" + episode)
                .put("start",start).put("end",end)
                .put("titles",new JSONObject().put("primary",name).put("secondary","Selector mix"))
                .put("container",new JSONObject().put("type","brand").put("id",pid).put("title",name))
                .put("playable_item",new JSONObject().put("id","m0034cfk").put("urn","urn:bbc:radio:episode:"+episode)
                        .put("availability",new JSONObject().put("from","2026-12-03T23:00:00Z")
                                .put("to","2027-01-20T01:00:00Z")));
    }

    static String json(JSONObject... entries) throws JSONException {
        JSONArray data = new JSONArray();
        for (JSONObject row : entries) data.put(row);
        return new JSONObject().put("data",data).toString();
    }

    static JSONObject target(LocalDate day) throws Exception {
        return slot("m00354d7","DJ Target","b0071ryj",day+"T19:00:00Z",day+"T21:00:00Z");
    }

    private JSONObject first() throws Exception {
        return slot("m0034l3c",SEANI,"b0071rql","2026-12-14T00:00:00Z","2026-12-14T00:30:00Z");
    }

    private JSONObject second() throws Exception {
        return slot("m0034cfl",SEANI,"b0071rql","2026-12-14T00:30:00Z","2026-12-14T01:00:00Z");
    }

    @Test public void repeatedShowsHaveOneStableFavouriteAndSeparateEpisodeAndLiveLinks() throws Exception {
        List<Broadcast> day = BbcSchedule.parse(XTRA,DAY,json(second(),first(),first()));
        assertEquals(2,day.size());
        assertEquals("00:00 – 00:30",day.get(0).time());
        assertEquals(day.get(0).show.key,day.get(1).show.key);
        assertEquals(BBC+"sounds/brand/b0071rql",day.get(0).show.page);
        assertEquals(SEANI,day.get(0).show.name);
        assertFalse(day.get(0).show.episode);
        assertEquals("Episode",day.get(0).action(NOW));
        assertEquals(BBC+"sounds/play/m0034l3c",day.get(0).page(NOW));
        assertFalse(day.get(0).onAir(NOW));
        assertTrue(day.get(1).onAir(NOW));
        assertEquals(XTRA.live,day.get(1).page(NOW));
        assertEquals(BBC+"sounds/play/m0034cfl",day.get(1).page(NOW.plusSeconds(1800)));
        assertEquals(BBC+"programmes/m0034cfl",day.get(1).page(Instant.parse("2027-01-20T01:00:00Z")));
    }

    @Test public void weekSearchFindsTheNextSlotAndKeepsDifferentProgrammesWithTheSameName() throws Exception {
        JSONObject another = slot("m0034cfm",SEANI,"a9876543","2026-12-14T02:00:00Z","2026-12-14T03:00:00Z");
        List<Broadcast> day = BbcSchedule.parse(XTRA,DAY,json(first(),second(),another,target(DAY)));
        List<Broadcast> result = BbcSchedule.filter(day,"Séani dancehall",true,NOW);
        assertEquals(2,result.size());
        assertEquals(NOW,result.get(0).start);
        assertEquals(3,BbcSchedule.filter(day,"1 xtra",false,NOW).size());
        assertEquals(3,BbcSchedule.filter(day,"selector",true,NOW).size());
        assertEquals(1,BbcSchedule.filter(day,"TARGET",true,NOW).size());
        assertTrue(BbcSchedule.filter(day,"tomorrow morning",false,NOW).isEmpty());
        assertEquals(3,BbcSchedule.filter(day,"",true,NOW.plusSeconds(10800)).size());
    }

    @Test public void anExactShowNameComesBeforeOtherShowsAndGuestCredits() throws Exception {
        JSONObject guest = first();
        guest.getJSONObject("titles").put("secondary","DJ Target sits in");
        JSONObject other = slot("m003abcd","Pre-Party with DJ Target","p0cygr43",
                "2026-12-14T01:00:00Z","2026-12-14T02:00:00Z");
        List<Broadcast> matches = BbcSchedule.filter(BbcSchedule.parse(XTRA,DAY,json(guest,other,target(DAY))),
                "dj target",true,NOW);
        assertEquals(3,matches.size());
        assertEquals("DJ Target",matches.get(0).show.name);
        assertEquals("Pre-Party with DJ Target",matches.get(1).show.name);
        assertEquals("DJ Target sits in",matches.get(2).subtitle);
        assertEquals(2,matches.get(2).relevance("DJ Target"));
    }

    @Test public void programmeSeriesStandaloneAndUpcomingDetailsAreDistinguished() throws Exception {
        JSONObject upcoming = target(DAY).put("playable_item",JSONObject.NULL);
        JSONObject series = first();
        series.getJSONObject("container").put("type","series").put("id","m0035gr4");
        JSONObject single = second().put("container",JSONObject.NULL);
        List<Broadcast> day = BbcSchedule.parse(XTRA,DAY,json(series,single,upcoming));
        assertEquals(BBC+"sounds/series/m0035gr4",day.get(0).show.page);
        assertTrue(day.get(1).show.episode);
        assertEquals(BBC+"programmes/m0034cfl",day.get(1).show.page);
        assertEquals(BBC+"sounds/brand/b0071ryj",day.get(2).show.page);
        assertEquals("Details",day.get(2).action(NOW));
        assertEquals(BBC+"programmes/m00354d7",day.get(2).page(NOW));
    }

    @Test public void calendarDayEndsAtUkMidnightIncludingClockChanges() throws Exception {
        LocalDate spring = LocalDate.parse("2026-03-29");
        JSONObject skip = first().put("start","2026-03-28T23:30:00Z").put("end","2026-03-29T00:00:00Z");
        JSONObject across = second().put("start","2026-03-28T23:55:00Z").put("end","2026-03-29T00:15:00Z");
        JSONObject change = target(spring).put("start","2026-03-29T00:30:00Z").put("end","2026-03-29T02:30:00Z");
        JSONObject tomorrow = target(spring).put("start","2026-03-29T23:00:00Z").put("end","2026-03-30T00:00:00Z");
        List<Broadcast> day = BbcSchedule.parse(XTRA,spring,json(tomorrow,skip,across,change));
        assertEquals(2,day.size());
        assertEquals("23:55 – 00:15",day.get(0).time());
        assertEquals("00:30 – 03:30",day.get(1).time());
        assertEquals(1,BbcSchedule.parse(XTRA,spring.plusDays(1),json(tomorrow)).size());
        JSONObject autumn = first().put("start","2026-10-24T23:01:00Z").put("end","2026-10-25T23:59:00Z");
        assertEquals("00:01 – 23:59",BbcSchedule.parse(XTRA,LocalDate.parse("2026-10-25"),json(autumn)).get(0).time());
    }

    @Test public void rejectsOtherStationsBadTimesAndUntrustedAddressesWithoutDiscardingGoodRows() throws Exception {
        JSONObject good = target(DAY).put("image_url","https://elsewhere.example/any").put("url","javascript:bad");
        good.getJSONObject("playable_item").put("urn","urn:bbc:radio:episode:wrongpid");
        JSONObject invalidId = second().put("urn","urn:bbc:radio:episode:../../etc");
        invalidId.getJSONObject("container").put("id","https://other.example/a");
        JSONObject control = first();
        control.getJSONObject("container").put("title","evil\u202Elink");
        control.getJSONObject("titles").put("primary","a\nb");
        List<Broadcast> rows = BbcSchedule.parse(XTRA,DAY,json(invalidId,control,
                first().put("service_id","bbc_6music"),second().put("start","x"),
                target(DAY).put("end","2026-12-14T18:59:00Z"),good));
        assertEquals(1,rows.size());
        assertEquals(BBC+"programmes/m00354d7",rows.get(0).page(NOW));
        assertEquals(BBC+"sounds/brand/b0071ryj",rows.get(0).show.page);
        assertThrows(JSONException.class,() -> BbcSchedule.parse(XTRA,DAY,"<html>Nothing</html>"));
        assertThrows(JSONException.class,() -> BbcSchedule.parse(XTRA,DAY,"{}"));
        assertThrows(JSONException.class,() -> BbcSchedule.parse(XTRA,DAY,new String(new char[BbcSchedule.MAX_BYTES+1])));
    }

    @Test public void longerWorldServiceIdentifiersAreNotTruncated() throws Exception {
        JSONObject news = slot("w1730nl15styzsf","BBC News","p002vsmz","2026-12-14T09:00:00Z","2026-12-14T09:03:00Z")
                .put("service_id","bbc_world_service").put("playable_item",JSONObject.NULL);
        BbcStation world = BbcStation.fromPage(BBC+"sounds/schedules/bbc_world_service");
        assertEquals(BBC+"programmes/w1730nl15styzsf",BbcSchedule.parse(world,DAY,json(news)).get(0).page(NOW));
    }
}
