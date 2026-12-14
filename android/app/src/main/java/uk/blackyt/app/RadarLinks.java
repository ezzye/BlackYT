// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.HttpUrl;

/** Web page addresses only. Parsing and previewing a share never opens or fetches it. */
final class RadarLinks {
    static final int MAX_URL = 2048;
    private static final Pattern WEB = Pattern.compile("(?i)\\bhttps?://[^\\s<>\"“”]+");
    private static final Pattern SONG = Pattern.compile(
            "(?is)^\\s*Check out [\"“](.+?)[\"”] by (.+?)\\s*$");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}\\p{Cf}\\\\]|(?i:%(?:0[0-9a-f]|1[0-9a-f]|7f))");
    private static final Pattern OFFSET = Pattern.compile("(?:\\d{1,3}:[0-5]\\d|\\d{1,2}:[0-5]\\d:[0-5]\\d)");
    private RadarLinks() {}

    static String url(String input) {
        String raw = input == null ? "" : input.trim();
        if (raw.isEmpty()) return "";
        if (!raw.contains("://")) raw = "https://" + raw;
        if (raw.length() > MAX_URL || CONTROL.matcher(raw).find()) throw badLink();
        try {
            URI uri = new URI(raw);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || uri.getRawAuthority().contains("%")
                    || !uri.getHost().contains(".") || uri.getHost().endsWith(".")
                    || uri.getPort() > 65535 || uri.getPort() == 0) throw badLink();
            HttpUrl parsed = HttpUrl.get(raw);
            if (!parsed.isHttps() || !uri.getHost().equalsIgnoreCase(parsed.host())
                    || parsed.toString().length() > MAX_URL) throw badLink();
            return parsed.toString();
        } catch (URISyntaxException | IllegalArgumentException e) {
            throw badLink();
        }
    }

    private static IllegalArgumentException badLink() {
        return new IllegalArgumentException("Enter an HTTPS web page without sign-in details.");
    }

    static String host(String url) {
        return HttpUrl.get(url).host().replaceFirst("^www\\.", "");
    }

    /** Compare equivalent pasted pages. Keep the original playable query and fragment on disk. */
    static String key(String url) {
        if (url.isEmpty()) return "";
        HttpUrl p = HttpUrl.get(url);
        HttpUrl.Builder match = p.newBuilder();
        for (String name : p.queryParameterNames()) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (lower.startsWith("utm_") || lower.equals("fbclid") || lower.equals("gclid"))
                match.removeAllQueryParameters(name);
        }
        String path = p.encodedPath();
        if (path.length() > 1 && path.endsWith("/")) match.encodedPath(path.substring(0, path.length() - 1));
        return match.build().toString();
    }

    /** A station may be shared through a BBC schedule, a legacy live page or today's player. */
    static String stationKey(String url) {
        if (url.isEmpty()) return "";
        BbcStation bbc = BbcStation.fromPage(url);
        return bbc == null ? key(url) : bbc.live;
    }

    /** A shared BBC series link may carry a partner query or use the brand alias. */
    static String showKey(String url) {
        HttpUrl p = HttpUrl.get(url);
        if (p.isHttps() && p.port() == 443 && host(url).equals("bbc.co.uk")
                && p.encodedPath().matches("/sounds/(?:brand|series)/[a-z0-9]{8,16}/?")) {
            return "bbc:" + p.pathSegments().get(2);
        }
        return key(url);
    }

    static String offset(String input) {
        String value = input == null ? "" : input.trim();
        if (!value.isEmpty() && !OFFSET.matcher(value).matches())
            throw new IllegalArgumentException("Use minutes and seconds (23:40) or hours too (1:23:40).");
        return value;
    }

    static boolean isUnsignedTrack(String url) {
        if (url.isEmpty()) return false;
        HttpUrl p = HttpUrl.get(url);
        return p.port() == 443 && host(url).equals("streamit2.me")
                && p.encodedPath().matches("/track/[^/]+/?");
    }

    static String spotify(String query) {
        return new HttpUrl.Builder().scheme("https").host("open.spotify.com")
                .addPathSegment("search").addPathSegment(query).build().toString();
    }

    static final class Share {
        final String url, artist, title;
        Share(String url, String artist, String title) {
            this.url = url; this.artist = artist; this.title = title;
        }
    }

    /** A selected tracklist line is a draft. Do not guess from free prose or multi-track text. */
    private static Share selectedSong(String text) {
        String line = text.trim();
        if (line.length() > 408 || line.contains("://") || line.contains("<") || line.contains(">")) return null;
        String[] parts = line.split("(?:\\h+[–—-]\\h+|\\h*\\r?\\n\\h*)", -1);
        if (parts.length != 2 || line.matches("(?is).*(?:javascript|data|file|intent|mailto):.*")) return null;
        for (String part : parts)
            if (part.trim().isEmpty() || part.length() > 200 || CONTROL.matcher(part).find()) return null;
        return new Share("", parts[0].trim(), parts[1].trim());
    }

    /** Called only after YtLink has had first refusal on an Android text share. */
    static Share share(String text) {
        if (text == null || text.length() > 16384) return null;
        Matcher matcher = WEB.matcher(text);
        if (!matcher.find()) return selectedSong(text);
        String before = text.substring(0, matcher.start());
        String candidate = matcher.group().replaceFirst("[.,!;]+$", "");
        if (candidate.endsWith(")") && !candidate.contains("("))
            candidate = candidate.substring(0, candidate.length() - 1);
        if (matcher.find()) return null;
        try {
            String url = url(candidate);
            String domain = host(url);
            if (domain.equals("youtube.com") || domain.endsWith(".youtube.com") || domain.equals("youtu.be"))
                return null;
            Matcher song = SONG.matcher(before);
            if (isUnsignedTrack(url) && song.matches()) {
                String title = song.group(1).trim(), artist = song.group(2).trim();
                if (title.length() <= 200 && artist.length() <= 200) return new Share(url, artist, title);
            }
            return new Share(url, "", "");
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }
}
