// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.service.notification.NotificationListenerService;

/**
 * Android requires an enabled listener component for a third-party media session query.
 * There are deliberately no notification callbacks, history, observers or background searches.
 * The manifest asks for no notification types on Android versions that support filtering.
 */
public final class RadioPlayerAccess extends NotificationListenerService { }
