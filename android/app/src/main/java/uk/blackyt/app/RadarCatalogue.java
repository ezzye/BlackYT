// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import uk.blackyt.app.RadarStore.Show;
import uk.blackyt.app.RadarStore.Station;

/** Entry points for station-owned players. Examples are dated editorial picks, never a live feed. */
final class RadarCatalogue {
    private static final String RINSE = "https://www.rinse.fm/shows/interplanetary-criminal";
    private static final String RUBY = "https://www.nts.live/shows/ruby-savage";
    private static final String GILLES = "https://www.worldwidefm.net/hosts/gilles-peterson";
    private static final String GARAGE = "https://www.nts.live/shows/uk-garage-evolutions";
    static final String UNSIGNED = "Unsigned Radio";
    private RadarCatalogue() {}

    static List<Station> starters() {
        return new ArrayList<>(Arrays.asList(
                new Station("rinse", "Rinse FM", "https://www.rinse.fm/channels/uk",
                        "UK garage · 2-step · Underground dance", "",
                        Collections.singletonList(new Show("interplanetary", "Interplanetary Criminal", RINSE, ""))),
                new Station("nts", "NTS", "https://www.nts.live/",
                        "Soul · Lovers rock · Disco", "",
                        Collections.singletonList(new Show("ruby", "Radiant Life with Ruby Savage", RUBY, ""))),
                new Station("worldwide", "Worldwide FM", "https://www.worldwidefm.net/",
                        "Jazz · Soul · Guest sessions", "",
                        Collections.singletonList(new Show("gilles", "Gilles Peterson", GILLES, ""))),
                new Station("unsigned", UNSIGNED, "https://streamit2.me/",
                        "Original music from independent artists", "", Collections.emptyList())
        ));
    }

    /** Public schedules where the station publishes its own web listing. Match by site, not user label. */
    static String schedulePage(String live) {
        switch (RadarLinks.key(live)) {
            case "https://www.nts.live/": return "https://www.nts.live/schedule";
            case "https://www.rinse.fm/channels/uk": return "https://www.rinse.fm/schedule";
            case "https://www.worldwidefm.net/": return "https://www.worldwidefm.net/schedule";
            default: return "";
        }
    }

    static Station miSoul() {
        return new Station("misoul", "Mi-Soul Radio", "https://mi-soul.com/",
                "Soul · R&B", "https://mi-soul.com/playlist/", Collections.emptyList());
    }

    static Show garage() { return new Show("garage", "UK Garage Evolutions", GARAGE, ""); }

    static final class Episode {
        final String date, url;
        final String[][] selections;
        Episode(String date, String url, String[]... selections) {
            this.date = date;
            this.url = RadarLinks.url(url);
            this.selections = selections;
        }
    }

    static Episode example(Show show) {
        switch (RadarLinks.key(show.page)) {
            case RINSE:
                return new Episode("13 Nov 2026",
                        "https://www.rinse.fm/episodes/interplanetary-criminal-13-11-2026-1900");
            case RUBY:
                return new Episode("13 Sep 2026", RUBY + "/episodes/ruby-savage-13th-september-2026",
                        new String[]{"Nina Simone", "Come Ye"},
                        new String[]{"The Carmets", "Silver Moon Beach"},
                        new String[]{"Sandra Cross", "I Lived For You"});
            case GILLES:
                return new Episode("26 Nov 2026", "https://www.worldwidefm.net/episode/gilles-peterson-26-11-2026",
                        new String[]{"Stevie Wonder", "I’m Into Livin’"},
                        new String[]{"Gunther Fischer Quintet", "Japanische Nägel"},
                        new String[]{"Viva Brasil", "Skindo-Le-Le"});
            case GARAGE:
                return new Episode("25 Jul 2021", GARAGE + "/episodes/time-is-ripe-jeremy-sylvester-25th-july",
                        new String[]{"M.J. Cole", "Flava Fever"},
                        new String[]{"Kristine Blond", "Love Shy (Club Asylum Radio Mix)"});
            default: return null;
        }
    }
}
