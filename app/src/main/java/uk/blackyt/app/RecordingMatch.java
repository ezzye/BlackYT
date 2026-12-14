// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import uk.blackyt.app.YouTubeRepository.Track;

/** Rank public music metadata, never claim an audio fingerprint or infer a video ID from a credit. */
final class RecordingMatch {
    static final YouTubeRepository.Rules MUSIC = new YouTubeRepository.Rules(true,"","");
    private static final Pattern FEAT = Pattern.compile("(?i)\\b(?:feat(?:uring)?|ft)\\.?\\s+");
    private static final Pattern GUEST = Pattern.compile("(?i)[(\\[]\\s*(?:feat(?:uring)?|ft)\\.?\\s+[^)\\]]+[)\\]]");
    private static final Pattern LABEL = Pattern.compile("(?i)\\s*[(\\[]\\s*(?:official )?(?:music video|video|audio|lyrics?|lyric video|visuali[sz]er)\\s*[)\\]]\\s*$");
    private static final Pattern ARTIST_BREAK = Pattern.compile("(?i)\\s+(?:x|and|&|feat\\.?|ft\\.?)\\s+|,\\s+");
    private static final Pattern VERSION = Pattern.compile(
            "\\b(?:remix|rmx|mix|edit|dub|bootleg|mashup|flip|refix|vip|rework|cover|karaoke|instrumental|"
            + "live|acoustic|nightcore|sped up|speed up|slowed|reverb|clean|explicit|extended|rerecorded|version|remaster(?:ed)?)\\b");
    private static final Pattern MARKS = Pattern.compile("[\\p{M}'’‘]+");
    private static final Pattern SYMBOL = Pattern.compile("[^\\p{L}\\p{Nd}]+");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}\\p{Cf}]");
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{11}");

    enum Kind { ALIGNED, CHECK_ARTISTS, OTHER_VERSION }
    final Track track;
    final Kind kind;
    private final int rank;

    private RecordingMatch(Track track, Kind kind, int rank) {
        this.track = track;
        this.kind = kind;
        this.rank = rank;
    }

    private static String fold(String value) {
        String clean = Normalizer.normalize(value.toLowerCase(Locale.ROOT),Normalizer.Form.NFKD);
        return SYMBOL.matcher(MARKS.matcher(clean).replaceAll("")).replaceAll(" ").trim();
    }

    private static String song(String title) {
        String clean = GUEST.matcher(LABEL.matcher(title).replaceFirst("")).replaceAll(" ");
        return FEAT.split(clean,2)[0].trim();
    }

    private static String baseTitle(String title) {
        // A remix may be the only release, or only the original may be available.
        for (int i=1; i<title.length(); i++) {
            char c = title.charAt(i);
            if (c != '(' && c != '[' && c != '-' && c != '–' && c != '—') continue;
            if (VERSION.matcher(fold(title.substring(i))).find()) return fold(title.substring(0,i));
        }
        return fold(title);
    }

    private static boolean phrase(String text, String words) {
        return !words.isEmpty() && (" " + text + " ").contains(" " + words + " ");
    }

    private static boolean allWords(String wanted, String text) {
        for (String word : wanted.split(" ")) {
            if (!word.equals("and") && !word.equals("x") && !phrase(text,word)) return false;
        }
        return true;
    }

    private static boolean valid(Track t) {
        return t != null && t.id != null && ID.matcher(t.id).matches()
                && t.title != null && t.channel != null && t.title.length() <= 240 && t.channel.length() <= 160
                && !CONTROL.matcher(t.title).find() && !CONTROL.matcher(t.channel).find();
    }

    static List<RecordingMatch> rank(String artist, String title, List<Track> options) {
        List<RecordingMatch> matches = new ArrayList<>();
        String lead = fold(ARTIST_BREAK.split(artist,2)[0]), full = fold(artist);
        String wanted = fold(song(title)), base = baseTitle(song(title));
        String credited = fold(FEAT.matcher(title).replaceAll(" "));
        if (base.isEmpty() || lead.isEmpty() || options == null) return Collections.emptyList();
        Set<String> seen = new HashSet<>();
        for (Track t : options) {
            if (!valid(t) || !seen.add(t.id)) continue;
            String channel = fold(t.channel).replaceFirst(" topic$","");
            String name = fold(song(t.title));
            String detail = fold(t.title) + " " + channel;
            boolean channelArtist = phrase(channel,lead);
            boolean prefix = name.startsWith(lead+" ");
            if (!(channelArtist || prefix) || !phrase(name,base)) continue;
            boolean sameTitle = name.equals(wanted) || name.equals(full+" "+wanted) || name.equals(lead+" "+wanted);
            boolean byArtist = channel.equals(lead) || channel.equals(full) || channel.startsWith(lead+" and ");
            boolean all = allWords(full,detail) && allWords(credited,detail);
            boolean suspicious = t.durationSeconds > 1200 || (t.durationSeconds > 0 && t.durationSeconds < 30)
                    || (VERSION.matcher(channel).find() && !byArtist);
            Kind kind;
            if (!sameTitle || suspicious) kind = Kind.OTHER_VERSION;
            else if (!all || !byArtist || (FEAT.matcher(t.title).find() && !FEAT.matcher(title).find()))
                kind = Kind.CHECK_ARTISTS;
            else kind = Kind.ALIGNED;
            int score = kind.ordinal()*10 + (byArtist ? 0 : 3) + (all ? 0 : 2) + (t.durationSeconds > 0 ? 0 : 1);
            matches.add(new RecordingMatch(t,kind,score));
        }
        // Stable ties preserve the provider's order. Every addition still needs a chosen playlist.
        matches.sort(Comparator.comparingInt(match -> match.rank));
        return Collections.unmodifiableList(new ArrayList<>(matches.subList(0,Math.min(matches.size(),6))));
    }
}
