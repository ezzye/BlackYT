// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.content.Context;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

import uk.blackyt.app.PlaylistStore.Playlist;
import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.YouTubeRepository.Track;

import static uk.blackyt.app.MainActivity.CREAM;
import static uk.blackyt.app.MainActivity.LIME;
import static uk.blackyt.app.MainActivity.MUTED;
import static uk.blackyt.app.MainActivity.PANEL;
import static uk.blackyt.app.RecordingMatch.MUSIC;

/** An explicit, silent, single-credit lookup. No global search, queue or playback state changes. */
@androidx.media3.common.util.UnstableApi
final class RadarPlaylist {
    interface Lookup { List<Track> search(String phrase) throws Exception; }

    /** Remember an explicit choice only while this Radar screen is open. */
    static final class Selection {
        final List<RecordingMatch> matches;
        final RecordingMatch chosen;
        final String playlist;
        Selection(List<RecordingMatch> matches, RecordingMatch chosen, String playlist) {
            this.matches = matches;
            this.chosen = chosen;
            this.playlist = playlist;
        }
    }

    static List<RecordingMatch> lookup(String artist, String title, Lookup source) throws Exception {
        if (artist.contains("://") || title.contains("://")) return Collections.emptyList();
        List<RecordingMatch> options = RecordingMatch.rank(artist,title,source.search(artist+" "+title));
        // Some catalogue searches return the artist's other songs. Give the title priority once.
        if (options.isEmpty() && !artist.equalsIgnoreCase(title) && !Thread.currentThread().isInterrupted())
            options = RecordingMatch.rank(artist,title,source.search(title+" "+artist));
        return options;
    }

    private final MainActivity a;
    private final RadarPage page;
    private final PlaylistStore store;
    private final ExecutorService executor;
    private final Find find;
    private final Lookup lookup;
    private ScrollView scroll;
    private LinearLayout body;
    private Future<?> request;
    private int generation;
    private boolean closed, loading, failed, choosing;
    private List<RecordingMatch> matches = Collections.emptyList();
    private RecordingMatch selected;
    private EditText name;

    RadarPlaylist(MainActivity a, RadarPage page, PlaylistStore store, ExecutorService executor, Find find) {
        this(a,page,store,executor,find,query -> YouTubeRepository.get().search(query,MUSIC));
    }

    RadarPlaylist(MainActivity a, RadarPage page, PlaylistStore store, ExecutorService executor,
                  Find find, Lookup lookup) {
        this.a = a;
        this.page = page;
        this.store = store;
        this.executor = executor;
        this.find = find;
        this.lookup = lookup;
    }

    View build(Bundle state) {
        LinearLayout root = page.column();
        root.setPadding(a.dp(16),a.dp(7),a.dp(16),0);
        LinearLayout top = a.row();
        ImageButton back = a.iconButton(R.drawable.ic_back,"Back from playlist",CREAM);
        back.setOnClickListener(v -> page.back());
        top.addView(back);
        top.addView(a.text("Add to playlist",22,CREAM,true),page.weight());
        root.addView(top);
        scroll = new ScrollView(a);
        body = page.column();
        body.setPadding(a.dp(2),a.dp(6),a.dp(2),a.dp(20));
        scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        Selection prior = page.selection(find);
        if (state == null && prior != null) {
            matches = prior.matches;
            selected = prior.chosen;
            render();
        } else if (state == null || state.getBoolean("loading")) search();
        else {
            // Keep the exact selected ID on rotation. No extra request or repeated write.
            ArrayList<Track> results = new ArrayList<>();
            for (int i=0; i<state.getInt("count"); i++) {
                Bundle t = state.getBundle("match"+i);
                results.add(new Track(t.getString("id"),t.getString("title"),t.getString("channel"),
                        t.getLong("duration"),t.getString("art"),t.getString("creator")));
            }
            matches = RecordingMatch.rank(find.artist,find.title,results);
            for (RecordingMatch candidate : matches)
                if (candidate.track.id.equals(state.getString("selected"))) selected = candidate;
            choosing = state.getBoolean("choosing");
            failed = state.getBoolean("failed");
            render();
            if (selected != null && state.containsKey("draft")) create(state.getString("draft"));
            scroll.post(() -> scroll.scrollTo(0,state.getInt("scroll")));
        }
        return root;
    }

    static Find restore(Bundle state) {
        return new Find(state.getString("id"),state.getString("label"),state.getString("url"),
                state.getString("artist"),state.getString("title"),state.getString("note"),state.getString("offset"),
                state.getLong("time"),state.getBoolean("live"));
    }

    Bundle snapshot() {
        Bundle b = new Bundle();
        b.putString("id",find.id);
        b.putString("label",find.label);
        b.putString("url",find.url);
        b.putString("artist",find.artist);
        b.putString("title",find.title);
        b.putString("note",find.note);
        b.putBoolean("live",find.live);
        b.putString("offset",find.offset);
        b.putLong("time",find.time);
        b.putBoolean("loading",loading);
        b.putBoolean("failed",failed);
        b.putBoolean("choosing",choosing);
        b.putInt("scroll",scroll.getScrollY());
        if (selected != null) b.putString("selected",selected.track.id);
        if (name != null) b.putString("draft",name.getText().toString());
        b.putInt("count",matches.size());
        int i = 0;
        for (RecordingMatch option : matches) {
            Track track = option.track;
            Bundle t = new Bundle();
            t.putString("id",track.id);
            t.putString("title",track.title);
            t.putString("channel",track.channel);
            t.putString("art",track.artworkUrl);
            t.putString("creator",track.creatorUrl);
            t.putLong("duration",track.durationSeconds);
            b.putBundle("match"+i++,t);
        }
        return b;
    }

    boolean back() {
        if (name != null) {
            hideKeyboard();
            name = null;
            render();
            return true;
        }
        if (choosing && selected != null) {
            choosing = false;
            render();
            return true;
        }
        return false;
    }

    private void hideKeyboard() {
        if (name == null) return;
        InputMethodManager keyboard = (InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(name.getWindowToken(),0);
        name.clearFocus();
    }

    void close() {
        closed = true;
        hideKeyboard();
        if (request != null) request.cancel(true);
    }

    private void search() {
        if (closed || loading) return;
        int task = ++generation;
        loading = true;
        failed = false;
        render();
        request = executor.submit(() -> {
            try {
                List<RecordingMatch> ranked = lookup(find.artist,find.title,lookup);
                a.runOnUiThread(() -> complete(task,ranked));
            } catch (Exception unavailable) {
                a.runOnUiThread(() -> complete(task,null));
            }
        });
    }

    private void complete(int task, List<RecordingMatch> ranked) {
        if (closed || generation != task) return;
        loading = false;
        failed = ranked == null;
        matches = failed ? Collections.emptyList() : ranked;
        if (!matches.isEmpty() && matches.get(0).kind == RecordingMatch.Kind.ALIGNED
                && (matches.size() == 1 || matches.get(1).kind != RecordingMatch.Kind.ALIGNED))
            selected = matches.get(0);
        render();
    }

    private void render() {
        body.removeAllViews();
        scroll.scrollTo(0,0);
        body.addView(a.text(find.label,13,MUTED,false));
        body.addView(a.text(find.title,22,CREAM,true),a.lp(-1,-2,0,5,0,2));
        body.addView(a.text(find.artist,16,CREAM,false));
        if (loading) {
            label("Looking for recordings…");
        } else if (matches.isEmpty()) {
            label(failed ? "Couldn’t check recordings" : "No close recording found");
            hint(failed ? "Check your connection or save the credit to try later."
                    : "You can keep this credit in Saved finds and check again later.");
            button("Try again","Retry recording lookup",false,this::search);
        } else if (selected == null || choosing) {
            label("Choose a recording");
            hint("Check the artist and mix. A playlist link may sound different from the broadcast.");
            for (RecordingMatch match : matches) body.addView(recording(match,true),a.lp(-1,-2,0,7,0,0));
        } else {
            label("Recording");
            body.addView(recording(selected,false),a.lp(-1,-2,0,6,0,0));
            if (matches.size() > 1) button("Other recordings","Choose another recording",false,
                    () -> { choosing = true; render(); });
            destinations();
        }
        if (!page.isSaved(find))
            button("Save for later","Save this track in Saved finds",false,() -> {
                page.quickSave(find);
                page.finishPicker();
            });
        if (!loading) hint("Only the selected YouTube link is added. Nothing plays here.");
    }

    private View recording(RecordingMatch match, boolean pick) {
        Track track = match.track;
        LinearLayout card = page.column();
        card.setBackground(a.background(PANEL,16));
        int p = a.dp(14);
        card.setPadding(p,p,p,p);
        String line = track.channel;
        if (track.durationSeconds > 0) line = RadioProgramme.join(line,a.format(track.durationSeconds));
        String tag = match.kind == RecordingMatch.Kind.OTHER_VERSION ? "Check version · may be a different mix"
                : match.kind == RecordingMatch.Kind.CHECK_ARTISTS ? "Check artist credits" : "YouTube Music";
        int accent = match.kind == RecordingMatch.Kind.ALIGNED ? LIME : 0xffffc477;
        card.addView(a.text(tag,13,accent,true));
        card.addView(a.text(track.title,17,CREAM,true),a.lp(-1,-2,0,6,0,3));
        card.addView(a.text(line,14,MUTED,false));
        if (pick) {
            card.addView(a.text("Use this recording  ›",14,LIME,true),a.lp(-1,-2,0,8,0,0));
            card.setContentDescription("Use recording · " + track.title + " · " + line + " · " + tag);
            card.setFocusable(true);
            card.setOnClickListener(v -> { selected = match; choosing = false; render(); });
            a.touchFeedback(card,16);
        }
        return card;
    }

    private void destinations() {
        List<Playlist> playlists = store.list();
        label("Choose a BlackYT playlist");
        if (playlists.size() < PlaylistStore.MAX_PLAYLISTS)
            button("＋ New playlist","Create a playlist with this track",playlists.isEmpty(),() -> create(""));
        else hint("Your playlist limit is reached. Choose an existing one.");
        for (Playlist playlist : playlists) {
            boolean added = false;
            for (PlaylistStore.Entry entry : playlist.entries)
                if (entry.track.id.equals(selected.track.id)) { added = true; break; }
            int n = playlist.entries.size();
            boolean full = n >= PlaylistStore.MAX_TRACKS_PER_PLAYLIST;
            String status = added ? "✓ Added" : full ? "Full" : "＋ Add";
            LinearLayout row = a.row();
            row.setMinimumHeight(a.dp(60));
            row.setPadding(a.dp(11),a.dp(9),a.dp(14),a.dp(9));
            row.setBackground(a.background(PANEL,14));
            LinearLayout title = page.column();
            title.addView(a.text(playlist.name,16,CREAM,true));
            title.addView(a.text(n + (n == 1 ? " track" : " tracks"),13,MUTED,false));
            row.addView(title,page.weight());
            row.addView(a.text(status,14,full && !added ? MUTED : LIME,true));
            row.setContentDescription((added ? "Already in " : full ? "Full playlist " : "Add recording to ") + playlist.name);
            row.setFocusable(true);
            if (added || full) row.setEnabled(false);
            else {
                row.setOnClickListener(v -> add(playlist));
                a.touchFeedback(row,14);
            }
            body.addView(row,a.lp(-1,-2,0,7,0,0));
        }
    }

    private void add(Playlist playlist) {
        if (closed) return;
        try {
            if (store.add(playlist.id,selected.track,MUSIC)) added(playlist.name);
            else {
                page.toast(store.get(playlist.id) == null ? "Playlist unavailable" : "Already in " + playlist.name);
                render();
            }
        } catch (IllegalArgumentException | IllegalStateException problem) { page.toast(problem.getMessage()); }
    }

    private void create(String draft) {
        body.removeAllViews();
        scroll.scrollTo(0,0);
        label("New playlist");
        body.addView(recording(selected,false),a.lp(-1,-2,0,8,0,10));
        name = new EditText(a);
        name.setSingleLine(true);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        name.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        name.setContentDescription("Playlist name");
        name.setHint("Playlist name");
        name.setTextColor(CREAM);
        name.setHintTextColor(MUTED);
        name.setTextSize(16);
        name.setMinHeight(a.dp(54));
        name.setPadding(a.dp(12),a.dp(6),a.dp(12),a.dp(6));
        name.setBackground(a.background(PANEL,14));
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(48)});
        name.setText(draft);
        name.setSelection(name.length());
        body.addView(name);
        button("Create and add","Create playlist and add recording",true,() -> {
            if (closed) return;
            try {
                Playlist created = store.create(name.getText().toString(),new PlaylistStore.Entry(selected.track,MUSIC));
                added(created.name);
            } catch (IllegalArgumentException | IllegalStateException invalid) {
                name.setError(invalid.getMessage());
            }
        });
        button("Cancel","Cancel new playlist",false,this::back);
        name.requestFocus();
        name.post(() -> {
            if (name == null || closed) return;
            InputMethodManager keyboard = (InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (keyboard != null) keyboard.showSoftInput(name,InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private void added(String playlist) {
        page.remember(find,new Selection(matches,selected,playlist));
        page.finishPicker();
        page.toast("Added to " + playlist);
    }

    private void label(String text) {
        TextView view = a.text(text,16,LIME,true);
        view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(view,a.lp(-1,-2,0,17,0,2));
    }

    private void hint(String text) {
        body.addView(a.text(text,14,MUTED,false),a.lp(-1,-2,0,6,0,6));
    }

    private void button(String text, String description, boolean primary, Runnable click) {
        Button button = page.action(text,description,primary,click);
        body.addView(button,a.lp(-1,-2,0,7,0,0));
    }
}
