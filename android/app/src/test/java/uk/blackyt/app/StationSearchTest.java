// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Collections;

import org.junit.Test;

import uk.blackyt.app.RadarStore.Show;
import uk.blackyt.app.RadarStore.Station;
import static org.junit.Assert.*;

public class StationSearchTest {
    @Test public void bbcCatalogueOnlyContainsCanonicalLiveAndSchedulePairs() {
        assertEquals(71,BbcStation.ALL.size());
        Set<String> live = new HashSet<>(), schedule = new HashSet<>();
        for (BbcStation b : BbcStation.ALL) {
            assertTrue(b.live.startsWith("https://www.bbc.co.uk/sounds/play/live/"));
            assertTrue(live.add(b.live));
            assertTrue(schedule.add(b.schedule));
            assertEquals(b.live,b.station().live);
            assertEquals(b.live,RadarLinks.stationKey(b.schedule));
            assertEquals(b.live,RadarLinks.stationKey(b.live.replace("live/","live:")+"?partner=android"));
            assertSame(b,BbcStation.fromPage(b.live));
        }
    }

    @Test public void identifyOnlyActualBbcPages() {
        String live="https://www.bbc.co.uk/sounds/play/live/bbc_6music";
        assertEquals("BBC Radio 6 Music",BbcStation.fromPage(live).name);
        for (String bad : new String[]{live.replace(".uk/",".uk.elsewhere.com/"),live+"/subpage",
                live.replace("https://","http://"),live.replace(".uk/",".uk:123/"),live+"x",
                live.replace("www.","user@www."),live.replace("live/","show/"),
                "https://www.bbc.co.uk/sounds/play/a000x","https://sounds.app/", ""})
            assertNull(bad,BbcStation.fromPage(bad));
    }

    @Test public void aSharedDayOpensTheMatchingScheduleAndCannotDuplicateTheStation() {
        String schedule = "https://www.bbc.co.uk/sounds/schedules/bbc_1xtra";
        String link = schedule + "/2026-12-14?partner=android";
        assertEquals("bbc_1xtra", BbcStation.fromPage(link).code);
        assertEquals(java.time.LocalDate.parse("2026-12-14"),BbcStation.pageDate(link));
        assertEquals(RadarLinks.stationKey(schedule),RadarLinks.stationKey(link));
        assertNull(BbcStation.fromPage(schedule+"/2026-02-30"));
        assertNull(BbcStation.fromPage(link.replace(".co.uk/",".co.uk.example/")));
        assertNull(BbcStation.fromPage(schedule+"/2026-12-14/live"));
        assertNull(BbcStation.fromPage(link.replace("schedules/","play/live/")));
        assertNull(BbcStation.pageDate(schedule));
    }

    @Test public void recognisesCommonStationSpellingsAndLocalRadio() {
        for (String term : new String[]{"6music","6 music","BBC Six Music","bbc RADIO 6 music","6 Music BBC"})
            assertEquals(term,"bbc_6music",StationSearch.bbc(term,null).get(0).code);
        for (String term : new String[]{"1Xtra","1 xtra","1 extra","radio one xtra"})
            assertEquals(term,"bbc_1xtra",StationSearch.bbc(term,null).get(0).code);
        assertEquals("bbc_radio_nan_gaidheal", StationSearch.bbc("gaidheal",null).get(0).code);
        assertEquals("bbc_london",StationSearch.bbc("BBC London",BbcStation.Region.LOCAL).get(0).code);
        assertEquals("bbc_radio_one_dance",StationSearch.bbc("radio one dance",null).get(0).code);
        assertEquals("bbc_radio_fourfm",StationSearch.bbc("Radio Four",null).get(0).code);
        Station music=StationSearch.bbc("6 music",null).get(0).station();
        assertEquals(music.id,StationSearch.mine(Collections.singletonList(music),"6music").get(0).station.id);
        assertTrue(StationSearch.bbc("london",BbcStation.Region.NATIONS).isEmpty());
        assertEquals(41, StationSearch.bbc("",BbcStation.Region.LOCAL).size());
        assertEquals(11, StationSearch.bbc("",BbcStation.Region.NATIONS).size());
        assertEquals(19, StationSearch.bbc("",BbcStation.Region.UK).size());
    }

    @Test public void localSearchIncludesShowsStylesAndAddresses() {
        List<Station> all = RadarCatalogue.starters();
        assertEquals("nts",StationSearch.mine(all,"Ruby").get(0).station.id);
        assertEquals("ruby",StationSearch.mine(all,"NTS Savage").get(0).show.id);
        assertEquals("rinse",StationSearch.mine(all,"underground garage").get(0).station.id);
        assertEquals("unsigned",StationSearch.mine(all,"streamit2.me").get(0).station.id);
        assertEquals("worldwide",StationSearch.mine(all,"Gilles").get(0).station.id);
        assertTrue(StationSearch.mine(all,"unknown-name").isEmpty());
        assertEquals(4,StationSearch.mine(all,"").size());
    }

    @Test public void showOnlyStationAndLateShowCanBothBeReached() {
        List<Station> stations = RadarCatalogue.starters();
        stations.add(new Station(null,"Only shows","","","",
                Collections.singletonList(new Show(null,"Dusk","https://example.org/dusk",""))));
        assertEquals("Dusk", StationSearch.mine(stations,"dusk").get(0).show.name);
        assertEquals("Only shows",StationSearch.mine(stations,"example.org").get(0).station.name);
        assertEquals(4, StationSearch.byPage(stations).size());
    }
}
