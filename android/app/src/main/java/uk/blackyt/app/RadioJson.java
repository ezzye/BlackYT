// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.regex.Pattern;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/** One active metadata request per screen. Decode off the UI thread and drop stale callbacks. */
final class RadioJson {
    static final int MAX_BYTES = 1024 * 1024;
    private static final Pattern UNSAFE = Pattern.compile("[\\p{C}\\p{Zl}\\p{Zp}]");
    interface ResponseDecoder<T> { T decode(String json, okhttp3.Headers headers) throws JSONException; }
    interface Decoder<T> { T decode(String json) throws JSONException; }

    private static final class Network {
        static final OkHttpClient CLIENT = new OkHttpClient.Builder()
                .followRedirects(false).followSslRedirects(false)
                .connectTimeout(5,TimeUnit.SECONDS).readTimeout(8,TimeUnit.SECONDS)
                .callTimeout(12,TimeUnit.SECONDS).build();
    }
    private final Call.Factory calls;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Call active;

    RadioJson() { this(request -> Network.CLIENT.newCall(request)); }
    RadioJson(Call.Factory calls) { this.calls = calls; }

    void cancel() {
        if (active != null) { active.cancel(); active = null; }
    }

    <T> void get(HttpUrl url, Decoder<T> decoder, T missing, Consumer<T> listener) {
        getResponse(url, (json, headers) -> decoder.decode(json), missing, listener);
    }

    <T> void getResponse(HttpUrl url, ResponseDecoder<T> decoder, T missing, Consumer<T> listener) {
        if (!url.isHttps() || url.port() != 443 || !url.username().isEmpty() || !url.password().isEmpty()
                || !("rms.api.bbc.co.uk".equals(url.host()) || "www.bbc.co.uk".equals(url.host())
                || ("www.nts.live".equals(url.host()) && url.encodedPath().startsWith("/api/v2/shows/"))))
            throw new IllegalArgumentException("Expected a radio metadata address.");
        cancel();
        Request request = new Request.Builder().url(url).header("User-Agent","BlackbirdRadioClub/" + BuildConfig.VERSION_NAME)
                .header("Accept","application/json").build();
        active = calls.newCall(request);
        active.enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException error) { deliver(call,null); }
            @Override public void onResponse(Call call, Response response) {
                T result = null;
                try (Response r = response) {
                    ResponseBody body = r.body();
                    if (r.isSuccessful() && body != null && body.contentLength() <= MAX_BYTES
                            && !body.source().request(MAX_BYTES + 1L)) {
                        result = decoder.decode(body.string(), r.headers());
                    } else if (r.code() == 404) result = missing;
                } catch (IOException | JSONException | RuntimeException ignored) {
                    // A failed or changed feed must leave saved data and links available.
                }
                deliver(call,result);
            }
            private void deliver(Call call, T result) {
                main.post(() -> {
                    if (call != active || call.isCanceled()) return;
                    active = null;
                    listener.accept(result);
                });
            }
        });
    }

    static String text(JSONObject object, String key) {
        Object value = object == null ? null : object.opt(key);
        if (!(value instanceof String)) return "";
        String label = ((String)value).trim();
        return label.length() > 160 || UNSAFE.matcher(label).find() ? "" : label;
    }

    static Instant moment(JSONObject object, String key) {
        if (object == null || !object.has(key)) return null;
        try { return Instant.parse(object.optString(key,"")); }
        catch (DateTimeException invalid) { return null; }
    }
}
