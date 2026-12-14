// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import uk.blackyt.app.YouTubeRepository.Track;

import static org.junit.Assert.*;
import static uk.blackyt.app.RecordingMatch.Kind.*;
import static uk.blackyt.app.RecordingMatch.rank;

public class RecordingMatchTest {
    private Track track(int index, String title, String channel) {
        return new Track(String.format(Locale.ROOT,"T%010d",index),title,channel,204);
    }

    @Test public void exactMusicResultBeatsVideoPrefixAndDuplicatesCollapseById() {
        Track exact = track(1,"Sugar Daddy","Mr Eazi - Topic");
        List<RecordingMatch> result = rank("Mr Eazi","Sugar Daddy",Arrays.asList(
                track(2,"Mr Eazi - Sugar Daddy (Official Video)","Music outlet"),exact,exact,
                track(3,"Sugar","Mr Eazi"),track(4,"Sugar Daddy","Somebody Else")));
        assertEquals(2,result.size());
        assertSame(exact,result.get(0).track);
        assertEquals(ALIGNED,result.get(0).kind);
        assertEquals(CHECK_ARTISTS,result.get(1).kind);
    }

    @Test public void sameSongIsNotNecessarilyTheRequestedRemixOrEdit() {
        List<RecordingMatch> result = rank("Chip",BbcProgrammeTest.MIX,Arrays.asList(
                track(1,"Deyah","Chip"),track(2,"Deyah (Someone Else Remix)","Chip"),
                track(3,"Deyah (Mak10 Remix) (ft. Mavado & Govana)","Chip"),
                track(4,"Deyah (Mak10 Remix)","Chip")));
        assertEquals(4,result.size());
        assertEquals(ALIGNED,result.get(0).kind);
        assertEquals(CHECK_ARTISTS,result.get(1).kind);
        assertEquals(OTHER_VERSION,result.get(2).kind);
        assertEquals(OTHER_VERSION,result.get(3).kind);
        assertEquals(OTHER_VERSION,rank("Cutty Ranks","Limb By Limb (Alex Mills Edit)",
                Arrays.asList(track(1,"Limb By Limb","Cutty Ranks"))).get(0).kind);
    }

    @Test public void liveCoversAndSpeedChangesNeedAnExplicitVersionChoice() {
        for (String label : new String[]{"Live","Cover","Slowed + Reverb","Sped Up","Edit","Karaoke","Instrumental","Extended"}) {
            Track other = track(1,"Bruk Up ("+label+")","Pa Salieu");
            assertEquals(OTHER_VERSION,rank("Pa Salieu","Bruk Up",Arrays.asList(other)).get(0).kind);
        }
        assertEquals(OTHER_VERSION,rank("Pa Salieu","Bruk Up",
                Arrays.asList(track(1,"Pa Salieu - Bruk Up","Karaoke Uploads"))).get(0).kind);
    }

    @Test public void respectsFeaturedArtistsUnicodeAndPunctuation() {
        assertEquals(ALIGNED,rank("FLO","I can't be high around you anymore",
                Arrays.asList(track(1,"I CAN’T BE HIGH AROUND YOU ANYMORE (Official Audio)","Flo"))).get(0).kind);
        assertEquals(ALIGNED,rank("Beyoncé","Déjà Vu",Arrays.asList(track(1,"Deja Vu","Beyonce"))).get(0).kind);
        assertEquals(CHECK_ARTISTS,rank("Skepta","Aloe Vera",
                Arrays.asList(track(1,"Aloe Vera (feat. Asake)","Skepta"))).get(0).kind);
        assertEquals(CHECK_ARTISTS,rank("Skepta","Aloe Vera (feat. Asake)",
                Arrays.asList(track(1,"Aloe Vera","Skepta"))).get(0).kind);
        assertEquals(CHECK_ARTISTS,rank("Mak 10 & Kaleem Taylor","Space Between Us",
                Arrays.asList(track(1,"Space Between Us","Mak 10"))).get(0).kind);
        assertEquals(ALIGNED,rank("Chase & Status","Timber (feat. Giggs)",
                Arrays.asList(track(1,"Timber feat. Giggs","Chase & Status"))).get(0).kind);
    }

    @Test public void skipsUnrelatedMalformedAndShortSubstringMatchesAndBoundsTheList() {
        assertTrue(rank("FLO","High",Arrays.asList(null,track(1,"Higher","FLO"),track(2,"High","FLOW"),
                new Track("invalid","High","FLO",5),track(3,"High","FLO\u202e"),track(4,"Low","FLO"))).isEmpty());
        List<Track> many = new ArrayList<>();
        for (int i=0;i<50;i++) many.add(track(i,"High","FLO"));
        assertEquals(6,rank("FLO","High",many).size());
        assertTrue(RecordingMatch.MUSIC.musicOnly);
        assertEquals("",RecordingMatch.MUSIC.include);
        assertEquals("",RecordingMatch.MUSIC.exclude);
    }
}
