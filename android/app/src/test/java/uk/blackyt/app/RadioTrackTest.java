// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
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
import org.robolectric.shadows.ShadowAlertDialog;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import uk.blackyt.app.YouTubeRepository.Track;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
@androidx.media3.common.util.UnstableApi
public class RadioTrackTest {
    // Reduced BBC Radio 1 credit fields, 18 Dec 2026. No network or physical phone needed.
    private static final String PLAYING = "{\"type\":\"segment_item\",\"segment_type\":\"music\","
            + "\"titles\":{\"primary\":\"Calvin Harris & Jazzy\",\"secondary\":\"Satisfy\"},"
            + "\"offset\":{\"start\":183,\"end\":315,\"now_playing\":true}}";
    private static final String PREVIOUS = "{\"type\":\"segment_item\",\"segment_type\":\"music\","
            + "\"titles\":{\"primary\":\"Example\",\"secondary\":\"Kickstarts\"},"
            + "\"offset\":{\"start\":28,\"end\":183,\"now_playing\":false}}";
    private static final String JSON = "{\"data\":[" + PLAYING + "," + PREVIOUS + "]}";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<MediaSession> sessions = new ArrayList<>();
    private final List<String> lookups = Collections.synchronizedList(new ArrayList<>());
    private final AtomicInteger requests = new AtomicInteger();
    private final AtomicReference<String> address = new AtomicReference<>();
    private final AtomicReference<String> response = new AtomicReference<>(JSON);
    private ActivityController<MainActivity> controller;
    private MainActivity a;
    private RadarPage page;
    private RadarStore store;
    private PlaylistStore lists;
    private View body;

    @Before public void setup() {
        Context context = RuntimeEnvironment.getApplication();
        shadowOf(RuntimeEnvironment.getApplication()).declareComponentUnbindable(
                new ComponentName(context,PlaybackService.class));
        controller = Robolectric.buildActivity(MainActivity.class,RadioTrackTile.open(context)).create();
        a = controller.get();
        body = a.findViewById(android.R.id.content);
        store = new RadarStore(a.getSharedPreferences("radio-proof",Context.MODE_PRIVATE));
        lists = new PlaylistStore(a.getSharedPreferences("radio-playlists",Context.MODE_PRIVATE));
    }

    private void isolated() {
        OkHttpClient local = new OkHttpClient.Builder().addInterceptor(chain -> {
            requests.incrementAndGet();
            address.set(chain.request().url().toString());
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(200).message("OK")
                    .body(ResponseBody.create(MediaType.get("application/json"),response.get())).build();
        }).build();
        page = new RadarPage(a,q -> fail("Replaced the user's search"),store,lists,worker,
                new RadioJson(local),q -> {
                    lookups.add(q);
                    return Collections.singletonList(new Track("DlzAdNbcl_I","Kickstarts","Example",181));
                });
        body = page.build();
        tap("Find live track");
    }

    @After public void finish() {
        for (MediaSession session : sessions) session.release();
        if (page != null) page.destroy();
        worker.shutdownNow();
        controller.destroy();
    }

    private View find(View v, String text) {
        if (v.getVisibility() != View.VISIBLE) return null;
        if (text.equals(v.getContentDescription()) ||
                (v instanceof TextView && text.equals(((TextView)v).getText().toString()))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i=0;i<group.getChildCount();i++) {
                View next = find(group.getChildAt(i),text);
                if (next != null) return next;
            }
        }
        return null;
    }

    private void tap(String text) {
        View action = find(body,text);
        assertNotNull("Missing " + text,action);
        assertTrue("Disabled " + text,action.isEnabled() && action.performClick());
    }

    private void await(String key) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime()<deadline) {
            shadowOf(Looper.getMainLooper()).idle();
            if (find(body,key)!=null) return;
            Thread.sleep(5);
        }
        fail("Did not see " + key);
    }

    @Test public void tileOpensAnEmptyChooserAndDenialLeavesStationRouteAvailable() {
        assertNotNull(find(body,"Recent tracks · BBC Radio 1"));
        assertNotNull(find(body,"Add BRC Find track to Quick Settings"));
        assertFalse(RadioPlayer.enabled(a));
        assertNull(RadioPlayer.read(a));
        assertNull(shadowOf(a).getNextStartedActivity());
        tap("Read player");
        AlertDialog warning = ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(warning.isShowing());
        warning.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        assertNull(shadowOf(a).getNextStartedActivity());
        assertTrue(new RadarStore(a).finds().isEmpty());
        assertNotNull(find(body,"Recent tracks · BBC Radio 6 Music"));
        assertFalse(RadioPlayer.enabled(a));
    }

    private static MediaMetadata metadata(String artist,String title) {
        return new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST,artist).build();
    }

    private MediaController addPlayer(String pkg, MediaMetadata metadata, int state) {
        MediaSession s = new MediaSession(a,pkg);
        sessions.add(s);
        MediaController c = s.getController();
        shadowOf(c).setPackageName(pkg);
        shadowOf(c).setPlaybackState(new PlaybackState.Builder().setState(state,0,1f).build());
        shadowOf(c).setMetadata(metadata);
        shadowOf(a.getSystemService(MediaSessionManager.class)).addController(c);
        return c;
    }

    private void simulatedGrant(boolean enabled) {
        shadowOf(a.getSystemService(NotificationManager.class)).setNotificationListenerAccessGranted(
                new ComponentName(a,RadioPlayerAccess.class),enabled);
    }

    @Test public void optInReadsOnlyOnTapAndRequiresAChoiceToSave() {
        addPlayer("radio.example",metadata("Example","Kickstarts"),PlaybackState.STATE_PLAYING);
        simulatedGrant(true);
        isolated();
        assertNull(find(body,"Kickstarts"));
        tap("Read player");
        assertNotNull(find(body,"Add to playlist · Kickstarts by Example"));
        tap("Swap artist and title");
        assertNotNull(find(body,"Add to playlist · Example by Kickstarts"));
        tap("Swap artist and title");
        assertTrue(store.finds().isEmpty());
        assertTrue(lists.list().isEmpty());
        assertEquals(0,requests.get());
        assertTrue(lookups.isEmpty());
        tap("Save find · Kickstarts");
        assertEquals("Example Kickstarts",store.finds().get(0).query());
        assertFalse(find(body,"Saved in Radar").isEnabled());
        assertTrue(lists.list().isEmpty());
        simulatedGrant(false);
        assertNull(RadioPlayer.read(a));
    }

    @Test public void skipsOwnPausedAndAmbiguousSessions() {
        simulatedGrant(true);
        addPlayer(a.getPackageName(),metadata("Own","Song"),PlaybackState.STATE_PLAYING);
        addPlayer("paused",metadata("Old","Song"),PlaybackState.STATE_PAUSED);
        assertNull(RadioPlayer.read(a));
        addPlayer("radio.example",metadata("Example","Kickstarts"),PlaybackState.STATE_PLAYING);
        assertEquals("Example Kickstarts",RadioPlayer.read(a).query());
        addPlayer("second.example",metadata("Different","Song"),PlaybackState.STATE_PLAYING);
        assertNull(RadioPlayer.read(a));
    }

    @Test public void programmePresenterRewindAndUntrustedTextAreNotSongs() {
        String programme = "Radio 1 Dance Party Starters";
        assertNull(RadioPlayer.credit(null,1));
        for (String value : new String[]{"with Sam and Danni","« Rewound to 15:01","BBC Sounds",
                "BBC Radio 2","unknown artist","https://example.org/","x\ny",""}) {
            assertNull(RadioPlayer.credit(metadata(value,programme),1));
        }
        assertNull(RadioPlayer.credit(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE,programme)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,"with Sam and Danni").build(),1));
        assertEquals("Example Kickstarts",RadioPlayer.credit(metadata("Example","Kickstarts"),1).query());
    }

    @Test public void bbcLiveProgrammeAndDateLeaveTheStationChooserReady() {
        String show = "The Official Chart on Radio 1 with Jack Saunders";
        addPlayer("com.bbc.sounds",metadata("18/12/2026",show),PlaybackState.STATE_PLAYING);
        simulatedGrant(true);
        isolated();
        tap("Read player");
        assertNull(find(body,"Possible match · title first"));
        assertNull(find(body,"Save find · " + show));
        assertNotNull(find(body,"Recent tracks · BBC Radio 1"));
        assertTrue(store.finds().isEmpty());
        assertTrue(lookups.isEmpty());
        assertEquals(0,requests.get());
    }

    @Test public void broadcastDatesAndStationNamesAreNotArtistCredits() {
        String show = "The Official Chart on Radio 1 with Jack Saunders";
        for (String value : new String[]{"18/12/2026","1.2.26","2026-12-18","18 December 2026",
                "Radio 1","Radio 1Xtra","BBC 1Xtra","BBC Radio 6 Music"}) {
            assertNull(value,RadioPlayer.credit(metadata(value,show),1));
            assertNull(value,RadioPlayer.credit(metadata(show,value),1));
            assertNull(value,RadioPlayer.credit(new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE,show)
                    .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,value).build(),1));
        }
        assertEquals("Prince 1999",RadioPlayer.credit(metadata("Prince","1999"),1).query());
        assertEquals("Queen Radio Ga Ga",RadioPlayer.credit(metadata("Queen","Radio Ga Ga"),1).query());
    }

    @Test public void requiresRecentResponseAndExplicitFirstMusicFlag() throws Exception {
        long now = Instant.parse("2026-12-18T15:04:51Z").toEpochMilli();
        Headers h = Headers.of("Date","Fri, 18 Dec 2026 15:04:51 GMT","Age","3");
        assertTrue(BbcRecent.recent(h,now));
        assertFalse(BbcRecent.recent(h,now+91000));
        assertFalse(BbcRecent.recent(h.newBuilder().set("Age","200").build(),now));
        assertFalse(BbcRecent.recent(Headers.of(),now));
        List<BbcRecent> pair = BbcRecent.parse(JSON,true);
        assertEquals(2,pair.size());
        assertTrue(pair.get(0).onAir);
        assertFalse(pair.get(1).onAir);
        assertFalse(BbcRecent.parse(JSON,false).get(0).onAir);
        String first = PLAYING.replace("\"music\"","\"speech\"");
        List<BbcRecent> bad = BbcRecent.parse("{\"data\":[" + first + ",null," + PLAYING + ","
                + PLAYING + "," + PREVIOUS.replace("Example","") + "]}",true);
        assertEquals(1,bad.size());
        assertFalse(bad.get(0).onAir);
        assertFalse(BbcRecent.parse(JSON.replace(":true",":\"true\""),true).get(0).onAir);
        for (String id : BbcRecent.PICKS) assertNotNull(BbcRecent.station(id));
        assertNull(BbcRecent.station("../../other"));
    }

    @Test public void aRelativeTimeBelongsOnlyToTheCheckedSnapshot() throws Exception {
        String sample = JSON.replace("\"end\":183","\"end\":183,\"label\":\"2 Minutes Ago\"");
        assertEquals("2 minutes before check",BbcRecent.parse(sample,true).get(1).timing);
        assertEquals("Recent track",BbcRecent.parse(sample,false).get(1).timing);
        assertEquals("On air when checked",BbcRecent.parse(sample,true).get(0).timing);
        assertEquals("Recent track",BbcRecent.parse(sample.replace("2 Minutes Ago","Now Playing"),true).get(1).timing);
    }

    @Test public void pickPreviousTrackThenConfirmOneRecordingWithoutInterruptingRadio() throws Exception {
        isolated();
        assertEquals(0,requests.get());
        tap("Recent tracks · BBC Radio 1");
        await("Kickstarts");
        assertEquals("https://rms.api.bbc.co.uk/v2/services/bbc_radio_one/segments/latest?limit=10",address.get());
        assertEquals(1,requests.get());
        assertNotNull(find(body,"Satisfy"));
        assertTrue(lookups.isEmpty());
        tap("Add to playlist · Kickstarts by Example");
        worker.submit(() -> {}).get(5,TimeUnit.SECONDS);
        await("Create a playlist with this track");
        assertEquals(Collections.singletonList("Example Kickstarts"),lookups);
        tap("Create a playlist with this track");
        ((EditText)find(body,"Playlist name")).setText("Radio finds");
        assertTrue(lists.list().isEmpty());
        tap("Create playlist and add recording");
        assertEquals(1,lists.list().size());
        assertEquals(1,lists.list().get(0).entries.size());
        assertEquals("Kickstarts",lists.list().get(0).entries.get(0).track.title);
        assertTrue(store.finds().isEmpty());
        assertNull(shadowOf(a).getNextStartedActivity());
    }

    @Test public void malformedAndEmptyCreditsOfferTimeMarkAndRemainRecoverable() throws Exception {
        isolated();
        response.set("not-json");
        tap("Recent tracks · BBC Radio 2");
        await("Mark live on BBC Radio 2");
        assertTrue(store.finds().isEmpty());
        response.set("{\"data\":[]}");
        tap("Refresh recent tracks");
        await("Mark live on BBC Radio 2");
        tap("Mark live on BBC Radio 2");
        assertTrue(store.finds().get(0).live);
        response.set(JSON);
        tap("Refresh recent tracks");
        await("Kickstarts");
        assertTrue(page.back());
        assertNull(find(body,"Kickstarts"));
        assertNotNull(find(body,"Read player"));
        assertTrue(page.back());
        assertNotNull(find(body,"Find live track"));
        assertTrue(lookups.isEmpty());
    }

    @Test public void displayFieldsAndSingleCreditLinesAreReviewable() {
        MediaMetadata display = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE,"With or Without You")
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,"U2").build();
        assertEquals("U2 With or Without You",RadioPlayer.credit(display,1).query());
        MediaMetadata single = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE,"Example – Kickstarts").build();
        assertEquals("Example Kickstarts",RadioPlayer.credit(single,1).query());
        assertNull(RadioPlayer.credit(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE,"Just a programme").build(),1));
    }

    private EditText field(View v, String label) {
        if (v instanceof EditText && label.equals(v.getContentDescription())) return (EditText)v;
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i=0;i<group.getChildCount();i++) {
                EditText result = field(group.getChildAt(i),label);
                if (result != null) return result;
            }
        }
        return null;
    }

    @Test public void plainTextPhoneShareOpensEditableDraft() {
        controller.newIntent(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,"Example – Kickstarts"));
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        View form = dialog.getWindow().getDecorView();
        assertEquals("Example",field(form,"Artist").getText().toString());
        assertEquals("Kickstarts",field(form,"Title and mix").getText().toString());
        assertTrue(new RadarStore(a).finds().isEmpty());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        assertEquals("Example Kickstarts",new RadarStore(a).finds().get(0).query());
    }
}
