// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Bundle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.List;
import static org.junit.Assert.*;

/** Live provider check on fixed, public radio credits. No personal data, playback or storage. */
@RunWith(AndroidJUnit4.class)
public final class RadarLookupDeviceTest {
    @Test public void publicMusicCredits() throws Exception {
        String[][] songs = {
                {"Mr Eazi","Sugar Daddy"},
                {"Pa Salieu","Bruk Up"},
                {"Chip","Deyah (Mak10 Remix) (feat. Mavado & Govana)"},
                {"Mak 10 & Kaleem Taylor","Space Between Us"},
                {"Skepta","Aloe Vera (feat. Asake)"},
                {"Jorja Smith","Alive (feat. Wizkid)"},
                {"FLO","I can't be high around you anymore"},
                {"Cutty Ranks","Limb By Limb (Alex Mills Edit)"}
        };
        int hits = 0;
        for (String[] song : songs) {
            List<RecordingMatch> ranked = RadarPlaylist.lookup(song[0],song[1],
                    term -> YouTubeRepository.get().search(term,RecordingMatch.MUSIC));
            String line = song[0] + " · " + song[1] + " · ";
            if (!ranked.isEmpty()) {
                RecordingMatch match = ranked.get(0);
                line += match.kind + " · " + match.track.title + " · " + match.track.channel;
                if (match.kind == RecordingMatch.Kind.ALIGNED) hits++;
            } else line += "No close recording";
            Bundle info = new Bundle();
            info.putString("stream","\n"+line+"\n");
            InstrumentationRegistry.getInstrumentation().sendStatus(2,info);
        }
        assertTrue("No matching recordings for the public test credits",hits>0);
    }
}
