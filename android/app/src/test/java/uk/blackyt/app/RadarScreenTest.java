// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class RadarScreenTest {
    private ActivityController<MainActivity> controller;
    private MainActivity activity;

    private void start(Intent intent) {
        controller = Robolectric.buildActivity(MainActivity.class, intent).create();
        activity = controller.get();
    }
    @After public void finish() {
        if (controller != null) controller.destroy();
    }
    private View locate(View root, String prefix) {
        if (root.getVisibility() != View.VISIBLE) return null;
        if (root.getContentDescription() != null && root.getContentDescription().toString().startsWith(prefix)
                && (root.isClickable() || root instanceof EditText)) return root;
        if (root instanceof TextView && root.isClickable()
                && ((TextView) root).getText().toString().startsWith(prefix)) return root;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup)root;
            for (int i=0; i<g.getChildCount(); i++) {
                View result = locate(g.getChildAt(i), prefix);
                if (result != null) return result;
            }
        }
        return null;
    }
    private void click(String name) {
        View view = locate(activity.findViewById(android.R.id.content), name);
        assertNotNull("No action " + name, view);
        assertTrue(view.performClick());
    }
    private EditText field(String label) {
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        return (EditText) locate(dialog.getWindow().getDecorView(), label);
    }
    private void expectWeb(String action, String url) {
        click(action);
        Intent target = shadowOf(activity).getNextStartedActivity();
        assertNotNull(target);
        assertEquals(Intent.ACTION_VIEW, target.getAction());
        assertEquals(url, target.getDataString());
        assertTrue(target.hasCategory(Intent.CATEGORY_BROWSABLE));
        assertNull(target.getComponent());
    }
    private Intent share(String text) {
        return new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
    }

    @Test public void separatesLiveCatchUpAndStationPlayerLinks() {
        start(new Intent());
        click("Radar tab");
        assertNull(shadowOf(activity).getNextStartedActivity());
        expectWeb("Live · Rinse FM", "https://www.rinse.fm/channels/uk");
        expectWeb("Catch-up · Interplanetary", "https://www.rinse.fm/shows/interplanetary-criminal");
        expectWeb("Live · NTS", "https://www.nts.live/");
        expectWeb("Catch-up · Radiant", "https://www.nts.live/shows/ruby-savage");
        expectWeb("Live · Worldwide FM", "https://www.worldwidefm.net/");
        expectWeb("Catch-up · Gilles", "https://www.worldwidefm.net/hosts/gilles-peterson");
        expectWeb("Open station · Unsigned", "https://streamit2.me/");
        assertTrue(new RadarStore(activity).finds().isEmpty());
    }

    @Test public void favouriteShowAndStationHaveSeparateActionsAndCatchUpSurvivesRecreation() {
        RadarStore store = new RadarStore(org.robolectric.RuntimeEnvironment.getApplication());
        RadarStore.Station station = store.stations().get(0);
        store.toggleShow(new RadarStore.ShowLink(station,station.shows.get(0)));
        store.toggleFavourite("nts");
        start(new Intent());
        click("Radar tab");
        click("Show favourites");
        Bundle saved = new Bundle();
        controller.saveInstanceState(saved).destroy();
        controller = Robolectric.buildActivity(MainActivity.class).create(saved);
        activity = controller.get();
        assertNull(shadowOf(activity).getNextStartedActivity());
        expectWeb("Open show Interplanetary","https://www.rinse.fm/shows/interplanetary-criminal");
        click("Unfavourite show Interplanetary");
        assertTrue(store.favouriteShows().isEmpty());
        assertTrue(store.favourites().contains("nts"));
        click("Show all stations");
        expectWeb("Catch-up · Radiant","https://www.nts.live/shows/ruby-savage");
    }

    @Test public void savesARealPickOnceAndKeepsTheSourceAndEscapedSpotifyQuery() {
        start(new Intent());
        click("Radar tab"); click("Show Track picks · 13 Sep");
        assertNotNull(locate(activity.findViewById(android.R.id.content),"Full tracklist · Radiant"));
        assertNotNull(locate(activity.findViewById(android.R.id.content),"Episodes · Radiant"));
        click("Save track Come Ye");
        assertEquals(1, new RadarStore(activity).finds().size());
        click("View saved finds for Come Ye");
        expectWeb("Spotify · Search Spotify", "https://open.spotify.com/search/Nina%20Simone%20Come%20Ye");
        expectWeb("Source · NTS", "https://www.nts.live/shows/ruby-savage/episodes/ruby-savage-13th-september-2026");
        click("Library tab"); click("Music Radar · Saved finds");
        click("Edit find Come Ye");
        assertEquals("Nina Simone",field("Artist").getText().toString());
        assertEquals("Come Ye",field("Title and mix").getText().toString());
    }

    @Test public void unsignedShareIsAnEditableDraftUntilConfirmationEvenAfterRecreation() {
        start(share("Check out \"A track\" by The Artist\nhttps://streamit2.me/track/a-track"));
        RadarStore store = new RadarStore(activity);
        assertTrue(store.finds().isEmpty());
        assertNull(shadowOf(activity).getNextStartedActivity());
        assertEquals("The Artist",field("Artist").getText().toString());
        field("Title and mix").setText("A track (dub)");
        Bundle saved = new Bundle();
        controller.saveInstanceState(saved).destroy();
        controller = Robolectric.buildActivity(MainActivity.class).create(saved);
        activity = controller.get();
        assertEquals("A track (dub)",field("Title and mix").getText().toString());
        assertTrue(store.finds().isEmpty());
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        assertEquals("A track (dub)", store.finds().get(0).title);
        assertEquals("https://streamit2.me/track/a-track", store.finds().get(0).url);
        assertNull(shadowOf(activity).getNextStartedActivity());
    }

    @Test public void selectedTrackTextCanBeCorrectedBeforeSaving() {
        start(share("Artist – Song"));
        RadarStore store = new RadarStore(activity);
        assertTrue(store.finds().isEmpty());
        assertEquals("Artist", field("Artist").getText().toString());
        field("Title and mix").setText("Song (Dub)");
        field("Source or episode").setText("radio.example/show");
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        assertEquals("Artist Song (Dub)", store.finds().get(0).query());
        assertEquals("https://radio.example/show", store.finds().get(0).url);
        assertNull(shadowOf(activity).getNextStartedActivity());
    }

    @Test public void linkOnlyShareOpensSaveFormAndNeverRebroadcasts() {
        start(share("https://radio.example/listen-again"));
        AlertDialog picker = ShadowAlertDialog.getLatestAlertDialog();
        android.widget.ListView choices = picker.getListView();
        int row = choices.getCount()-1;
        assertEquals("Save track or episode", choices.getItemAtPosition(row));
        choices.performItemClick(null, row, row);
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        assertEquals("https://radio.example/listen-again", new RadarStore(activity).finds().get(0).url);
        assertNull(shadowOf(activity).getNextStartedActivity());
    }

    @Test public void cancelUnknownShareMakesNoChangeAndBadSchemesCannotLaunch() {
        start(share("https://radio.example/sunday"));
        AlertDialog preview = ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(preview.isShowing());
        preview.cancel();
        assertEquals(4, new RadarStore(activity).stations().size());
        assertNull(shadowOf(activity).getNextStartedActivity());
        controller.newIntent(share("intent://malformed.invalid"));
        assertFalse(preview.isShowing());
        assertNull(shadowOf(activity).getNextStartedActivity());
        assertTrue(new RadarStore(activity).finds().isEmpty());
    }
}
