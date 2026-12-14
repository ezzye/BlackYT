// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import uk.blackyt.app.RadioProgramme.Credit;
import uk.blackyt.app.RadioProgramme.Episode;
import uk.blackyt.app.RadioProgramme.Episodes;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class NtsProgrammeTest {
    private static final String SHOW = "ruby-savage";
    private static final String BASE = "https://www.nts.live/shows/"+SHOW;
    private static final String SLUG = "ruby-savage-13th-september-2026";
    private static final String PAGE = BASE+"/episodes/"+SLUG;

    private JSONObject episode() throws Exception {
        return new JSONObject().put("show_alias",SHOW).put("episode_alias",SLUG).put("status","published")
                .put("name","Radiant Life w/ Ruby Savage").put("broadcast","2026-09-13T09:00:00+00:00")
                .put("audio_sources",new JSONArray().put("https://example.invalid/ignored"));
    }

    private String episodes(JSONObject... rows) throws Exception {
        JSONArray results = new JSONArray();
        for (JSONObject r : rows) results.put(r);
        JSONObject counts = new JSONObject().put("count",50).put("limit",12).put("offset",12);
        return new JSONObject().put("metadata",new JSONObject().put("resultset",counts)).put("results",results).toString();
    }

    @Test public void onlyDirectHttpsArchiveUrlsWithSimpleSlugsCanSelectAFeed() {
        assertEquals(SHOW,NtsProgramme.series(BASE+"/?ref=tracker"));
        assertEquals("uk-garage-evolutions",NtsProgramme.series("https://nts.live/shows/uk-garage-evolutions"));
        assertNull(RadioProgramme.fromPage(BASE));
        assertEquals("",NtsProgramme.series(PAGE));
        assertEquals(PAGE,RadioProgramme.fromPage(PAGE+"?extra=tracking").player());
        for (String url : new String[]{PAGE.replace("https:","http:"),PAGE.replace("nts.live","nts.live.invalid"),
                PAGE.replace("www.","user@www."),PAGE.replace(".live/",".live:444/"),PAGE+"/music",
                BASE+"/episodes/a%2Fb",BASE+"/tracks/"+SLUG,"https://www.nts.live/schedule"}) {
            assertEquals("",NtsProgramme.series(url));
            assertNull(RadioProgramme.fromPage(url));
        }
    }

    @Test public void ignoresDraftsForeignResultsAndDuplicateEpisodesWithoutLosingPagePosition() throws Exception {
        String rows = episodes(episode(),episode(),episode().put("status","draft"),episode().put("show_alias","another"),
                episode().put("episode_alias","../escape"));
        Episodes page = NtsProgramme.parsePage(rows,SHOW,12);
        assertEquals(17,page.next);
        assertEquals(1,page.rows.size());
        Episode item = page.rows.get(0);
        assertEquals("13 Sep 2026",item.date);
        assertEquals("NTS",item.show);
        assertEquals("Radiant Life w/ Ruby Savage",item.title);
        assertEquals(PAGE,item.player());
        assertEquals(PAGE,item.programme());
        assertEquals(SHOW,item.ntsShow);
        assertTrue(item.version.isEmpty());
        assertThrows(JSONException.class,() -> NtsProgramme.parsePage(rows,SHOW,0));
        assertEquals(-1,NtsProgramme.parsePage(episodes(),SHOW,12).next);
    }

    @Test public void publicArtistsAndTitlesAreKeptInOrderWithoutSupporterTimingOrServiceIds() throws Exception {
        JSONObject one = new JSONObject().put("artist","Nina Simone").put("title","Come Ye").put("offset",8)
                .put("isrc_id","ignored").put("deezer_track_id",1234);
        JSONObject two = new JSONObject().put("artist","The Carmets").put("title","Silver Moon Beach")
                .put("offset_estimate",206);
        JSONArray rows = new JSONArray().put(one).put(two).put(JSONObject.NULL).put(one)
                .put(new JSONObject().put("artist","https://example.invalid").put("title","Unsafe"))
                .put(new JSONObject().put("artist","No title"));
        List<Credit> credits = NtsProgramme.credits(new JSONObject().put("results",rows).toString());
        assertEquals(3,credits.size());
        assertEquals("Nina Simone",credits.get(0).artist);
        assertEquals("Silver Moon Beach",credits.get(1).title);
        assertEquals("Come Ye",credits.get(2).title);
        for (Credit credit : credits) assertEquals("",credit.offset);
        RadioProgramme.Tracklist list = new RadioProgramme.Tracklist(RadioProgramme.fromPage(PAGE),credits,false);
        assertEquals(PAGE,list.find(credits.get(0)).url);
        assertEquals("",list.find(credits.get(0)).note);
        assertThrows(JSONException.class,() -> NtsProgramme.credits("{\"other\":[]}"));
    }

    @Test public void providersCannotSendAnEpisodeToTheWrongService() {
        assertThrows(IllegalArgumentException.class,() -> new BbcProgrammeClient().tracks(
                RadioProgramme.fromPage(PAGE),t -> fail()));
        assertThrows(IllegalArgumentException.class,() -> new NtsProgramme().tracks(
                RadioProgramme.fromPage(BbcProgrammeTest.PLAYER),t -> fail()));
        assertThrows(IllegalArgumentException.class,() -> new NtsProgramme().episodes("../a",0,t -> fail()));
        assertThrows(IllegalArgumentException.class,() -> new NtsProgramme().episodes(SHOW,-1,t -> fail()));
        assertThrows(IllegalArgumentException.class,() -> new Episode(SLUG,"unexpected","NTS","Show","","",SHOW));
        assertThrows(IllegalArgumentException.class,() -> new RadioJson().get(
                okhttp3.HttpUrl.get("https://www.nts.live/other"),s -> s,"",s -> fail()));
    }
}
