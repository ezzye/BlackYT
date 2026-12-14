// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import uk.blackyt.app.RadarStore.Find;
import uk.blackyt.app.RadarStore.ShowLink;

/** Display metadata only. Each provider supplies its own fixed endpoints and validates identifiers. */
final class RadioProgramme {
    interface Client {
        int pageSize();
        void episodes(String series, int offset, Consumer<Episodes> callback);
        void tracks(Episode episode, Consumer<Tracklist> callback);
        void cancel();
    }

    private RadioProgramme() {}

    static String series(ShowLink link) {
        String id = BbcProgramme.series(link);
        return id.isEmpty() ? NtsProgramme.series(link.page) : id;
    }

    static Episode fromPage(String url) {
        String pid = BbcProgramme.episodeId(url);
        if (!pid.isEmpty()) return new Episode(pid,"","BBC Sounds","Episode","","");
        return NtsProgramme.fromPage(url);
    }

    static String date(Instant instant) { return instant == null ? "" : DATE.format(instant); }

    private static final String BBC = "https://www.bbc.co.uk/";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH)
            .withZone(BbcSchedule.UK);

    static final class Episode {
        final String pid, version, show, title, date, duration, ntsShow;

        Episode(String pid, String version, String show, String title, String date, String duration) {
            this(pid,version,show,title,date,duration,"");
        }

        Episode(String pid, String version, String show, String title, String date, String duration, String ntsShow) {
            if (ntsShow.isEmpty()) {
                if (!BbcSchedule.PID.matcher(pid).matches() || (!version.isEmpty() && !BbcSchedule.PID.matcher(version).matches()))
                    throw new IllegalArgumentException("Invalid BBC episode.");
            } else if (!NtsProgramme.slug(ntsShow) || !NtsProgramme.slug(pid) || !version.isEmpty())
                throw new IllegalArgumentException("Invalid NTS episode.");
            this.ntsShow = ntsShow;
            this.pid = pid;
            this.version = version;
            this.show = show;
            this.title = title;
            this.date = date;
            this.duration = duration;
        }

        String player() {
            return ntsShow.isEmpty() ? BBC + "sounds/play/" + pid
                    : "https://www.nts.live/shows/" + ntsShow + "/episodes/" + pid;
        }
        String programme() { return ntsShow.isEmpty() ? BBC + "programmes/" + pid : player(); }
        String detail() { return join(date, duration); }
        String source() {
            String label = join(show, date);
            return title.equals(show) || label.length()+title.length()>297 ? label : join(label,title);
        }
    }

    static String join(String first, String second) {
        if (first.isEmpty()) return second;
        return second.isEmpty() ? first : first + " · " + second;
    }

    static final class Episodes {
        final List<Episode> rows;
        final int next;
        Episodes(List<Episode> rows, int next) {
            this.rows = Collections.unmodifiableList(rows);
            this.next = next;
        }
    }

    static final class Credit {
        final String artist, title, offset;
        Credit(String artist, String title, int start) {
            this.artist = artist;
            this.title = title;
            if (start < 0 || start >= 86400) offset = "";
            else if (start < 3600) offset = String.format(Locale.UK,"%d:%02d",start/60,start%60);
            else offset = String.format(Locale.UK,"%d:%02d:%02d",start/3600,(start/60)%60,start%60);
        }
    }

    static final class Tracklist {
        final Episode episode;
        final List<Credit> rows;
        final boolean original;
        Tracklist(Episode episode, List<Credit> rows, boolean original) {
            this.episode = episode;
            this.rows = rows;
            this.original = original;
        }

        Find find(Credit credit) {
            return new Find(null,episode.source(),episode.player(),credit.artist,credit.title,
                    original ? "Original broadcast. Replay timings may differ." : "",credit.offset,
                    System.currentTimeMillis(),false);
        }
    }
}
