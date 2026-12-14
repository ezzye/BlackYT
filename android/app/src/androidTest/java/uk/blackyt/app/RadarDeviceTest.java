// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import androidx.media3.session.MediaController;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Signed-build checks against native views. No settings, media volume or playlists are reset. */
@RunWith(AndroidJUnit4.class)
@androidx.media3.common.util.UnstableApi
public final class RadarDeviceTest {
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final Context context = inst.getTargetContext();
    private final RadarStore store = new RadarStore(context);
    private final SharedPreferences radar = context.getSharedPreferences(RadarStore.FILE, 0);
    private final SharedPreferences ui = context.getSharedPreferences("blackyt_ui", 0);
    private Map<String, ?> radarBefore, uiBefore;
    private Activity activity;

    @Before public void prepare() {
        assumeTrue(Build.VERSION.SDK_INT >= 29);
        radarBefore = radar.getAll();
        // The suite temporarily adds and removes starter entries. Never run against personal Radar data.
        assumeTrue("Use the unmodified starter catalogue for these checks", radarBefore.isEmpty());
        uiBefore = ui.getAll();
    }

    @After public void restore() throws Exception {
        if (activity != null) main(() -> { activity.finish(); return true; });
        settle();
        restoreKeys(radar, radarBefore, "stations_v1", "finds_v1");
        restoreKeys(ui, uiBefore, "query", "music", "creator_mode", "recent_searches", "include", "exclude");
    }

    private void restoreKeys(SharedPreferences prefs, Map<String, ?> original, String... keys) {
        if (original == null) return;
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : keys) {
            Object value = original.get(key);
            if (value == null) edit.remove(key);
            else if (value instanceof String) edit.putString(key, (String)value);
            else if (value instanceof Boolean) edit.putBoolean(key, (Boolean)value);
        }
        assertTrue(edit.commit());
    }

    @Test public void stationAndTwoShowsSurviveRelaunchAndRemovalKeepsLiveMark() throws Exception {
        int before = store.stations().size();
        launch(new Intent());
        click("Radar tab");
        assertTrue(hasText("Music Radar"));
        assertTrue(hasText("Interplanetary Criminal"));
        assertTrue(hasText("Radiant Life with Ruby Savage"));
        assertTrue(hasText("Gilles Peterson"));
        assertTrue(hasText("Unsigned Radio"));
        capture("stations");
        click("Add station or show"); choose("Add station");
        fill("Station name", "Pixel Radio");
        fill("Station or live page", "http://radio.example");
        confirm();
        assertTrue(hasText("Enter an HTTPS"));
        assertEquals(before, store.stations().size());
        fill("Station or live page", "https://www.nts.live/?utm_source=duplicate");
        confirm();
        assertTrue(hasText("Station already added"));
        assertEquals(before, store.stations().size());
        fill("Station or live page", "https://radio.example");
        fill("Genre or note", "Garage");
        fill("Station playlist", "https://radio.example/list");
        confirm();
        assertEquals(before+1, store.stations().size());
        click("Manage Pixel Radio"); choose("Add show");
        fill("Show name", "The first show");
        fill("Show or catch-up", "https://radio.example/one");
        fill("Show tracklist", "https://radio.example/one/list");
        confirm();
        click("Add station or show"); choose("Add show"); choose("Pixel Radio");
        fill("Show name", "The second show");
        fill("Show or catch-up", "https://radio.example/two");
        confirm();
        click("Manage Pixel Radio"); choose("Move to top");
        launch(new Intent());
        click("Radar tab");
        RadarStore.Station first = new RadarStore(context).stations().get(0);
        assertEquals("Pixel Radio", first.name);
        assertEquals(2, first.shows.size());
        assertEquals("https://radio.example/one/list", first.shows.get(0).tracks);
        assertEquals("https://radio.example/two", first.shows.get(1).page);
        assertTrue(hasText("The second show"));
        capture("custom-station");
        click("Manage show The second show"); choose("Edit show · The second show");
        fill("Show name", "Renamed show"); confirm();
        assertTrue(hasText("Renamed show"));
        click("Manage show Renamed show"); choose("Remove show · Renamed show"); confirm();
        assertEquals(1, store.stations().get(0).shows.size());
        click("Manage Pixel Radio"); choose("Edit station");
        fill("Station name","Test radio"); confirm();
        long beforeTime = System.currentTimeMillis();
        click("Mark live on Test radio");
        RadarStore.Find mark = store.finds().get(0);
        assertTrue(mark.live);
        assertTrue(mark.time >= beforeTime && mark.time <= System.currentTimeMillis());
        assertEquals("Test radio", mark.label);
        click("Manage Test radio"); choose("Remove station"); confirm();
        assertEquals(before, store.stations().size());
        click("Library tab"); click("Music Radar · Saved finds");
        assertTrue(hasText("Live moment"));
        click("Edit find Live moment");
        fill("Channel or clue", "Channel 1"); confirm();
        assertEquals("Channel 1", store.finds().get(0).note);
        assertEquals("https://radio.example/", store.finds().get(0).url);
        click("Manage find Live moment"); choose("Remove find"); confirm();
        assertFalse(store.finds().stream().anyMatch(f -> f.id.equals(mark.id)));
        assertSilent();
    }

    @Test public void saveTrackEpisodeAndSearchWithoutAutoplay() throws Exception {
        int count = store.finds().size();
        launch(new Intent());
        click("Radar tab"); click("Show Track picks · 13 Sep");
        capture("picks");
        click("Save track Come Ye");
        assertEquals("Nina Simone Come Ye", store.finds().get(0).query());
        assertEquals(count+1, store.finds().size());
        click("View saved finds for Come Ye");
        assertTrue(hasText("Nina Simone"));
        assertTrue(hasText("Come Ye"));
        click("Stations ·");
        click("Show Episode · 13 Nov");
        click("Mark episode time for Interplanetary");
        fill("Time in episode", "12:71"); confirm();
        assertTrue(hasText("Use minutes and seconds"));
        fill("Time in episode", "23:40"); fill("Note or clue", "Vocal over breakbeat"); confirm();
        launch(new Intent());
        click("Library tab"); click("Music Radar · Saved finds");
        assertEquals(count+2, store.finds().size());
        assertEquals("23:40", store.finds().get(0).offset);
        assertTrue(hasText("At 23:40"));
        assertTrue(hasText("Vocal over breakbeat"));
        capture("finds");
        click("Find in BlackYT: Nina Simone Come Ye");
        assertEquals("Nina Simone Come Ye", main(() -> input("Search songs").getText().toString()));
        await(() -> mainUnchecked(() -> !((Boolean) read("activeSearch"))), 50000, "Music search did not finish");
        String summary = main(() -> "status=" + read("statusMessage") + " active=" + read("activeSearch")
                + " mode=" + read("musicMode") + " generation=" + read("searchGeneration")
                + " results=" + ((List<?>)read("results")).size());
        android.os.Bundle details = new android.os.Bundle();
        details.putString("stream", "\nRadar lookup " + summary + "\n");
        inst.sendStatus(2, details);
        assertTrue("Nina Simone's Come Ye missing from the results. " + summary, main(() ->
                ((List<?>) read("results")).stream().anyMatch(item -> {
                    YouTubeRepository.Track track = (YouTubeRepository.Track) item;
                    String name = (track.title+" "+track.channel).toLowerCase(java.util.Locale.ROOT);
                    return name.contains("come ye") && name.contains("nina simone");
                })));
        assertSilent();
        main(() -> { activity.onBackPressed(); return true; });
        settle();
        assertTrue(hasText("Come Ye"));
        assertSilent();
    }

    @Test public void sharedStationShowAndUnsignedTrackNeedConfirmation() throws Exception {
        int count = store.finds().size(), original = store.stations().size();
        launch(share("https://example.org/radio"));
        assertEquals(original, store.stations().size());
        choose("Add station");
        assertEquals("https://example.org/radio", main(() -> input("Station or live page").getText().toString()));
        fill("Station name", "Shared station"); confirm();
        assertEquals(original + 1, store.stations().size());
        launch(share("Catch up https://example.org/sessions"));
        choose("Add show on Shared station");
        fill("Show name", "Shared show"); confirm();
        assertEquals("Shared show", store.stations().get(original).shows.get(0).name);
        launch(share("Check out \"Test track\" by Test artist\nhttps://streamit2.me/track/radar-test-fixture"));
        assertEquals(count, store.finds().size());
        assertEquals("Test artist", main(() -> input("Artist").getText().toString()));
        assertEquals("Test track", main(() -> input("Title and mix").getText().toString()));
        confirm();
        assertEquals(count+1, store.finds().size());
        assertEquals("https://streamit2.me/track/radar-test-fixture", store.finds().get(0).url);
        launch(share("https://streamit2.me/track/radar-test-fixture"));
        confirm();
        assertEquals(count+1, store.finds().size());
        assertEquals("Test artist", store.finds().get(0).artist);
        assertSilent();
    }

    @Test public void aShowAloneSuggestionsAndSharedTracklistText() throws Exception {
        int original = store.stations().size(), count = store.finds().size();
        launch(new Intent());
        click("Radar tab"); click("Add station or show"); choose("Add show");
        choose("＋ New station and show");
        fill("Show name", "Local selection");
        fill("Show or catch-up", "https://fm.example/episodes");
        confirm();
        RadarStore.Station added = store.stations().get(original);
        assertEquals("fm.example", added.name);
        assertEquals("", added.live);
        assertEquals("Local selection", added.shows.get(0).name);
        assertFalse(hasAction("Live · fm.example"));
        assertTrue(hasAction("Catch-up · Local selection"));
        click("Manage fm.example"); choose("Remove station"); confirm();
        click("Add station or show"); choose("Suggestions & removed stations");
        choose("NTS · UK Garage Evolutions");
        click("Manage show UK Garage Evolutions"); choose("Make first show");
        launch(new Intent());
        click("Radar tab");
        assertEquals("UK Garage Evolutions", store.stations().get(1).shows.get(0).name);
        assertTrue(hasAction("Catch-up · Radiant Life"));
        click("Manage Rinse FM"); choose("Remove station"); confirm();
        assertEquals(original - 1, store.stations().size());
        click("Add station or show"); choose("Suggestions & removed stations"); choose("Rinse FM");
        assertEquals(original, store.stations().size());
        assertTrue(hasAction("Catch-up · Interplanetary Criminal"));
        launch(share("Tracklist artist – Test tune"));
        assertEquals(count, store.finds().size());
        assertEquals("Tracklist artist", main(() -> input("Artist").getText().toString()));
        assertEquals("Test tune", main(() -> input("Title and mix").getText().toString()));
        fill("Title and mix", "Test tune (Garage mix)"); confirm();
        assertEquals("Tracklist artist Test tune (Garage mix)",store.finds().get(0).query());
        assertSilent();
    }

    @Test public void radarLeavesAlreadyQueuedMediaUntouched() throws Exception {
        launch(new Intent());
        assertSilent();
        String id = "radarQA1234";
        MediaController player = main(() -> (MediaController)read("controller"));
        try {
            main(() -> {
                assertEquals(0, player.getMediaItemCount());
                player.addMediaItem(NativeMediaItems.fromTrack(
                        new YouTubeRepository.Track(id, "Queue test", "Music Radar", 180), null));
                return true;
            });
            settle();
            click("Radar tab"); click("Mark live on NTS"); click("Saved finds ·");
            assertTrue(hasText("Live moment"));
            click("Library tab"); click("Music Radar · Saved finds");
            click("Queue tab");
            assertTrue(hasText("Queue test"));
            assertTrue(main(() -> player.getMediaItemCount() == 1
                    && id.equals(player.getMediaItemAt(0).mediaId)
                    && !player.getPlayWhenReady() && !player.isPlaying()));
        } finally {
            main(() -> {
                for (int i=player.getMediaItemCount()-1; i>=0; i--)
                    if (id.equals(player.getMediaItemAt(i).mediaId)) player.removeMediaItem(i);
                return true;
            });
            settle();
        }
        assertSilent();
    }


    @Test public void editingAShowSurvivesActivityRecreationWithoutSavingIt() throws Exception {
        launch(new Intent());
        click("Radar tab"); click("Manage NTS"); choose("Add show");
        fill("Show name", "An unsaved show"); fill("Show or catch-up", "https://radio.example/unsaved");
        Activity old = activity;
        Instrumentation.ActivityMonitor fresh = inst.addMonitor(MainActivity.class.getName(), null, false);
        try {
            main(() -> { old.recreate(); return true; });
            activity = fresh.waitForActivityWithTimeout(12000);
            assertNotNull(activity);
            assertNotSame(old, activity);
        } finally { inst.removeMonitor(fresh); }
        settle();
        assertEquals("An unsaved show", main(() -> input("Show name").getText().toString()));
        assertEquals("https://radio.example/unsaved", main(() -> input("Show or catch-up").getText().toString()));
        assertEquals(1,store.stations().get(1).shows.size());
        main(() -> {
            for (View v : views()) if (v.getId()==android.R.id.button2) return v.performClick();
            throw new AssertionError("No cancel button");
        });
        settle();
        assertFalse(hasText("An unsaved show"));
        assertEquals(1,store.stations().get(1).shows.size());
        assertSilent();
    }

    @Test public void outboundPagesAndSpotifyUseOnlyExplicitBrowserActions() throws Exception {
        launch(new Intent());
        List<Intent> web = new ArrayList<>();
        // Capture the exact handoffs from the installed app. Do not sign in or touch provider accounts.
        Instrumentation.ActivityMonitor monitor = new Instrumentation.ActivityMonitor() {
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent) {
                if (!Intent.ACTION_VIEW.equals(intent.getAction())) return null;
                web.add(new Intent(intent));
                return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null);
            }
        };
        inst.addMonitor(monitor);
        try {
            click("Radar tab");
            assertTrue(web.isEmpty());
            expectPage(web, "Live · Rinse FM", "https://www.rinse.fm/channels/uk");
            expectPage(web, "Catch-up · Interplanetary", "https://www.rinse.fm/shows/interplanetary-criminal");
            expectPage(web, "Live · NTS", "https://www.nts.live/");
            expectPage(web, "Catch-up · Radiant", "https://www.nts.live/shows/ruby-savage");
            expectPage(web, "Live · Worldwide", "https://www.worldwidefm.net/");
            expectPage(web, "Catch-up · Gilles", "https://www.worldwidefm.net/hosts/gilles-peterson");
            expectPage(web, "Open station · Unsigned", "https://streamit2.me/");
            click("Show Episode · 13 Nov");
            expectPage(web, "Episode · Interplanetary", "https://www.rinse.fm/episodes/interplanetary-criminal-13-11-2026-1900");
            click("Show Track picks · 26 Nov");
            expectPage(web, "Full tracklist · Gilles", "https://www.worldwidefm.net/episode/gilles-peterson-26-11-2026");
            click("Show Track picks · 13 Sep");
            String ruby = "https://www.nts.live/shows/ruby-savage/episodes/ruby-savage-13th-september-2026";
            expectPage(web, "Full tracklist · Radiant", ruby);
            click("Save track Come Ye"); click("View saved finds for Come Ye");
            assertTrue(web.isEmpty());
            expectPage(web, "Source · NTS", ruby);
            expectPage(web, "Spotify · Search Spotify", "https://open.spotify.com/search/Nina%20Simone%20Come%20Ye");
            assertSilent();
        } finally { inst.removeMonitor(monitor); }
    }

    private void expectPage(List<Intent> web, String button, String url) throws Exception {
        click(button);
        assertEquals(button,1,web.size());
        Intent target = web.remove(0);
        assertTrue(target.hasCategory(Intent.CATEGORY_BROWSABLE));
        assertNull(target.getComponent());
        assertEquals(url,target.getDataString());
    }

    @Test public void originalYtShareStillOpensAsTimedPreview() throws Exception {
        launch(share("https://youtu.be/EmaXeEdlJkI?t=205s"));
        assertEquals("https://www.youtube.com/watch?v=EmaXeEdlJkI&t=205s",
                main(() -> input("Search songs").getText().toString()));
        assertEquals(205000L, main(() -> (Long)read("sharedStartMs")).longValue());
        assertSilent();
    }

    private Intent share(String text) {
        return new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
    }

    private void launch(Intent intent) {
        intent.setComponent(new ComponentName(context, MainActivity.class))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        // A monitor kept across launches can report the previous activity's resume.
        Instrumentation.ActivityMonitor monitor = inst.addMonitor(MainActivity.class.getName(), null, false);
        try {
            context.startActivity(intent);
            Activity next = monitor.waitForActivityWithTimeout(12000);
            assertNotNull("BlackYT did not open", next);
            assertNotSame("Expected a fresh BlackYT activity", activity, next);
            activity = next;
        } finally { inst.removeMonitor(monitor); }
        settle();
        assertTrue("No active BlackYT window", mainUnchecked(() -> !activity.isDestroyed()
                && activity.getWindow().getDecorView().isAttachedToWindow()));
    }

    private Object read(String name) {
        try {
            Field f = MainActivity.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(activity);
        } catch (ReflectiveOperationException missing) { throw new AssertionError(missing); }
    }

    private void assertSilent() throws Exception {
        await(() -> mainUnchecked(() -> read("controller") != null),12000,"Media controller did not connect");
        assertTrue(main(() -> {
            MediaController c = (MediaController)read("controller");
            return !c.getPlayWhenReady() && !c.isPlaying() && c.getMediaItemCount()==0;
        }));
    }

    private void settle() { inst.waitForIdleSync(); SystemClock.sleep(190); }
    private static void await(Supplier<Boolean> condition, long timeout, String message) {
        long until = SystemClock.elapsedRealtime() + timeout;
        while (SystemClock.elapsedRealtime() < until) {
            if (condition.get()) return;
            SystemClock.sleep(120);
        }
        fail(message);
    }

    private <T> T main(Supplier<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work::get);
        inst.runOnMainSync(task);
        return task.get(10, TimeUnit.SECONDS);
    }
    private <T> T mainUnchecked(Supplier<T> work) {
        try { return main(work); } catch (Exception e) { throw new AssertionError(e); }
    }

    private List<View> views() {
        List<View> values = new ArrayList<>();
        for (View root : WindowInspector.getGlobalWindowViews()) collect(root,values);
        java.util.Collections.reverse(values);
        return values;
    }
    private void collect(View v, List<View> found) {
        if (v.getVisibility() != View.VISIBLE) return;
        found.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i=0; i<group.getChildCount(); i++) collect(group.getChildAt(i),found);
        }
    }
    private String desc(View v) { return String.valueOf(v.getContentDescription()); }
    private boolean hasAction(String prefix) throws Exception {
        return main(() -> views().stream().anyMatch(v -> v.isClickable() && desc(v).startsWith(prefix)));
    }
    private boolean hasText(String s) throws Exception {
        return main(() -> {
            for (View v : views()) if (v instanceof TextView && ((TextView)v).getText().toString().contains(s)) return true;
            return false;
        });
    }
    private void click(String action) throws Exception {
        main(() -> {
            for (View v : views()) if (v.isClickable() && (desc(v).startsWith(action)
                    || v instanceof TextView && ((TextView)v).getText().toString().startsWith(action))) {
                assertTrue("Disabled " + action, v.isEnabled());
                return v.performClick();
            }
            throw new AssertionError("No control " + action);
        });
        settle();
    }
    private void choose(String item) throws Exception {
        main(() -> {
            for (View v : views()) if (v instanceof ListView) {
                ListView list = (ListView)v;
                for (int i=0; i<list.getCount(); i++) if (item.equals(list.getItemAtPosition(i)))
                    return list.performItemClick(null, i, list.getItemIdAtPosition(i));
            }
            throw new AssertionError("No menu option " + item);
        });
        settle();
    }
    private EditText input(String label) {
        for (View v : views()) if (v instanceof EditText && desc(v).startsWith(label)) return (EditText)v;
        throw new AssertionError("No field " + label);
    }
    private void fill(String label, String value) throws Exception {
        main(() -> { input(label).setText(value); return true; });
    }
    private void confirm() throws Exception {
        main(() -> {
            for (View v : views()) if (v.getId()==android.R.id.button1) return v.performClick();
            throw new AssertionError("No confirmation button");
        });
        settle();
    }
    private void capture(String name) throws Exception {
        if (!"true".equals(InstrumentationRegistry.getArguments().getString("radar_capture"))
                || !radarBefore.isEmpty()) return;
        settle();
        Bitmap bitmap = main(() -> {
            View view = activity.findViewById(android.R.id.content);
            Bitmap image = Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
            view.draw(new Canvas(image));
            return image;
        });
        File dir = context.getExternalFilesDir("radar-check");
        assertNotNull(dir);
        try (FileOutputStream out = new FileOutputStream(new File(dir,name+".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
        } finally { bitmap.recycle(); }
    }
}
