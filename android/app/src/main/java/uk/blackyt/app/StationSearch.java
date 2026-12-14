// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import uk.blackyt.app.RadarStore.Station;
import uk.blackyt.app.RadarStore.Show;

/** Local search. Keep station order for a blank query, and promote exact matches. */
final class StationSearch {
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{Nd}]+");
    private static final Pattern NUMBER_WORDS = Pattern.compile("\\b(one|two|three|four|five|six)\\b");
    private static final String[] NUMBERS = {"one", "two", "three", "four", "five", "six"};
    private static final Map<String, String> BBC_TEXT = new LinkedHashMap<>();
    static {
        for (BbcStation b : BbcStation.ALL)
            BBC_TEXT.put(b.code, fold(b.name + " " + b.region.title + " " + b.code.replace('_',' ')));
    }

    private StationSearch() {}

    static String fold(String input) {
        String norm = Normalizer.normalize(input.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        String words = SEPARATORS.matcher(MARKS.matcher(norm).replaceAll("")).replaceAll(" ").trim();
        if (NUMBER_WORDS.matcher(words).find()) {
            for (int i=0; i<NUMBERS.length; i++)
                words = words.replaceAll("\\b"+NUMBERS[i]+"\\b", String.valueOf(i+1));
        }
        return words.replace("1 xtra", "1xtra").replace("1 extra", "1xtra");
    }

    static boolean matchesText(String text, String query) {
        return query.trim().isEmpty() || matches(fold(text),fold(query).split(" "));
    }

    private static boolean matches(String haystack, String[] terms) {
        for (String word : terms) if (!haystack.contains(word)) return false;
        return true;
    }

    static final class Match {
        final Station station;
        final Show show;
        final boolean exact;
        Match(Station station, Show show, boolean exact) {
            this.station = station;
            this.show = show;
            this.exact = exact;
        }
    }

    static List<Match> mine(List<Station> stations, String query) {
        String wanted = fold(query);
        String[] terms = wanted.split(" ");
        List<Match> rows = new ArrayList<>();
        for (Station s : stations) {
            if (wanted.isEmpty()) {
                rows.add(new Match(s, null, false));
                continue;
            }
            String station = fold(s.name + " " + s.note + " " + (s.live.isEmpty() ? "" : RadarLinks.host(s.live)));
            BbcStation bbc = BbcStation.fromPage(s.live);
            if (bbc != null) station += " " + BBC_TEXT.get(bbc.code);
            if (matches(station, terms)) {
                rows.add(new Match(s, null, fold(s.name).equals(wanted)));
            } else for (Show show : s.shows) {
                String label = fold(show.name);
                if (matches(station+" "+label+" "+fold(RadarLinks.host(show.page)),terms))
                    rows.add(new Match(s, show, label.equals(wanted)));
            }
        }
        rows.sort(Comparator.comparing(m -> !m.exact));
        return rows;
    }

    static List<BbcStation> bbc(String query, BbcStation.Region region) {
        String wanted = fold(query);
        String[] terms = wanted.split(" ");
        List<BbcStation> rows = new ArrayList<>();
        for (BbcStation b : BbcStation.ALL) {
            if (region != null && region != b.region) continue;
            if (matches(BBC_TEXT.get(b.code),terms)) rows.add(b);
        }
        if (!wanted.isEmpty()) rows.sort(Comparator.comparing(b -> !fold(b.name).endsWith(wanted)));
        return rows;
    }

    static Map<String,Station> byPage(List<Station> stations) {
        Map<String,Station> result = new LinkedHashMap<>();
        for (Station s : stations) if (!s.live.isEmpty()) result.put(RadarLinks.stationKey(s.live), s);
        return result;
    }
}
