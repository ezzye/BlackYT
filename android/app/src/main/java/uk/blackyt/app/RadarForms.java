// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.RadarStore.Show;
import uk.blackyt.app.RadarStore.ShowLink;
import uk.blackyt.app.RadarStore.Station;

/** Editors use explicit confirmation, including for shares. Keep unsaved fields across recreation. */
@androidx.media3.common.util.UnstableApi
final class RadarForms {
    private final MainActivity activity;
    private final RadarStore store;
    private final RadarPage page;
    private final Map<String, EditText> fields = new LinkedHashMap<>();
    private Bundle draft;
    private AlertDialog dialog;

    RadarForms(MainActivity activity, RadarStore store, RadarPage page) {
        this.activity = activity;
        this.store = store;
        this.page = page;
    }

    void station(Station edit, String link, boolean includeShow) {
        Bundle b = new Bundle();
        b.putString("form", "station");
        b.putBoolean("include", includeShow);
        if (edit != null) {
            b.putString("station", edit.id);
            b.putString("name", edit.name);
            b.putString("live", edit.live);
            b.putString("note", edit.note);
            b.putString("tracks", edit.tracks);
        } else b.putString(includeShow ? "page" : "live", link);
        open(b);
    }

    void stationSuggestion(Station candidate) {
        Bundle b = new Bundle();
        b.putString("form", "station");
        b.putString("name", candidate.name);
        b.putString("live", candidate.live);
        b.putString("note", candidate.note);
        b.putBoolean("directory", true);
        open(b);
    }

    void show(Station station, Show edit, String link) {
        Bundle b = new Bundle();
        b.putString("form", "show");
        b.putString("station", station.id);
        b.putString("label", station.name);
        if (edit != null) {
            b.putString("show", edit.id);
            b.putString("showName", edit.name);
            b.putString("page", edit.page);
            b.putString("tracks", edit.tracks);
        } else b.putString("page", link);
        open(b);
    }

    void favouriteShow(String link, String name, String station) {
        Bundle b = new Bundle();
        b.putString("form","favourite");
        b.putString("showName",name);
        b.putString("name",station);
        b.putString("page",link);
        open(b);
    }

    void sharedPage(String host, String url) {
        Bundle b = new Bundle();
        b.putString("form", "find");
        b.putString("label", host);
        b.putString("url", url);
        b.putLong("time", System.currentTimeMillis());
        open(b);
    }

    void track(String label, String url, String artist, String title, boolean episode, boolean unsigned) {
        Bundle b = new Bundle();
        b.putString("form", "find");
        b.putString("label", label);
        b.putString("url", url);
        b.putString("artist", artist);
        b.putString("title", title);
        b.putBoolean("episode", episode);
        b.putBoolean("unsigned", unsigned);
        if (!url.isEmpty() && !unsigned && !episode) b.putString("stationPage", url);
        b.putLong("time", System.currentTimeMillis());
        open(b);
    }

    void edit(Find f) {
        Bundle b = new Bundle();
        b.putString("form", "find");
        b.putString("id", f.id);
        b.putString("label", f.label);
        b.putString("url", f.url);
        b.putString("artist", f.artist);
        b.putString("title", f.title);
        b.putBoolean("liveMark", f.live);
        b.putString("offset", f.offset);
        b.putString("note", f.note);
        b.putLong("time", f.time);
        open(b);
    }

    Bundle snapshot() {
        if (draft == null || dialog == null || !dialog.isShowing()) return null;
        Bundle b = new Bundle(draft);
        for (String name : fields.keySet()) b.putString(name, value(name));
        return b;
    }

    void close() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
        draft = null;
        fields.clear();
    }

    void open(Bundle b) {
        if (b == null) return;
        close();
        draft = b;
        ScrollView scroll = new ScrollView(activity);
        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = activity.dp(22);
        form.setPadding(pad, activity.dp(8), pad, activity.dp(4));
        scroll.addView(form);
        String title;
        String help;
        String action;
        switch (b.getString("form", "")) {
            case "station":
                boolean include = b.getBoolean("include");
                title = b.containsKey("station") ? "Edit station" : include ? "New station and show" : "Add station";
                help = include ? "Only have a show? Enter its name and link. We’ll use its website for the station name."
                        : b.getBoolean("directory") ? "Check the name and website before adding this Radio Browser listing."
                        : "Use the station’s official HTTPS page. You can add several shows to it.";
                action = b.containsKey("station") ? "Save changes" : "Add station";
                field(form, "name", include ? "Station name (optional)" : "Station name", 90);
                field(form, "live", include ? "Station page (optional)" : "Station or live page", RadarLinks.MAX_URL);
                if (include) {
                    field(form, "showName", "Show name", 120);
                    field(form, "page", "Show or catch-up page", RadarLinks.MAX_URL);
                }
                field(form, "note", "Genre or note (optional)", 180);
                field(form, "tracks", include ? "Show tracklist (optional)" : "Station playlist (optional)", RadarLinks.MAX_URL);
                break;
            case "favourite":
                title = "Favourite show";
                help = "Check the page before saving. A series page lets you return for new episodes.";
                action = "Add to favourites";
                field(form,"showName","Show name",160);
                field(form,"name","Station name (optional)",90);
                field(form,"page","Show or catch-up page",RadarLinks.MAX_URL);
                break;
            case "show":
                title = b.containsKey("show") ? "Edit show" : "Add show";
                help = "On " + b.getString("label") + ". Use the series page for catch-up.";
                action = b.containsKey("show") ? "Save changes" : "Add show";
                field(form, "showName", "Show name", 120);
                field(form, "page", "Show or catch-up page", RadarLinks.MAX_URL);
                field(form, "tracks", "Show tracklist (optional)", RadarLinks.MAX_URL);
                break;
            default:
                boolean unsigned = b.getBoolean("unsigned");
                boolean episode = b.getBoolean("episode");
                title = b.containsKey("id") ? "Edit find" : episode ? "Mark episode time" : "Save a track";
                help = b.getString("label") + (unsigned ? " · Use Share on the song to get its track link."
                        : "Shared tracklist".equals(b.getString("label")) ? " · Check the artist and title before saving."
                        : episode ? " · Enter the time shown in the station’s player." : "");
                action = b.containsKey("id") ? "Save changes" : "Save find";
                if (unsigned) field(form, "url", "Unsigned Radio track link", RadarLinks.MAX_URL);
                if (episode) field(form, "offset", "Time in episode", 10);
                field(form, "artist", "Artist", 200);
                field(form, "title", "Title and mix", 200);
                field(form, "note", b.getBoolean("liveMark") ? "Channel or clue" : "Note or clue", 500);
                if (!unsigned) field(form, "url", "Source or episode link", RadarLinks.MAX_URL);
                if (!episode && !unsigned && !b.getBoolean("liveMark"))
                    field(form, "offset", "Time in episode (optional)", 10);
                break;
        }
        TextView intro = activity.text(help, 14, MainActivity.MUTED, false);
        form.addView(intro, 0);
        TextView error = activity.text("", 14, 0xffffaf99, true);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        error.setVisibility(View.GONE);
        form.addView(error);
        AlertDialog opened = new AlertDialog.Builder(activity).setTitle(title).setView(scroll)
                .setNegativeButton("Cancel", null).setPositiveButton(action, null).create();
        dialog = opened;
        opened.setOnDismissListener(d -> {
            if (dialog == opened) { dialog = null; draft = null; fields.clear(); }
        });
        opened.show();
        opened.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                save(b);
                opened.dismiss();
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(e.getMessage());
                error.setVisibility(View.VISIBLE);
                error.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
            }
        });
    }

    private void field(LinearLayout form, String key, String label, int limit) {
        TextView caption = activity.text(label, 13, MainActivity.CREAM, true);
        form.addView(caption, activity.lp(-1, -2, 0, 12, 0, 0));
        EditText input = new EditText(activity);
        input.setContentDescription(label);
        input.setSingleLine(true);
        input.setTextColor(MainActivity.CREAM);
        input.setHintTextColor(MainActivity.MUTED);
        input.setTextSize(16);
        input.setMinHeight(activity.dp(48));
        input.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        if (limit == RadarLinks.MAX_URL) {
            input.setHint("https://…");
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        } else if ("offset".equals(key)) {
            input.setHint("23:40 or 1:23:40");
        } else {
            input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        }
        input.setText(draft.getString(key, ""));
        input.setSelection(input.length());
        form.addView(input, activity.lp(-1, -2, 0, 0, 0, 2));
        fields.put(key, input);
    }

    private String value(String key) {
        EditText input = fields.get(key);
        return input == null ? "" : input.getText().toString().trim();
    }

    private Station selected(Bundle b) {
        for (Station s : store.stations()) if (s.id.equals(b.getString("station"))) return s;
        throw new IllegalArgumentException("This station is no longer on Radar.");
    }

    private void save(Bundle b) {
        switch (b.getString("form", "")) {
            case "station":
                boolean include = b.getBoolean("include");
                boolean edit = b.containsKey("station");
                List<Show> shows = edit ? selected(b).shows : new ArrayList<>();
                if (include) shows.add(new Show(null, value("showName"), value("page"), value("tracks")));
                String name = value("name");
                if (include && name.isEmpty()) name = RadarLinks.host(shows.get(0).page);
                Station station = new Station(b.getString("station"), name, value("live"),
                        value("note"), include ? "" : value("tracks"), shows);
                store.putStation(station);
                page.stationSaved(station.id, edit ? "Station updated" : "Station added");
                break;
            case "favourite":
                String url = RadarLinks.url(value("page"));
                if (url.isEmpty() || value("showName").isEmpty())
                    throw new IllegalArgumentException("Enter a show name and its page.");
                String broadcaster = value("name").isEmpty() ? RadarLinks.host(url) : value("name");
                boolean added = store.saveFavouriteShow(new ShowLink(broadcaster,value("showName"),url,false));
                page.showFavourites();
                page.toast(added ? "Added to favourites" : "Already in favourites");
                break;
            case "show":
                Station parent = selected(b);
                store.putShow(parent.id, new Show(b.getString("show"), value("showName"),
                        value("page"), value("tracks")));
                page.stationSaved(parent.id, b.containsKey("show") ? "Show updated" : "Show added");
                break;
            default:
                if (b.getBoolean("unsigned") && !RadarLinks.isUnsignedTrack(RadarLinks.url(value("url"))))
                    throw new IllegalArgumentException("Paste a streamit2.me/track/ link from the song’s Share button.");
                if (b.getBoolean("episode") && value("offset").isEmpty())
                    throw new IllegalArgumentException("Enter the elapsed time shown in the player.");
                if (b.containsKey("stationPage") && value("url").equals(b.getString("stationPage"))
                        && value("title").isEmpty() && value("artist").isEmpty()
                        && value("note").isEmpty() && value("offset").isEmpty())
                    throw new IllegalArgumentException("Enter a title, artist, time or clue.");
                Find find = new Find(b.getString("id"), b.getString("label"), value("url"),
                        value("artist"), value("title"), value("note"), value("offset"),
                        b.getLong("time"), b.getBoolean("liveMark"));
                page.findSaved(find, b.containsKey("id"));
                break;
        }
    }
}
