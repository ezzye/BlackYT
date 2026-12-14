// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.HttpUrl;
import uk.blackyt.app.RadarStore.Station;

/** Public page identifiers checked against https://www.bbc.co.uk/sounds/stations on 14 Dec 2026.
 * This is an offline chooser, not a list of audio streams. Special services can be off air.
 */
final class BbcStation {
    enum Region {
        UK("UK-wide"), NATIONS("Nations"), LOCAL("Local");
        final String title;
        Region(String title) { this.title = title; }
    }
    static final String DIRECTORY = "https://www.bbc.co.uk/sounds/stations";
    private static final String ROOT = "https://www.bbc.co.uk/sounds/";
    private static final Pattern PAGE = Pattern.compile("/sounds/(?:play/live[:/]|schedules/)([a-z0-9_]+)/?");
    private static final Pattern DATED = Pattern.compile("/sounds/schedules/([a-z0-9_]+)/([0-9]{4}-[0-9]{2}-[0-9]{2})/?");
    private static final Map<String, BbcStation> BY_CODE = new LinkedHashMap<>();
    static final List<BbcStation> ALL;
    final String code, name, live, schedule;
    final Region region;

    private BbcStation(String code, String name, Region region) {
        this.code = code;
        this.name = name;
        this.region = region;
        live = ROOT + "play/live/" + code;
        schedule = ROOT + "schedules/" + code;
    }

    Station station() {
        return new Station(null, name, live, "BBC Sounds · " + region.title, "", Collections.emptyList());
    }

    static BbcStation fromPage(String link) {
        if (link == null || link.isEmpty()) return null;
        HttpUrl u = HttpUrl.parse(link);
        if (u == null || !u.isHttps() || u.port() != 443 || !u.username().isEmpty() || !u.password().isEmpty()
                || !(u.host().equals("www.bbc.co.uk") || u.host().equals("bbc.co.uk"))) return null;
        Matcher m = PAGE.matcher(u.encodedPath());
        if (m.matches()) return BY_CODE.get(m.group(1));
        Matcher dated = DATED.matcher(u.encodedPath());
        return dated.matches() && parseDate(dated.group(2)) != null ? BY_CODE.get(dated.group(1)) : null;
    }

    static LocalDate pageDate(String link) {
        if (fromPage(link) == null) return null;
        Matcher dated = DATED.matcher(HttpUrl.get(link).encodedPath());
        return dated.matches() ? parseDate(dated.group(2)) : null;
    }

    private static LocalDate parseDate(String value) {
        try { return LocalDate.parse(value); }
        catch (DateTimeException invalid) { return null; }
    }

    private static void add(String code, String name, Region region) {
        BY_CODE.put(code, new BbcStation(code, name, region));
    }

    static {
        add("bbc_radio_one", "BBC Radio 1", Region.UK);
        add("bbc_radio_one_anthems", "BBC Radio 1 Anthems", Region.UK);
        add("bbc_radio_one_dance", "BBC Radio 1 Dance", Region.UK);
        add("bbc_1xtra", "BBC Radio 1Xtra", Region.UK);
        add("bbc_radio_two", "BBC Radio 2", Region.UK);
        add("bbc_radio_three", "BBC Radio 3", Region.UK);
        add("bbc_radio_three_unwind", "BBC Radio 3 Unwind", Region.UK);
        add("bbc_radio_fourfm", "BBC Radio 4", Region.UK);
        add("bbc_radio_four_extra", "BBC Radio 4 Extra", Region.UK);
        add("bbc_radio_five_live", "BBC Radio 5 Live", Region.UK);
        add("bbc_radio_five_live_sports_extra", "BBC Radio 5 Sports Extra", Region.UK);
        add("bbc_radio_five_sports_extra_2", "BBC Radio 5 Sports Extra 2", Region.UK);
        add("bbc_radio_five_sports_extra_3", "BBC Radio 5 Sports Extra 3", Region.UK);
        add("bbc_6music", "BBC Radio 6 Music", Region.UK);
        add("bbc_radio_six_indie_forever", "BBC Radio 6 Indie Forever", Region.UK);
        add("bbc_asian_network", "BBC Asian Network", Region.UK);
        add("bbc_world_service", "BBC World Service", Region.UK);
        add("bbc_sounds_news", "BBC Live News", Region.UK);
        add("bbc_radio_scotland_fm", "BBC Radio Scotland", Region.NATIONS);
        add("bbc_radio_scotland_mw", "BBC Radio Scotland Extra", Region.NATIONS);
        add("bbc_radio_orkney", "BBC Radio Orkney", Region.NATIONS);
        add("bbc_radio_shetland", "BBC Radio Shetland", Region.NATIONS);
        add("bbc_radio_nan_gaidheal", "BBC Radio nan Gàidheal", Region.NATIONS);
        add("bbc_radio_ulster", "BBC Radio Ulster", Region.NATIONS);
        add("bbc_radio_foyle", "BBC Radio Foyle", Region.NATIONS);
        add("bbc_radio_wales_fm", "BBC Radio Wales", Region.NATIONS);
        add("bbc_radio_wales_am", "BBC Radio Wales Extra", Region.NATIONS);
        add("bbc_radio_cymru", "BBC Radio Cymru", Region.NATIONS);
        add("bbc_radio_cymru_2", "BBC Radio Cymru 2", Region.NATIONS);
        add("cbeebies_radio", "CBeebies Radio", Region.UK);
        add("bbc_radio_berkshire", "BBC Radio Berkshire", Region.LOCAL);
        add("bbc_radio_bristol", "BBC Radio Bristol", Region.LOCAL);
        add("bbc_radio_cambridge", "BBC Radio Cambridgeshire", Region.LOCAL);
        add("bbc_radio_cornwall", "BBC Radio Cornwall", Region.LOCAL);
        add("bbc_radio_coventry_warwickshire", "BBC CWR", Region.LOCAL);
        add("bbc_radio_cumbria", "BBC Radio Cumbria", Region.LOCAL);
        add("bbc_radio_derby", "BBC Radio Derby", Region.LOCAL);
        add("bbc_radio_devon", "BBC Radio Devon", Region.LOCAL);
        add("bbc_radio_essex", "BBC Essex", Region.LOCAL);
        add("bbc_radio_gloucestershire", "BBC Radio Gloucestershire", Region.LOCAL);
        add("bbc_radio_guernsey", "BBC Radio Guernsey", Region.LOCAL);
        add("bbc_radio_hereford_worcester", "BBC Hereford & Worcester", Region.LOCAL);
        add("bbc_radio_humberside", "BBC Radio Humberside", Region.LOCAL);
        add("bbc_radio_jersey", "BBC Radio Jersey", Region.LOCAL);
        add("bbc_radio_kent", "BBC Radio Kent", Region.LOCAL);
        add("bbc_radio_lancashire", "BBC Radio Lancashire", Region.LOCAL);
        add("bbc_radio_leeds", "BBC Radio Leeds", Region.LOCAL);
        add("bbc_radio_leicester", "BBC Radio Leicester", Region.LOCAL);
        add("bbc_radio_lincolnshire", "BBC Radio Lincolnshire", Region.LOCAL);
        add("bbc_london", "BBC Radio London", Region.LOCAL);
        add("bbc_radio_manchester", "BBC Radio Manchester", Region.LOCAL);
        add("bbc_radio_merseyside", "BBC Radio Merseyside", Region.LOCAL);
        add("bbc_radio_newcastle", "BBC Radio Newcastle", Region.LOCAL);
        add("bbc_radio_norfolk", "BBC Radio Norfolk", Region.LOCAL);
        add("bbc_radio_northampton", "BBC Radio Northampton", Region.LOCAL);
        add("bbc_radio_nottingham", "BBC Radio Nottingham", Region.LOCAL);
        add("bbc_radio_oxford", "BBC Radio Oxford", Region.LOCAL);
        add("bbc_radio_sheffield", "BBC Radio Sheffield", Region.LOCAL);
        add("bbc_radio_shropshire", "BBC Radio Shropshire", Region.LOCAL);
        add("bbc_radio_solent", "BBC Radio Solent", Region.LOCAL);
        add("bbc_radio_solent_west_dorset", "BBC Radio Solent Dorset", Region.LOCAL);
        add("bbc_radio_somerset_sound", "BBC Radio Somerset", Region.LOCAL);
        add("bbc_radio_stoke", "BBC Radio Stoke", Region.LOCAL);
        add("bbc_radio_suffolk", "BBC Radio Suffolk", Region.LOCAL);
        add("bbc_radio_surrey", "BBC Radio Surrey", Region.LOCAL);
        add("bbc_radio_sussex", "BBC Radio Sussex", Region.LOCAL);
        add("bbc_tees", "BBC Radio Tees", Region.LOCAL);
        add("bbc_three_counties_radio", "BBC Three Counties Radio", Region.LOCAL);
        add("bbc_radio_wiltshire", "BBC Radio Wiltshire", Region.LOCAL);
        add("bbc_wm", "BBC Radio WM", Region.LOCAL);
        add("bbc_radio_york", "BBC Radio York", Region.LOCAL);
        ALL = Collections.unmodifiableList(new ArrayList<>(BY_CODE.values()));
    }
}
