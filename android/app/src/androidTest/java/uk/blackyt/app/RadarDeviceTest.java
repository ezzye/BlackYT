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
import androidx.test.runner.lifecycle.ActivityLifecycleCallback;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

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
    private final String fixtureFile = "radar_ui_check_" + java.util.UUID.randomUUID();
    private final SharedPreferences radar = context.getSharedPreferences(fixtureFile, Context.MODE_PRIVATE);
    private final RadarStore store = new RadarStore(radar);
    private final ActivityLifecycleCallback inject = (instance, stage) -> {
        if (stage != Stage.PRE_ON_CREATE || !(instance instanceof MainActivity)) return;
        try {
            Field field = MainActivity.class.getDeclaredField("radarStore");
            field.setAccessible(true);
            field.set(instance, store);
        } catch (ReflectiveOperationException missing) { throw new AssertionError(missing); }
    };
    private final SharedPreferences ui = context.getSharedPreferences("blackyt_ui", 0);
    private Map<String, ?> uiBefore;
    private Activity activity;

    @Before public void prepare() {
        assumeTrue(Build.VERSION.SDK_INT >= 29);
        // Inject a private test store before Android constructs any screen, including on recreation.
        ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(inject);
        uiBefore = ui.getAll();
    }

    @After public void restore() throws Exception {
        try {
            if (activity != null) main(() -> { activity.finish(); return true; });
            settle();
        } finally {
            ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(inject);
            context.deleteSharedPreferences(fixtureFile);
        }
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
            else if (value instanceof java.util.Set) {
                java.util.Set<String> items = new java.util.HashSet<>();
                for (Object member : (java.util.Set<?>)value) items.add((String)member);
                edit.putStringSet(key, items);
            }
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
        RadarStore.Station first = new RadarStore(radar).stations().get(0);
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
        Instrumentation.ActivityMonitor monitor = monitorPages(web);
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

    private Instrumentation.ActivityMonitor monitorPages(List<Intent> web) {
        // Capture exact handoffs without touching provider accounts or starting playback.
        Instrumentation.ActivityMonitor monitor = new Instrumentation.ActivityMonitor() {
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent) {
                if (!Intent.ACTION_VIEW.equals(intent.getAction())) return null;
                web.add(new Intent(intent));
                return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null);
            }
        };
        inst.addMonitor(monitor);
        return monitor;
    }

    private void expectPage(List<Intent> web, String button, String url) throws Exception {
        click(button);
        assertEquals(button,1,web.size());
        Intent target = web.remove(0);
        assertTrue(target.hasCategory(Intent.CATEGORY_BROWSABLE));
        assertNull(target.getComponent());
        assertEquals(url,target.getDataString());
    }

    @Test public void bbcStationsFavouritesAndListSurviveRelaunch() throws Exception {
        launch(new Intent());
        click("Radar tab");
        capture("home");
        click("Find stations and shows");
        assertTrue(hasText("Your stations · 4"));
        click("Search in BBC Sounds");
        assertTrue(hasText("BBC Sounds · 71"));
        capture("bbc");
        fill("Station search","6 Music");
        assertTrue(hasText("BBC Radio 6 Music"));
        click("Add BBC Radio 6 Music");
        assertTrue(hasAction("View saved BBC Radio 6 Music"));
        assertEquals(5,store.stations().size());
        fill("Station search","1xtra"); click("Add BBC Radio 1Xtra");
        fill("Station search","London");
        click("Filter by Local");
        assertTrue(hasText("BBC Sounds · 1"));
        click("Add BBC Radio London");
        assertEquals(7,store.stations().size());
        click("Finish finding stations");
        assertTrue(hasAction("Schedule · BBC Radio London"));
        click("Favourite BBC Radio London");
        click("Favourite BBC Radio 6 Music");
        assertEquals(2,store.favourites().size());
        click("Collapse BBC Radio London");
        assertTrue(hasAction("Expand BBC Radio 6 Music"));
        launch(new Intent());
        click("Radar tab");
        assertTrue(hasAction("Show station cards"));
        assertTrue(hasAction("Unfavourite BBC Radio London"));
        assertTrue(hasAction("Unfavourite BBC Radio 6 Music"));
        capture("compact");
        click("Show favourites");
        assertFalse(hasAction("Expand Rinse FM"));
        assertTrue(hasAction("Expand BBC Radio London"));
        click("Expand BBC Radio 6 Music");
        assertTrue(hasAction("Schedule · BBC Radio 6 Music"));
        capture("favourites");
        click("Show all stations");
        click("Show station cards");
        assertTrue(hasAction("Manage Rinse FM"));
        launch(new Intent());
        click("Radar tab");
        assertTrue(hasAction("Use compact station list"));
        click("Unfavourite BBC Radio London");
        assertEquals(1,store.favourites().size());
        assertSilent();
    }

    @Test public void bbcPreviewScheduleAndLegacyShare() throws Exception {
        launch(share("https://www.bbc.co.uk/sounds/play/live:bbc_6music?partner=uk"));
        assertEquals(4,store.stations().size());
        choose("Add BBC Radio 6 Music");
        assertEquals("https://www.bbc.co.uk/sounds/play/live/bbc_6music",store.stations().get(4).live);
        launch(share("https://www.bbc.co.uk/sounds/schedules/bbc_6music"));
        choose("View BBC Radio 6 Music");
        assertEquals(5,store.stations().size());
        List<Intent> web = new ArrayList<>();
        Instrumentation.ActivityMonitor monitor = monitorPages(web);
        try {
            expectPage(web,"Live · BBC Radio 6 Music","https://www.bbc.co.uk/sounds/play/live/bbc_6music");
            click("Schedule · BBC Radio 6 Music");
            assertTrue(web.isEmpty());
            expectPage(web,"BBC schedule · BBC Radio 6 Music","https://www.bbc.co.uk/sounds/schedules/bbc_6music");
            click("Back from schedule");
            click("Add station or show"); choose("BBC Sounds");
            fill("Station search","radio one dance");
            expectPage(web,"Preview BBC Radio 1 Dance","https://www.bbc.co.uk/sounds/play/live/bbc_radio_one_dance");
            fill("Station search","radio London");
            expectPage(web,"Preview BBC Radio London","https://www.bbc.co.uk/sounds/play/live/bbc_london");
            assertEquals(5,store.stations().size());
        } finally { inst.removeMonitor(monitor); }
        assertSilent();
    }

    private void waitForListing() throws Exception {
        await(() -> mainUnchecked(() -> views().stream().anyMatch(v ->
                desc(v).startsWith("Favourite show ") || desc(v).startsWith("Unfavourite show ") ||
                        desc(v).startsWith("Retry BBC schedule"))),40000,"No BBC programme listings");
        settle();
        assertFalse("The BBC schedule was incomplete",hasAction("Retry BBC schedule"));
    }

    private void recreateRadar() throws Exception {
        Activity old = activity;
        Instrumentation.ActivityMonitor fresh = inst.addMonitor(MainActivity.class.getName(),null,false);
        try {
            main(() -> { old.recreate(); return true; });
            activity = fresh.waitForActivityWithTimeout(12000);
            assertNotNull(activity);
            assertNotSame(old,activity);
        } finally { inst.removeMonitor(fresh); }
        settle();
        assertSame(store,read("radarStore"));
    }

    @Test public void browse1XtraStarAProgrammeAndReturnToItsEpisodesAfterRelaunch() throws Exception {
        launch(new Intent());
        List<Intent> web = new ArrayList<>();
        Instrumentation.ActivityMonitor monitor = monitorPages(web);
        try {
            click("Radar tab"); click("Find stations and shows"); click("Search in BBC Sounds");
            fill("Station search","1Xtra"); settle();
            capture("choose-1xtra");
            click("Add BBC Radio 1Xtra"); click("Finish finding stations");
            assertTrue(visibleAction("Schedule · BBC Radio 1Xtra"));
            capture("xtra-card");
            click("Schedule · BBC Radio 1Xtra"); waitForListing();
            assertTrue(hasText("UK time"));
            assertTrue(hasAction("Choose date"));
            capture("xtra-day");
            click("Next day"); waitForListing();
            String tomorrow = java.time.LocalDate.now(BbcSchedule.UK).plusDays(1).toString();
            expectPage(web,"BBC schedule · BBC Radio 1Xtra","https://www.bbc.co.uk/sounds/schedules/bbc_1xtra/"+tomorrow);
            click("Previous day"); waitForListing();
            click("Browse next 7 days"); waitForListing();
            assertTrue(web.isEmpty());
            capture("xtra-week");
            // Prefer a familiar presenter, but tolerate future lineup changes.
            fill("Schedule search","DJ Target"); settle();
            boolean exact = hasAction("Favourite show DJ Target ·");
            if (!exact) { fill("Schedule search",""); settle(); }
            String action = main(() -> views().stream().map(this::desc)
                    .filter(d -> d.startsWith(exact ? "Favourite show DJ Target ·" : "Favourite show ")).findFirst().orElse(""));
            assertFalse("No 1Xtra show could be starred",action.isEmpty());
            click(action);
            assertEquals(1,store.favouriteShows().size());
            RadarStore.ShowLink chosen = store.favouriteShows().values().iterator().next();
            if (exact) assertEquals("https://www.bbc.co.uk/sounds/brand/b0071ryj",chosen.page);
            assertTrue(chosen.page.matches("https://www\\.bbc\\.co\\.uk/sounds/(brand|series)/[a-z0-9]{8,16}"));
            assertTrue(store.favourites().isEmpty());
            assertTrue(store.stations().get(4).shows.isEmpty());
            assertTrue(store.finds().isEmpty());
            assertTrue(web.isEmpty());
            assertTrue(hasAction("Unfavourite show "+chosen.name));
            capture("xtra-starred");
            expectPage(web,"Show · "+chosen.name,chosen.page);
            String query = main(() -> input("Schedule search").getText().toString());
            recreateRadar();
            waitForListing();
            assertEquals(query,main(() -> input("Schedule search").getText().toString()));
            assertTrue(hasAction("Return to day schedule"));
            assertTrue(hasAction("Unfavourite show "+chosen.name));
            click("View show favourites");
            assertTrue(hasText("Favourite shows · 1"));
            assertFalse(hasAction("Manage BBC Radio 1Xtra"));
            expectPage(web,"Open show "+chosen.name,chosen.page);
            launch(new Intent());
            click("Radar tab"); click("Show favourites");
            assertTrue(visibleAction("Open show "+chosen.name));
            expectPage(web,"Open show "+chosen.name,chosen.page);
            click("Find shows"); fill("Show search",chosen.name); settle();
            assertTrue(visibleAction("Open show "+chosen.name));
            if (hasAction("Search 7 days · BBC Radio 1Xtra")) {
                click("Search 7 days · BBC Radio 1Xtra"); waitForListing();
                assertEquals(chosen.name,main(() -> input("Schedule search").getText().toString()));
                assertTrue(hasAction("Unfavourite show "+chosen.name));
                click("Back from schedule");
                assertEquals(chosen.name,main(() -> input("Show search").getText().toString()));
            }
            click("Back to Music Radar");
            click("Unfavourite show "+chosen.name);
            assertTrue(store.favouriteShows().isEmpty());
            assertEquals(5,store.stations().size());
            assertTrue(web.isEmpty());
            android.os.Bundle evidence = new android.os.Bundle();
            evidence.putString("stream","\n1Xtra week → "+chosen.name+" → "+chosen.page+" after relaunch\n");
            inst.sendStatus(2,evidence);
            assertSilent();
        } finally { inst.removeMonitor(monitor); }
    }

    @Test public void dayStarsAlsoAppearInWeekAndAreIndependentOfStationStars() throws Exception {
        launch(new Intent());
        click("Radar tab"); click("Find shows");
        fill("Show search","1 extra"); settle();
        assertTrue(visibleAction("Browse schedule · BBC Radio 1Xtra"));
        click("Browse schedule · BBC Radio 1Xtra"); waitForListing();
        // A day can carry two broadcasts of the same programme. Every visible copy should update.
        fill("Schedule search","Seani B"); settle();
        if (!hasAction("Favourite show ")) { fill("Schedule search",""); settle(); }
        String action = main(() -> views().stream().map(this::desc)
                .filter(d -> d.startsWith("Favourite show ")).findFirst().orElse(""));
        assertFalse(action.isEmpty());
        click(action);
        RadarStore.ShowLink chosen = store.favouriteShows().values().iterator().next();
        fill("Schedule search",chosen.name); settle();
        assertFalse(hasAction("Favourite show "+chosen.name+" ·"));
        assertTrue(hasAction("Unfavourite show "+chosen.name+" ·"));
        int starred = main(() -> (int)views().stream().filter(v ->
                desc(v).startsWith("Unfavourite show "+chosen.name+" ·")).count());
        capture("xtra-repeat");
        click("Browse next 7 days"); waitForListing();
        assertEquals(Integer.valueOf(1),main(() -> (int)views().stream().filter(v ->
                desc(v).startsWith("Unfavourite show "+chosen.name+" ·")).count()));
        assertEquals(4,store.stations().size());
        assertEquals(1,store.favouriteShows().size());
        click("Return to day schedule"); waitForListing();
        assertTrue(hasAction("Unfavourite show "+chosen.name));
        click("Back from schedule");
        assertEquals("1 extra",main(() -> input("Show search").getText().toString()));
        click("Back to Music Radar"); click("Favourite NTS");
        click("Manage NTS"); choose("Favourite show · Radiant Life with Ruby Savage");
        click("Show favourites");
        assertTrue(hasText("Favourite shows · 2"));
        assertTrue(hasText("Favourite stations · 1"));
        assertTrue(hasAction("Open show Radiant Life"));
        assertTrue(hasAction("Open show "+chosen.name));
        capture("xtra-favourites");
        click("Unfavourite show Radiant Life");
        click("Unfavourite show "+chosen.name);
        assertTrue(store.favouriteShows().isEmpty());
        assertTrue(store.favourites().contains("nts"));
        assertTrue(hasAction("Catch-up · Radiant Life"));
        android.os.Bundle proof = new android.os.Bundle();
        proof.putString("stream","\n1Xtra "+chosen.name+" · "+starred+" starred day slots → one week row\n");
        inst.sendStatus(2,proof);
        assertSilent();
    }

    @Test public void findShowsAndBbcAddShowPickerUseNoClipboard() throws Exception {
        launch(share("https://www.bbc.co.uk/sounds/schedules/bbc_1xtra/"+java.time.LocalDate.now(BbcSchedule.UK)));
        choose("Browse BBC Radio 1Xtra schedule");
        assertTrue(hasAction("BBC schedule · BBC Radio 1Xtra"));
        click("Back from schedule");
        assertEquals(4,store.stations().size());
        click("Find shows"); capture("find-shows");
        List<Intent> web = new ArrayList<>();
        Instrumentation.ActivityMonitor monitor = monitorPages(web);
        try {
            fill("Show search","Ruby"); settle();
            click("Favourite show Radiant Life"); click("View show favourites");
            expectPage(web,"Open show Radiant Life","https://www.nts.live/shows/ruby-savage");
            click("Find shows"); fill("Show search","NTS"); settle();
            expectPage(web,"Open schedule · NTS","https://www.nts.live/schedule");
            fill("Show search","Garage & soul"); settle();
            expectPage(web,"Search Google for shows","https://www.google.com/search?q=Garage%20%26%20soul%20radio%20show%20catch%20up%20official%20site");
            click("Back to Music Radar");
            click("Add station or show"); choose("BBC Sounds");
            fill("Station search","1Xtra"); settle();
            click("Add BBC Radio 1Xtra"); click("Finish finding stations");
            click("Manage BBC Radio 1Xtra"); choose("Add show"); choose("Browse schedule");
            assertTrue(hasAction("Browse next 7 days"));
            click("Next day"); click("Previous day"); click("Back from schedule");
            assertTrue(hasAction("Schedule · BBC Radio 1Xtra"));
            assertTrue(web.isEmpty());
            click("Add station or show"); choose("Add show"); choose("BBC Radio 1Xtra"); choose("Enter show link");
            assertEquals("",main(() -> input("Show or catch-up").getText().toString()));
            assertTrue(store.stations().get(4).shows.isEmpty());
            assertSilent();
        } finally { inst.removeMonitor(monitor); }
    }

    @Test public void shareAProgrammeDirectlyToFavouritesChecksThePageAndKeepsTheDraft() throws Exception {
        String link = "https://www.nts.live/shows/uk-garage-evolutions";
        launch(share(link)); choose("Favourite show");
        assertEquals("NTS",main(() -> input("Station name").getText().toString()));
        assertEquals(link,main(() -> input("Show or catch-up").getText().toString()));
        confirm();
        assertTrue(hasText("Enter a show name"));
        fill("Show name","UK Garage Evolutions");
        recreateRadar();
        assertEquals(link,main(() -> input("Show or catch-up").getText().toString()));
        assertEquals("UK Garage Evolutions",main(() -> input("Show name").getText().toString()));
        assertTrue(store.favouriteShows().isEmpty());
        confirm();
        assertEquals(1,store.favouriteShows().size());
        assertEquals(4,store.stations().size());
        assertEquals(1,store.stations().get(1).shows.size());
        assertTrue(hasAction("Open show UK Garage Evolutions"));
        launch(share(link+"?utm_source=radio")); choose("Favourite show");
        assertTrue(visibleAction("Open show UK Garage Evolutions"));
        assertEquals(1,store.favouriteShows().size());
        launch(share("https://www.nts.live/shows/ruby-savage")); choose("Favourite show");
        assertEquals("Radiant Life with Ruby Savage",main(() -> input("Show name").getText().toString()));
        assertEquals(1,store.favouriteShows().size());
        assertSilent();
    }

    @Test public void fiveHundredShowsKeepFavouriteStationsAndSearchInReach() throws Exception {
        org.json.JSONArray entries = new org.json.JSONArray();
        for (int i=1;i<=500;i++)
            entries.put(new RadarStore.ShowLink("Broadcasts","Show number "+i,"https://radio.example/s/"+i,false).json());
        assertTrue(radar.edit().putString("favourite_shows_v1",entries.toString()).commit());
        store.toggleFavourite("nts");
        launch(new Intent()); click("Radar tab"); click("Show favourites");
        assertTrue(hasText("Favourite shows · 500"));
        assertTrue(hasAction("More favourite shows"));
        assertFalse(hasAction("Open show Show number 21 ·"));
        click("More favourite shows");
        assertTrue(hasAction("Open show Show number 21 ·"));
        click("Collapse favourite shows");
        assertTrue(visibleAction("Unfavourite NTS"));
        click("Find shows"); fill("Show search","number 500"); settle();
        assertTrue(visibleAction("Open show Show number 500 ·"));
        click("Unfavourite show Show number 500");
        assertEquals(499,store.favouriteShows().size());
        click("Back to Music Radar");
        assertTrue(visibleAction("Unfavourite NTS"));
        click("Expand favourite shows");
        assertTrue(hasText("Favourite shows · 499"));
        assertSilent();
    }

    @Test public void hundredStationsRemainSearchableWhenAttachingAShow() throws Exception {
        org.json.JSONArray entries = new org.json.JSONArray();
        for (RadarStore.Station station: RadarCatalogue.starters()) entries.put(station.json());
        for (BbcStation b : BbcStation.ALL) entries.put(b.station().json());
        while (entries.length()<100) {
            int n=entries.length()+1;
            List<RadarStore.Show> shows = new ArrayList<>();
            if (n==100) for (int i=1; i<50; i++)
                shows.add(new RadarStore.Show(null,"Daytime "+i,"https://radio.example/day-"+i,""));
            entries.put(new RadarStore.Station(null,"Local station "+n,"https://radio.example/"+n,
                    "Garage and house","",shows).json());
        }
        assertTrue(radar.edit().putString("stations_v1",entries.toString()).commit());
        launch(new Intent());
        click("Radar tab");
        assertTrue(hasText("Stations · 100"));
        assertTrue(hasAction("Expand Local station 100"));
        click("Find stations and shows");
        fill("Station search","Ruby Savage");
        assertTrue(hasAction("View NTS · Radiant Life"));
        click("View NTS · Radiant Life");
        assertTrue(hasAction("Catch-up · Radiant Life"));
        click("Add station or show"); choose("Add show");
        fill("Station search","station 100");
        assertTrue(hasText("Your stations · 1"));
        click("View Local station 100");
        fill("Show name","Night flights");
        fill("Show or catch-up","https://radio.example/night-flights");
        confirm();
        assertTrue(hasAction("Catch-up · Night flights"));
        assertEquals(50,store.stations().get(99).shows.size());
        assertEquals(100,store.stations().size());
        click("Find stations and shows");
        fill("Station search","Night flights");
        click("View Local station 100 · Night flights");
        assertTrue(hasAction("Manage Local station 100"));
        assertTrue("The matching show must scroll into view",visibleAction("Catch-up · Night flights"));
        capture("deep-show");
        click("Favourite Local station 100");
        click("Show favourites");
        assertFalse(hasAction("Expand Local station 99"));
        assertTrue(hasAction("Expand Local station 100"));
        assertSilent();
    }


    @Test public void internetSearchOnPixelPreviewsThenSavesHomepageOnly() throws Exception {
        launch(new Intent());
        click("Radar tab"); click("Find stations and shows"); click("Search in Internet");
        click("Filter by Genre");
        click("Filter by UK only");
        fill("Station search","UK garage");
        assertFalse(hasAction("Review "));
        assertTrue(hasText("Search sends your terms"));
        click("Search online");
        await(() -> mainUnchecked(() -> views().stream().anyMatch(v ->
                desc(v).startsWith("Review ") || v instanceof TextView &&
                        (((TextView)v).getText().toString().contains("unavailable")
                        || ((TextView)v).getText().toString().contains("No compatible")))),
                22000,"Directory lookup did not finish");
        assertFalse("Radio Browser was unavailable on the device",hasText("is unavailable"));
        assertTrue("No usable UK garage website returned",hasAction("Review "));
        capture("online");
        click("Review ");
        String url=main(() -> input("Station or live page").getText().toString());
        String name=main(() -> input("Station name").getText().toString());
        assertTrue(url.startsWith("https://"));
        assertFalse(name.isEmpty());
        assertEquals(4,store.stations().size());
        confirm();
        assertEquals(5,store.stations().size());
        assertEquals(url,store.stations().get(4).live);
        android.os.Bundle evidence = new android.os.Bundle();
        evidence.putString("stream", "\nDirectory test received a UK garage station page on " + RadarLinks.host(url) + "\n");
        inst.sendStatus(2,evidence);
        launch(new Intent());
        click("Radar tab");
        assertTrue(hasAction("Manage "+name));
        assertSilent();
    }

    @Test public void searchesByStationNameDirectlyFromAll() throws Exception {
        launch(new Intent());
        click("Radar tab"); click("Find stations and shows");
        fill("Station search","Jazz FM");
        assertFalse(hasAction("Review "));
        click("By station name");
        await(() -> mainUnchecked(() -> views().stream().anyMatch(v ->
                desc(v).startsWith("Review ") || v instanceof TextView &&
                (((TextView)v).getText().toString().contains("unavailable")
                || ((TextView)v).getText().toString().contains("No compatible")))),
                22000,"Name lookup did not finish");
        assertTrue("No Jazz FM station sites returned",visibleAction("Review "));
        click("Review ");
        assertTrue(main(() -> input("Station or live page").getText().toString()).startsWith("https://"));
        main(() -> {
            for (View v : views()) if (v.getId()==android.R.id.button2) return v.performClick();
            throw new AssertionError("No cancel button");
        });
        settle();
        assertEquals(4,store.stations().size());
        click("Back to Music Radar");
        assertSilent();
    }

    @Test public void editingWhileOnlineRequestRunsDiscardsStaleResults() throws Exception {
        launch(new Intent());
        click("Radar tab"); click("Find stations and shows"); click("Search in Internet");
        fill("Station search","Jazz FM");
        main(() -> {
            for (View v : views()) if (desc(v).equals("Search online")) {
                v.performClick();
                input("Station search").setText("Unsubmitted edit");
                return true;
            }
            throw new AssertionError("No search button");
        });
        settle();
        assertFalse(hasText("Searching…"));
        assertFalse(hasAction("Review "));
        click("Search in BBC Sounds"); fill("Station search","Radio Cymru");
        assertTrue(hasText("BBC Radio Cymru"));
        assertFalse(hasAction("Review "));
        click("Back to Music Radar");
        assertEquals(4,store.stations().size());
        assertSilent();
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
        assertSame("A test must never use personal Radar data", store, read("radarStore"));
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
    private boolean visibleAction(String prefix) throws Exception {
        return main(() -> views().stream().anyMatch(v -> v.isClickable() && desc(v).startsWith(prefix)
                && v.getGlobalVisibleRect(new android.graphics.Rect()) && v.isShown()));
    }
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
                || read("radarStore") != store) return;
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
