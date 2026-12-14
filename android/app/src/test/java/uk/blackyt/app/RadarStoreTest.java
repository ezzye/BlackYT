// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.content.Context;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Collections;
import java.util.List;

import uk.blackyt.app.RadarStore.Station;
import uk.blackyt.app.RadarStore.Show;
import uk.blackyt.app.RadarStore.ShowLink;
import uk.blackyt.app.RadarStore.Find;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class RadarStoreTest {
    private Context context;
    private RadarStore store;

    @Before public void start() {
        context = RuntimeEnvironment.getApplication();
        context.getSharedPreferences(RadarStore.FILE, 0).edit().clear().commit();
        store = new RadarStore(context);
    }

    @Test public void fourStarterStationsWithSeparateSeriesAndEpisodeLinks() {
        List<Station> all = store.stations();
        assertEquals(4, all.size());
        assertEquals("Rinse FM", all.get(0).name);
        assertEquals("Interplanetary Criminal", all.get(0).shows.get(0).name);
        assertEquals("NTS", all.get(1).name);
        assertEquals("Radiant Life with Ruby Savage", all.get(1).shows.get(0).name);
        assertEquals("Worldwide FM", all.get(2).name);
        assertEquals("Gilles Peterson", all.get(2).shows.get(0).name);
        assertEquals("Unsigned Radio", all.get(3).name);
        assertEquals("https://streamit2.me/", all.get(3).live);
        assertTrue(all.get(3).unsigned());
        for (int i=0; i<3; i++) {
            Station s = all.get(i);
            Show show = s.shows.get(0);
            RadarCatalogue.Episode e = RadarCatalogue.example(show);
            assertNotNull(e);
            assertEquals(RadarLinks.host(s.live), RadarLinks.host(show.page));
            assertNotEquals(s.live, show.page);
            assertNotEquals(show.page, e.url);
        }
        assertEquals(0, RadarCatalogue.example(all.get(0).shows.get(0)).selections.length);
        assertEquals(3, RadarCatalogue.example(all.get(1).shows.get(0)).selections.length);
    }

    @Test public void puttingAnotherShowFirstKeepsTheOriginalSeriesAndLiveLink() {
        Station nts = store.stations().get(1);
        Show garage = RadarCatalogue.garage();
        store.putShow(nts.id, garage);
        store.preferShow(nts.id, garage.id);
        Station updated = new RadarStore(context).stations().get(1);
        assertEquals(nts.live, updated.live);
        assertEquals(garage.page, updated.shows.get(0).page);
        assertEquals(nts.shows.get(0).page, updated.shows.get(1).page);
        assertThrows(IllegalArgumentException.class, () -> store.preferShow(nts.id, "absent"));
    }

    @Test public void separateStationAndMultipleShowsCanBeMovedEditedAndRemoved() {
        Station s = new Station(null, "New radio", "radio.example", "Bass", "radio.example/list", Collections.emptyList());
        store.putStation(s);
        Show one = new Show(null, "First", "radio.example/one", "radio.example/tracks");
        Show two = new Show(null, "Second", "radio.example/two", "");
        store.putShow(s.id, one);
        store.putShow(s.id, two);
        store.changeStation(s.id, true);
        RadarStore reopened = new RadarStore(context);
        Station top = reopened.stations().get(0);
        assertEquals(2, top.shows.size());
        assertEquals("https://radio.example/tracks", top.shows.get(0).tracks);
        reopened.putShow(s.id, new Show(two.id, "Renamed", "radio.example/friday", ""));
        reopened.putStation(new Station(s.id, "Deep radio", "radio.example/live", "", "", reopened.stations().get(0).shows));
        reopened.removeShow(s.id, one.id);
        Station edited = store.stations().get(0);
        assertEquals("Deep radio", edited.name);
        assertEquals("https://radio.example/live", edited.live);
        assertEquals(1, edited.shows.size());
        assertEquals("Renamed", edited.shows.get(0).name);
        assertEquals("https://radio.example/friday", edited.shows.get(0).page);
        assertNull(RadarCatalogue.example(edited.shows.get(0)));
        reopened.changeStation(s.id, false);
        assertEquals(4, store.stations().size());
    }

    @Test public void rejectsDuplicatesAcrossStationsWithoutLosingAnything() {
        Station equivalent = new Station(null, "Also NTS", "https://WWW.NTS.LIVE/?utm_source=share",
                "", "", Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> store.putStation(equivalent));
        assertThrows(IllegalArgumentException.class, () -> store.putShow("worldwide",
                new Show(null, "Another name", "https://www.nts.live/shows/ruby-savage/?gclid=a", "")));
        assertEquals(4, store.stations().size());
        assertEquals(1, store.stations().get(2).shows.size());
        store.putShow("nts", RadarCatalogue.garage());
        assertEquals(2, store.stations().get(1).shows.size());
    }

    @Test public void aShowAloneIsValidAndRemovingLastNeedsAStationPage() {
        Show show = new Show(null, "Weekend", "https://radio.example/weekend", "");
        Station s = new Station(null, "Radio", "", "", "", Collections.singletonList(show));
        store.putStation(s);
        assertThrows(IllegalArgumentException.class, () -> store.removeShow(s.id, show.id));
        assertThrows(IllegalArgumentException.class, () -> new Station(null, "No link", "", "", "", Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> new Show(null, "", "https://example.org", ""));
        assertThrows(IllegalArgumentException.class, () -> new Show(null, "Empty", "", ""));
        assertThrows(IllegalArgumentException.class, () -> new Station(null, "  ", "radio.example", "", "", Collections.emptyList()));
        assertEquals(1, store.stations().get(4).shows.size());
    }

    @Test public void findsRemainWhenStationIsRemovedAndEmptyStationListStaysEmpty() {
        Station s = store.stations().get(0);
        Find saved = store.putFind(Find.mark(s, 123456L));
        store.putFind(Find.mark(s, 123457L));
        for (Station old : store.stations()) store.changeStation(old.id, false);
        RadarStore reopened = new RadarStore(context);
        assertTrue(reopened.stations().isEmpty());
        assertEquals(2, reopened.finds().size());
        assertEquals(s.name, reopened.finds().get(1).label);
        assertEquals(s.live, reopened.finds().get(1).url);
        assertEquals(123456L, reopened.finds().get(1).time);
        reopened.putFind(new Find(saved.id, saved.label, saved.url, "Artist", "Title", "on channel 1", "", saved.time, true));
        assertEquals("Artist Title", store.finds().get(1).query());
        assertEquals(2, store.finds().size());
        store.removeFind(saved.id);
        assertEquals(1, store.finds().size());
    }

    @Test public void repeatedSavesRespectDifferentMixesAndKeepNotesAndOffsets() {
        String url = "https://radio.example/episode";
        Find original = store.putFind(new Find(null,"DJ",url,"An artist","Song","my note","1:15",1,false));
        Find repeated = store.putFind(new Find(null,"DJ",url,"an ARTIST","Song","","1:15",2,false));
        assertEquals(original.id, repeated.id);
        assertEquals("my note", repeated.note);
        store.putFind(new Find(null,"DJ",url,"An artist","Song (dub)","","1:15",3,false));
        assertEquals(2, store.finds().size());
        String unsigned = "https://streamit2.me/track/a-track";
        Find track = store.putFind(new Find(null,"Unsigned Radio",unsigned,"","","","",4,false));
        assertEquals(track.id, store.putFind(new Find(null,"Unsigned Radio",unsigned,"Artist","Name","","",5,false)).id);
        assertEquals(3, store.finds().size());
        assertEquals("1:15", store.finds().get(2).offset);
    }

    @Test public void favouritesSurviveStationChangesAndAreRemovedWithTheStation() {
        Station local = RadarCatalogue.miSoul();
        store.putStation(local);
        assertTrue(store.toggleFavourite(local.id));
        store.changeStation(local.id,true);
        store.putStation(new Station(local.id, "New name",local.live,"New note","",local.shows));
        assertTrue(new RadarStore(context).favourites().contains(local.id));
        assertThrows(IllegalArgumentException.class,()->store.toggleFavourite("missing"));
        store.changeStation(local.id,false);
        assertFalse(new RadarStore(context).favourites().contains(local.id));
        store.putStation(local);
        assertFalse(store.favourites().contains(local.id));
    }

    @Test public void automaticallyShortensLongListsAndRemembersTheManualChoice() {
        assertFalse(store.compact(4));
        assertFalse(store.compact(6));
        assertTrue(store.compact(7));
        store.setCompact(false);
        assertFalse(new RadarStore(context).compact(80));
        store.setCompact(true);
        assertTrue(new RadarStore(context).compact(3));
    }

    @Test public void bbcAliasesAndSchedulesCannotCreateDuplicateStationEntries() {
        BbcStation radio = BbcStation.fromPage("https://www.bbc.co.uk/sounds/play/live/bbc_6music");
        Station station = radio.station();
        store.putStation(station);
        for (String link : new String[]{radio.live,radio.schedule,radio.live+"?partner=bbc",
                radio.live.replace("live/","live:")})
            assertThrows(IllegalArgumentException.class,()->store.putStation(
                    new Station(null,"Duplicate",link,"","",Collections.emptyList())));
        store.putShow(station.id,new Show(null,"A show","https://www.bbc.co.uk/programmes/a12345",""));
        assertEquals(5,store.stations().size());
        assertEquals(1,store.stations().get(4).shows.size());
    }

    @Test public void editingTheSameStationCanMoveItBetweenLiveAndLegacyLinks() {
        Station old= new Station(null,"Radio 1","https://www.bbc.co.uk/sounds/play/live:bbc_radio_one",
                "","",Collections.emptyList());
        store.putStation(old);
        store.putStation(new Station(old.id,old.name,old.live.replace("live:","live/"),"","",old.shows));
        assertEquals(5,store.stations().size());
        assertEquals("https://www.bbc.co.uk/sounds/play/live/bbc_radio_one",store.stations().get(4).live);
    }

    @Test public void programmeFavouritesAreIndependentOfCardsStationStarsAndFinds() {
        Station xtra = BbcScheduleTest.XTRA.station();
        store.putStation(xtra);
        assertTrue(store.toggleFavourite(xtra.id));
        ShowLink link = new ShowLink(xtra.name,"DJ Target","https://www.bbc.co.uk/sounds/brand/b0071ryj",false);
        assertTrue(store.toggleShow(link));
        RadarStore reopened = new RadarStore(context);
        assertEquals(1,reopened.favouriteShows().size());
        assertEquals("DJ Target",reopened.favouriteShows().get(link.key).name);
        assertEquals(1,reopened.favourites().size());
        assertTrue(reopened.stations().get(4).shows.isEmpty());
        assertTrue(reopened.finds().isEmpty());
        reopened.changeStation(xtra.id,false);
        assertTrue(store.favourites().isEmpty());
        assertEquals(link.page,store.favouriteShows().get(link.key).page);
        assertFalse(store.toggleShow(new ShowLink("A simulcast","Another title",
                "https://bbc.co.uk/sounds/series/b0071ryj/?partner=android#episodes",false)));
        assertTrue(reopened.favouriteShows().isEmpty());
    }

    @Test public void unstarringAManualShowKeepsItsPageAndTracklist() {
        Station station = RadarCatalogue.miSoul();
        store.putStation(station);
        Show custom = new Show(null,"Night","https://example.org/night","https://example.org/tracks");
        store.putShow(station.id,custom);
        ShowLink link = new ShowLink(station,custom);
        assertTrue(store.toggleShow(link));
        ShowLink single = new ShowLink("Test","Night","https://www.bbc.co.uk/programmes/m00369m5",true);
        assertTrue(store.toggleShow(single));
        assertTrue(new RadarStore(context).favouriteShows().values().iterator().next().episode);
        assertEquals(2,store.favouriteShows().size());
        assertFalse(store.toggleShow(link));
        assertEquals(custom.tracks,store.stations().get(4).shows.get(0).tracks);
        assertTrue(store.favouriteShows().containsKey(single.key));
        assertThrows(IllegalArgumentException.class,() -> new ShowLink("Test","Name","http://example.org/",false));
    }

    @Test public void confirmingASharedPageTwiceKeepsTheOriginalAndDoesNotToggleItOff() {
        ShowLink show = new ShowLink("Station","My favourite","https://example.org/series",false);
        assertTrue(store.saveFavouriteShow(show));
        assertFalse(store.saveFavouriteShow(new ShowLink("Test","Other name",show.page+"/?utm_source=ref",false)));
        assertEquals(1,store.favouriteShows().size());
        assertEquals("My favourite",store.favouriteShows().get(show.key).name);
    }

    @Test public void damagedFavouritesCannotBeSilentlyReplaced() {
        context.getSharedPreferences(RadarStore.FILE,0).edit().putString("favourite_shows_v1","oops").commit();
        Station station = store.stations().get(0);
        assertThrows(IllegalStateException.class,() -> store.toggleShow(new ShowLink(station,station.shows.get(0))));
        assertEquals("oops",context.getSharedPreferences(RadarStore.FILE,0).getString("favourite_shows_v1",""));
    }

    @Test public void corruptedStoreIsNotSilentlyOverwrittenWithDefaults() {
        context.getSharedPreferences(RadarStore.FILE,0).edit().putString("stations_v1","not-json").commit();
        assertThrows(IllegalStateException.class, () -> store.putStation(RadarCatalogue.miSoul()));
        assertEquals("not-json", context.getSharedPreferences(RadarStore.FILE,0).getString("stations_v1", ""));
    }
}
