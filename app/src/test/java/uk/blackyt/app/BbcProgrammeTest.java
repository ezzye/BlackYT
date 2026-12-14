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
import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.RadarStore.ShowLink;

import static org.junit.Assert.*;
import static uk.blackyt.app.BbcScheduleTest.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class BbcProgrammeTest {
    static final String SHOW = "b0071ryj", PID = "m0034yss", VERSION = "m0034ysr";
    static final String PLAYER = "https://www.bbc.co.uk/sounds/play/" + PID;
    static final String MIX = "Deyah (Mak10 Remix) (feat. Mavado & Govana)";

    // Reduced fields from public BBC responses. No stream, account or listening data.
    static JSONObject item() throws Exception {
        return new JSONObject().put("type","playable_item").put("id",VERSION)
                .put("urn","urn:bbc:radio:episode:"+PID)
                .put("titles",new JSONObject().put("primary","DJ Target").put("secondary","Double Embargo!"))
                .put("container",new JSONObject().put("id",SHOW).put("type","brand").put("title","DJ Target"))
                .put("release",new JSONObject().put("date","2026-12-10T00:00:00Z"))
                .put("duration",new JSONObject().put("label","120 mins"))
                .put("player_url","https://example.invalid/ignore");
    }

    static JSONObject chip() throws Exception {
        return new JSONObject().put("segment_type","music")
                .put("titles",new JSONObject().put("primary","Chip").put("secondary",MIX))
                .put("offset",new JSONObject().put("start",85).put("end",287))
                .put("uris",new JSONArray().put(new JSONObject().put("uri","https://unrelated.example/audio")));
    }

    static String original(String pid, String version) throws Exception {
        JSONObject episode = new JSONObject().put("pid",pid).put("type","episode").put("media_type","audio")
                .put("display_title",new JSONObject().put("title","DJ Target").put("subtitle","WhatsApp Wednesday!"))
                .put("first_broadcast_date","2026-12-09T19:00:00Z")
                .put("versions",new JSONArray().put(new JSONObject().put("pid","p0psgfn6").put("canonical",0))
                        .put(new JSONObject().put("pid",version).put("canonical",1)));
        return new JSONObject().put("programme",episode).toString();
    }

    @Test public void episodePidIsForThePlayerAndVersionIdIsForMusic() throws Exception {
        Episodes page = BbcProgramme.episodes(json(item()),SHOW,0);
        assertEquals(-1,page.next);
        Episode e = page.rows.get(0);
        assertEquals("DJ Target",e.show);
        assertEquals("Double Embargo!",e.title);
        assertEquals("10 Dec 2026 · 120 mins",e.detail());
        assertEquals(PLAYER,e.player());
        assertEquals("https://www.bbc.co.uk/programmes/"+PID,e.programme());
        assertEquals(VERSION,e.version);
        List<Credit> credits = BbcProgramme.credits(json(chip()));
        Find f = new RadioProgramme.Tracklist(e,credits,false).find(credits.get(0));
        assertEquals("",f.note);
        assertTrue(new RadioProgramme.Tracklist(e,credits,true).find(credits.get(0)).note.contains("Original broadcast"));
        assertEquals(PLAYER,f.url);
        assertEquals("Chip "+MIX,f.query());
        assertEquals("1:25",f.offset);
        assertEquals("DJ Target · 10 Dec 2026 · Double Embargo!",f.label);
        assertFalse(f.live);
    }

    @Test public void preventsCrossSeriesResultsAndUsesRawOffsetAcrossDuplicates() throws Exception {
        JSONObject wrong = item();
        wrong.getJSONObject("container").put("id","b006wkry");
        JSONObject response = new JSONObject(json(item(),wrong,item(),item().put("type","clip"),
                item().put("id","../invalid"),item().put("urn","urn:bbc:radio:episode:bad")))
                .put("offset",30).put("total",65);
        Episodes page = BbcProgramme.episodes(response.toString(),SHOW,30);
        assertEquals(1,page.rows.size());
        assertEquals(36,page.next);
        assertThrows(JSONException.class,() -> BbcProgramme.episodes(response.toString(),SHOW,0));
        assertEquals(-1,BbcProgramme.episodes("{\"data\":[],\"total\":80}",SHOW,0).next);
    }

    @Test public void acceptsOnlyDirectBbcEpisodeAndShowPages() {
        assertEquals(PID,BbcProgramme.episodeId(PLAYER+"?partner=something"));
        assertEquals(PID,BbcProgramme.episodeId("https://bbc.co.uk/programmes/"+PID+"/"));
        for (String uri : new String[]{"https://www.bbc.co.uk/sounds/brand/"+SHOW,PLAYER+"/more",
                PLAYER.replace("www.bbc.co.uk","bbc.co.uk.example.org"),PLAYER.replace("https:","http:"),
                PLAYER.replace(".uk/",".uk:444/"),PLAYER.replace("www.","user@www."),
                PLAYER.replace(PID,"live/bbc_1xtra"),PLAYER.replace(PID,"foo%2Fbar")})
            assertEquals("",BbcProgramme.episodeId(uri));
        ShowLink show = new ShowLink("1Xtra","Target","https://www.bbc.co.uk/sounds/series/"+SHOW+"?ref=abc",false);
        assertEquals(SHOW,BbcProgramme.series(show));
        assertEquals("",BbcProgramme.series(new ShowLink("1Xtra","Target",PLAYER,true)));
    }

    @Test public void usesBroadcastVersionOnlyWhenBoundToTheSelectedEpisode() throws Exception {
        JSONObject broadcast = target(DAY);
        BbcSchedule.Broadcast row = BbcSchedule.parse(XTRA,DAY,json(broadcast)).get(0);
        assertEquals("m0034cfk",row.replay().version);
        assertEquals("m00354d7",row.replay().pid);
        broadcast.getJSONObject("playable_item").put("urn","urn:bbc:radio:episode:incorrect");
        assertEquals("",BbcSchedule.parse(XTRA,DAY,json(broadcast)).get(0).replay().version);
    }

    @Test public void acceptsOnlyTheSameCanonicalAudioProgramme() throws Exception {
        String data = original("m0034ycq","m0034ycn");
        Episode item = BbcProgramme.original(data,"m0034ycq");
        assertEquals("m0034ycn",item.version);
        assertEquals("WhatsApp Wednesday!",item.title);
        assertEquals("9 Dec 2026",item.date);
        assertThrows(JSONException.class,() -> BbcProgramme.original(data,PID));
        assertThrows(JSONException.class,() -> BbcProgramme.original(data.replace("audio","video"),"m0034ycq"));
        assertNull(BbcProgramme.original(original(PID,"../unsafe"),PID));
    }

    @Test public void musicOnlyInOriginalOrderIncludingRepeatsAndNoInventedTimes() throws Exception {
        List<Credit> rows = BbcProgramme.credits(json(chip(),chip().put("segment_type","speech"),
                chip().put("offset",JSONObject.NULL),chip().put("offset",new JSONObject().put("start",3661)),
                chip().put("offset",new JSONObject().put("start",0)),
                chip().put("offset",new JSONObject().put("start",Integer.MAX_VALUE)),
                chip().put("offset",new JSONObject().put("start","invalid"))));
        assertEquals(6,rows.size());
        assertEquals("1:25",rows.get(0).offset);
        assertEquals("",rows.get(1).offset);
        assertEquals("1:01:01",rows.get(2).offset);
        assertEquals("0:00",rows.get(3).offset);
        assertEquals("",rows.get(4).offset);
        assertEquals("",rows.get(5).offset);
    }

    @Test public void invalidAndOversizeInputsCannotInjectUrlsOrInventCreditText() throws Exception {
        JSONArray data = new JSONArray();
        for (Object value : new Object[]{JSONObject.NULL,""," \t","a\u202eb","https://example.org/",
                new String(new char[180]).replace('\0','z'),123}) {
            JSONObject song = chip();
            song.getJSONObject("titles").put("primary",value);
            data.put(song);
        }
        assertTrue(BbcProgramme.credits(new JSONObject().put("data",data).toString()).isEmpty());
        assertThrows(JSONException.class,() -> BbcProgramme.credits("{}"));
        assertThrows(JSONException.class,() -> BbcProgramme.credits(new String(new char[BbcSchedule.MAX_BYTES+1])));
        JSONArray many = new JSONArray();
        for (int i=0;i<1025;i++) many.put(i);
        assertThrows(JSONException.class,() -> BbcProgramme.credits(new JSONObject().put("data",many).toString()));
        assertThrows(JSONException.class,() -> BbcProgramme.episodes(new JSONObject().put("data",many).toString(),SHOW,0));
    }
}
