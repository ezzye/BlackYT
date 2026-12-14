// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class RadarLinksTest {
    @Test public void normalisesUserInputWithoutChangingAStationsRealQuery() {
        assertEquals("https://radio.example/", RadarLinks.url("  RADIO.example  "));
        String page = RadarLinks.url("https://RADIO.example:443/mixes/?id=1&utm_source=link#week2");
        assertEquals("https://radio.example/mixes/?id=1&utm_source=link#week2", page);
        assertEquals("https://radio.example/mixes?id=1#week2", RadarLinks.key(page));
        assertNotEquals(RadarLinks.key(page), RadarLinks.key("https://radio.example/mixes?id=2#week2"));
        assertEquals("", RadarLinks.url(""));
    }

    @Test public void rejectsNonHttpsCredentialsControlCharactersAndAmbiguousLinks() {
        for (String bad : new String[]{"http://example.org", "javascript:alert(1)", "intent://radio.example",
                "content://radio.example/file", "file:///sdcard/music", "https://example.org@evil.example/foo",
                "https://name:pw@radio.example/", "https://radio.example%40test.org",
                "https://bad.example\\@radio.org/", "https:///example.org", "https://radio.example:65536",
                "https://example.org/a%0Ab", "https://example.org/\u202Eevil", "not a link", "https://",
                "https://radio.example/" + new String(new char[2050]).replace('\0', 'a')})
            assertThrows(bad, IllegalArgumentException.class, () -> RadarLinks.url(bad));
        assertNull(RadarLinks.share("https://station.example/ https://station2.example/"));
        assertNull(RadarLinks.share("https://www.youtube.com/watch?v=short"));
        assertNull(RadarLinks.share("https://youtu.be/short"));
        assertNull(RadarLinks.share("text only"));
        assertNull(RadarLinks.share("https://user:password@radio.example"));
    }

    @Test public void sharedUnsignedRadioSongHasArtistAndTitleOnlyForTheRealDomain() {
        RadarLinks.Share share = RadarLinks.share("Check out \"A & B (Club Mix)\" by The Group\nhttps://streamit2.me/track/a-b");
        assertNotNull(share);
        assertEquals("A & B (Club Mix)", share.title);
        assertEquals("The Group", share.artist);
        assertEquals("https://streamit2.me/track/a-b", share.url);
        assertTrue(RadarLinks.isUnsignedTrack(share.url));
        assertFalse(RadarLinks.isUnsignedTrack("https://streamit2.me.bad.example/track/a-b"));
        assertFalse(RadarLinks.isUnsignedTrack("https://streamit2.me/artist/a-b"));
        assertFalse(RadarLinks.isUnsignedTrack("https://streamit2.me/track/"));
        assertFalse(RadarLinks.isUnsignedTrack("https://streamit2.me:444/track/a"));
        assertEquals("", RadarLinks.share("https://streamit2.me/track/song").artist);
        assertEquals("", RadarLinks.share("Check out \"Song\" by Me https://elsewhere.example/track/song").title);
        assertEquals("https://www.nts.live/shows/ruby-savage",
                RadarLinks.share("A favourite DJ (https://www.nts.live/shows/ruby-savage).").url);
    }

    @Test public void sharingASingleTrackFromAPlaylistNeedsNoLink() {
        for (String sep : new String[]{" - ", " – ", " — ", "\n", "\r\n"}) {
            RadarLinks.Share pair = RadarLinks.share("Nina Simone" + sep + "Come Ye (Mix)");
            assertNotNull(pair);
            assertEquals("Nina Simone", pair.artist);
            assertEquals("Come Ye (Mix)", pair.title);
            assertEquals("", pair.url);
        }
        for (String bad : new String[]{"Single title", "Title\nArtist\nSecond song",
                "An artist - Track - More", "javascript:alert('hi') - Track",
                "Artist - file://something", "Artist - \u202Etitle"})
            assertNull(RadarLinks.share(bad));
    }

    @Test public void elapsedTimesKeepSecondsSeparateFromLiveClockTimes() {
        for (String good : new String[]{"", "0:08", "23:40", "125:38", "1:23:40"})
            assertEquals(good, RadarLinks.offset(good));
        for (String bad : new String[]{"15", "-1:00", "2:7", "23:70", "1:99:20", "5:1:30"})
            assertThrows(IllegalArgumentException.class, () -> RadarLinks.offset(bad));
    }

    @Test public void spotifySearchIsOneEscapedSegmentEvenForMixNames() {
        assertEquals("https://open.spotify.com/search/A%20%2F%20B%20%23%20mix%3F",
                RadarLinks.spotify("A / B # mix?"));
    }
}
