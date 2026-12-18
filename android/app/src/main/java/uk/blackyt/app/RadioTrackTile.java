// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** A momentary shortcut. Merely showing Quick Settings never reads a player or contacts a server. */
@androidx.media3.common.util.UnstableApi
public final class RadioTrackTile extends TileService {
    static final String ACTION = "uk.blackyt.app.FIND_RADIO_TRACK";

    static Intent open(Context context) {
        return new Intent(context, MainActivity.class).setAction(ACTION)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override public void onStartListening() {
        super.onStartListening();
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(Tile.STATE_INACTIVE);
            tile.updateTile();
        }
    }

    @Override public void onClick() {
        super.onClick();
        if (isLocked()) unlockAndRun(this::launch);
        else launch();
    }

    private void launch() {
        Intent intent = open(this);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        } else {
            launchBeforeAndroid14(intent);
        }
    }

    // API 26–33 only expose the Intent overload. This method is never used on Android 14+.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @SuppressWarnings("deprecation")
    private void launchBeforeAndroid14(Intent intent) {
        if (Build.VERSION.SDK_INT < 34) startActivityAndCollapse(intent);
    }
}
