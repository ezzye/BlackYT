// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Build;
import android.provider.Settings;

import java.util.Locale;

import uk.blackyt.app.RadarStore.Find;

/** Called by a visible Read player button only. Never store, play or search automatically. */
final class RadioPlayer {
    private RadioPlayer() {}

    private static ComponentName listener(Context c) {
        return new ComponentName(c, RadioPlayerAccess.class);
    }

    static boolean enabled(Context c) {
        if (Build.VERSION.SDK_INT < 27) return false;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        try { return nm != null && nm.isNotificationListenerAccessGranted(listener(c)); }
        catch (SecurityException denied) { return false; }
    }

    static Intent settings(Context c) {
        if (Build.VERSION.SDK_INT >= 30) {
            return new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener(c).flattenToString());
        }
        return new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
    }

    static Find read(Context c) {
        if (!enabled(c)) return null;
        MediaSessionManager manager = c.getSystemService(MediaSessionManager.class);
        if (manager == null) return null;
        MediaController selected = null;
        for (MediaController controller : manager.getActiveSessions(listener(c))) {
            if (c.getPackageName().equals(controller.getPackageName())) continue;
            PlaybackState state = controller.getPlaybackState();
            if (state == null || state.getState() != PlaybackState.STATE_PLAYING) continue;
            if (selected != null) return null; // Two active sessions. Never guess the source.
            selected = controller;
        }
        if (selected == null) return null;
        return credit(selected.getMetadata(), System.currentTimeMillis());
    }

    // A live BBC Sounds session can publish the programme title and its transmission date
    // in the same two fields normally used for the recording and artist.
    private static boolean isProgrammeDate(String value) {
        return value.matches("(?:\\d{1,2}[/.-]\\d{1,2}[/.-](?:\\d{2}|\\d{4})"
                + "|\\d{4}[/.-]\\d{1,2}[/.-]\\d{1,2}"
                + "|\\d{1,2} [a-z]{3,9} \\d{4})");
    }

    private static String clean(String value) {
        if (value == null || value.length() > 200 || value.matches("(?s).*[\\p{C}\\p{Zl}\\p{Zp}<>].*")
                || value.contains("://")) return "";
        String t = value.trim();
        String s = t.toLowerCase(Locale.UK);
        if (isProgrammeDate(s) || s.contains("rewound to") || s.equals("live") || s.equals("unknown") || s.equals("unknown artist")
                || s.equals("bbc sounds") || s.startsWith("bbc radio ") || s.startsWith("bbc 1xtra") || s.startsWith("live on ")
                || s.startsWith("now playing:") || s.matches("radio [1-6](?:xtra| dance| anthems| music)?")
                || s.matches("\\d{1,2}:\\d\\d\\s*(am|pm)?")) return "";
        return t;
    }

    private static Find pair(String artist, String title, long time) {
        if (title.isEmpty() || artist.isEmpty() || artist.equalsIgnoreCase(title)
                || artist.toLowerCase(Locale.UK).startsWith("with ")) return null;
        return new Find(null,"Phone player","",artist,title,"","",time,false);
    }

    static Find credit(MediaMetadata metadata, long time) {
        if (metadata == null) return null;
        String artist = clean(metadata.getString(MediaMetadata.METADATA_KEY_ARTIST));
        String title = clean(metadata.getString(MediaMetadata.METADATA_KEY_TITLE));
        String display = clean(metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE));
        Find found = pair(artist,title.isEmpty() ? display : title,time);
        if (found != null) return found;
        // Some radio apps supply just one formatted line, others only the two visible display fields.
        // These are always tentative. The user can swap the order before saving or searching.
        String subtitle = clean(metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE));
        for (String line : new String[]{display,title,subtitle}) {
            RadarLinks.Share parsed = RadarLinks.share(line);
            if (parsed != null && parsed.url.isEmpty()) {
                found = pair(clean(parsed.artist),clean(parsed.title),time);
                if (found != null) return found;
            }
        }
        return pair(subtitle,display,time);
    }
}
