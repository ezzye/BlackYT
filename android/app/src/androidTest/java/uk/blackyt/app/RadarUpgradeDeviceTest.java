// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.content.Context;
import android.os.Bundle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.TreeMap;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Read-only before/after probe. Works against rc5 too, without any reference to new app classes. */
@RunWith(AndroidJUnit4.class)
public final class RadarUpgradeDeviceTest {
    @Test public void existingLibraryFingerprint() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        StringBuilder result = new StringBuilder("\nBlackYT local data");
        for (String key : new String[]{"blackyt_playlists_v1", "blackyt_listening_store_default",
                "blackyt_preparation", "blackyt_ui", "blackyt_music_radar"}) {
            Map<String, ?> entries = new TreeMap<>(context.getSharedPreferences(key, Context.MODE_PRIVATE).getAll());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Map.Entry<String, ?> e : entries.entrySet()) {
                digest.update(e.getKey().getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
                digest.update(String.valueOf(e.getValue()).getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
            }
            result.append("\n").append(key).append(" ").append(entries.size()).append(" ");
            for (byte b : digest.digest()) result.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
        }
        Bundle evidence = new Bundle();
        evidence.putString("stream", result.append("\n").toString());
        InstrumentationRegistry.getInstrumentation().sendStatus(2, evidence);
    }
}
