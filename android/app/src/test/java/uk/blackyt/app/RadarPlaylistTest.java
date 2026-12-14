// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.YouTubeRepository.Track;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
@androidx.media3.common.util.UnstableApi
public class RadarPlaylistTest {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Track exact = new Track("DlzAdNbcl_I","Sugar Daddy","Mr Eazi",142);
    private final Find song = new Find(null,"DJ Target",BbcProgrammeTest.PLAYER,"Mr Eazi","Sugar Daddy",
            "Keep this note","25:29",1234,false);
    private ActivityController<MainActivity> controller;
    private MainActivity a;
    private RadarStore store;
    private PlaylistStore playlists;
    private RadarPage page;
    private RadarPlaylist picker;
    private View body;

    @Before public void setup() {
        // This screen does not require a playback service. Robolectric has no live Media3 binder.
        shadowOf(RuntimeEnvironment.getApplication()).declareComponentUnbindable(
                new ComponentName(RuntimeEnvironment.getApplication(),PlaybackService.class));
        controller = Robolectric.buildActivity(MainActivity.class).create();
        a = controller.get();
        store = new RadarStore(a.getSharedPreferences("fixture-radar",Context.MODE_PRIVATE));
        playlists = new PlaylistStore(a.getSharedPreferences("fixture-playlists",Context.MODE_PRIVATE));
        page = new RadarPage(a,phrase -> fail("Changed global search"),store,playlists,worker);
        page.build();
    }

    @After public void close() {
        if (picker != null) picker.close();
        worker.shutdownNow();
        page.destroy();
        controller.destroy();
    }

    private void begin(RadarPlaylist.Lookup lookup, Bundle state) {
        if (picker != null) picker.close();
        picker = new RadarPlaylist(a,page,playlists,worker,state == null ? song : RadarPlaylist.restore(state),lookup);
        body = picker.build(state);
    }

    private void finishLookup() throws Exception {
        worker.submit(() -> {}).get(5,TimeUnit.SECONDS);
        shadowOf(Looper.getMainLooper()).idle();
    }

    private View find(View view, String key) {
        if (key.equals(view.getContentDescription()) ||
                (view instanceof TextView && key.equals(((TextView)view).getText().toString()))) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i=0;i<group.getChildCount();i++) {
                View next = find(group.getChildAt(i),key);
                if (next != null) return next;
            }
        }
        return null;
    }

    private void tap(String key) {
        View action = find(body,key);
        assertNotNull("Missing " + key,action);
        assertTrue(action.isEnabled() && action.performClick());
    }

    @Test public void failedLookupRetriesWithoutChangingSearchOrWritingAPlaylist() throws Exception {
        List<String> terms = new ArrayList<>();
        begin(term -> {
            terms.add(term);
            if (terms.size()==1) throw new IOException("offline");
            return terms.size()==2 ? Collections.emptyList() : Collections.singletonList(exact);
        },null);
        finishLookup();
        assertNotNull(find(body,"Couldn’t check recordings"));
        assertNull(find(body,"Create a playlist with this track"));
        tap("Retry recording lookup");
        finishLookup();
        assertEquals(Arrays.asList("Mr Eazi Sugar Daddy","Mr Eazi Sugar Daddy","Sugar Daddy Mr Eazi"),terms);
        assertNotNull(find(body,"Create a playlist with this track"));
        assertTrue(store.finds().isEmpty());
        assertTrue(playlists.list().isEmpty());
    }

    @Test public void noResultsAllowsBookmarkAndNeverOffersAnUnrelatedSong() throws Exception {
        begin(term -> Collections.singletonList(new Track("00000000000","Other song","Mr Eazi",190)),null);
        finishLookup();
        assertNotNull(find(body,"No close recording found"));
        assertNull(find(body,"Create a playlist with this track"));
        tap("Save this track in Saved finds");
        assertEquals("Keep this note",store.finds().get(0).note);
        assertEquals("25:29",store.finds().get(0).offset);
        assertEquals(BbcProgrammeTest.PLAYER,store.finds().get(0).url);
        assertTrue(playlists.list().isEmpty());
    }

    @Test public void twoSimilarRecordingsRequireChoiceAndRotationPreservesChosenIdAndDraft() throws Exception {
        Track alternative = new Track("12345678901",exact.title,exact.channel,169);
        begin(term -> Arrays.asList(exact,alternative),null);
        finishLookup();
        assertNull(find(body,"Create a playlist with this track"));
        tap("Use recording · Sugar Daddy · Mr Eazi · 2:49 · YouTube Music");
        tap("Create a playlist with this track");
        ((EditText)find(body,"Playlist name")).setText("1Xtra finds");
        Bundle state = picker.snapshot();
        begin(term -> { throw new AssertionError("Replayed a completed search"); },state);
        assertEquals("1Xtra finds",((EditText)find(body,"Playlist name")).getText().toString());
        assertTrue(playlists.list().isEmpty());
        tap("Create playlist and add recording");
        assertEquals(1,playlists.list().size());
        PlaylistStore.Playlist playlist = playlists.list().get(0);
        assertEquals(1,playlist.entries.size());
        assertEquals(alternative.id,playlist.entries.get(0).track.id);
        assertTrue(playlist.entries.get(0).rules.musicOnly);
        begin(term -> { throw new AssertionError("Repeated a confirmed lookup"); },null);
        assertFalse(find(body,"Already in 1Xtra finds").isEnabled());
        assertNull(find(body,"Add recording to 1Xtra finds"));
        assertEquals(1,playlists.get(playlist.id).entries.size());
    }

    @Test public void versionWarningPrecedesAnyDestinationAndDraftCanBeCancelled() throws Exception {
        begin(term -> Collections.singletonList(new Track("12345678901","Sugar Daddy (Cover)","Mr Eazi",150)),null);
        finishLookup();
        assertNotNull(find(body,"Check version · may be a different mix"));
        assertNull(find(body,"Create a playlist with this track"));
        tap("Use recording · Sugar Daddy (Cover) · Mr Eazi · 2:30 · Check version · may be a different mix");
        tap("Create a playlist with this track");
        tap("Cancel new playlist");
        assertTrue(playlists.list().isEmpty());
        assertTrue(store.finds().isEmpty());
    }

    @Test public void closedScreenIgnoresLateResultsAndNeverStartsAnotherSearch() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        CountDownLatch inFlight = new CountDownLatch(1), release = new CountDownLatch(1);
        begin(term -> {
            requests.incrementAndGet();
            inFlight.countDown();
            release.await(5,TimeUnit.SECONDS);
            return Collections.singletonList(exact);
        },null);
        assertTrue(inFlight.await(5,TimeUnit.SECONDS));
        picker.close();
        release.countDown();
        finishLookup();
        assertEquals(1,requests.get());
        assertNull(find(body,"Create a playlist with this track"));
        assertTrue(playlists.list().isEmpty());
    }

    @Test public void fullAndDuplicatePlaylistsAreDisabledAndInvalidFirstTracksLeaveNoList() throws Exception {
        PlaylistStore.Playlist list = playlists.create("Full");
        List<PlaylistStore.Entry> songs = new ArrayList<>();
        for (int i=0;i<PlaylistStore.MAX_TRACKS_PER_PLAYLIST;i++) {
            String id = String.format(Locale.ROOT,"x%010d",i);
            songs.add(new PlaylistStore.Entry(new Track(id,"Title","Artist",15),RecordingMatch.MUSIC));
        }
        playlists.addAll(list.id,songs);
        playlists.create("Existing",new PlaylistStore.Entry(exact,RecordingMatch.MUSIC));
        assertThrows(IllegalArgumentException.class,() -> playlists.create("Invalid",
                new PlaylistStore.Entry(new Track("bad","X","Y",0),RecordingMatch.MUSIC)));
        assertThrows(IllegalArgumentException.class,() -> playlists.create("existing",songs.get(0)));
        assertEquals(2,playlists.list().size());
        begin(term -> Collections.singletonList(exact),null);
        finishLookup();
        assertFalse(find(body,"Full playlist Full").isEnabled());
        assertFalse(find(body,"Already in Existing").isEnabled());
        assertEquals(PlaylistStore.MAX_TRACKS_PER_PLAYLIST,playlists.get(list.id).entries.size());
        assertFalse(playlists.add("missing",exact,RecordingMatch.MUSIC));
    }

    @Test public void addingNeverReplacesAnUnreadableLibraryOrTrackArray() {
        android.content.SharedPreferences prefs = a.getSharedPreferences("fixture-playlists",Context.MODE_PRIVATE);
        String truncated = "[{";
        prefs.edit().putString("playlists",truncated).apply();
        assertThrows(IllegalArgumentException.class,() -> playlists.create("New",
                new PlaylistStore.Entry(exact,RecordingMatch.MUSIC)));
        assertEquals(truncated,prefs.getString("playlists",""));
        String bad = "[{\"id\":\"one\",\"name\":\"Test\",\"tracks\":\"damaged\"}]";
        prefs.edit().putString("playlists",bad).apply();
        assertThrows(IllegalArgumentException.class,() -> playlists.add("one",exact,RecordingMatch.MUSIC));
        assertEquals(bad,prefs.getString("playlists",""));
    }

    @Test public void playlistLookupDoesNotResolveAUrlAsAnArtistOrSong() throws Exception {
        RadarPlaylist.Lookup disabled = phrase -> { throw new AssertionError("Unexpected lookup"); };
        assertTrue(RadarPlaylist.lookup("https://example.org/","Title",disabled).isEmpty());
        assertTrue(RadarPlaylist.lookup("Artist","https://example.org/",disabled).isEmpty());
    }
}
