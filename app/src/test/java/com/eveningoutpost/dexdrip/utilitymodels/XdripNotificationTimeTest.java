package com.eveningoutpost.dexdrip.utilitymodels;

import static com.google.common.truth.Truth.assertWithMessage;

import android.app.Notification;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;

import org.junit.Test;
import org.robolectric.RuntimeEnvironment;

/**
 * FORK GUARD (story 3.1, BMAD review of fork-2026.12.05): the ongoing notification shows how long ago the
 * last reading arrived. {@code Notifications.createOngoingNotification} sets the reading's time with
 * {@code setWhen} / {@code setShowWhen(true)} and then hands the builder to {@link XdripNotification#build}.
 * Upstream once overwrote both there ({@code setWhen(0)}, {@code setShowWhen(false)}, discussion #4880,
 * fixed in #4884). This test fails if a later upstream sync brings that back.
 */
public class XdripNotificationTimeTest extends RobolectricTestWithConfig {

    private static final long READING_TIME = 1_765_000_000_000L;

    @Test
    public void buildKeepsTheReadingTimeTheCallerSet() {
        final Notification n = XdripNotification.build(ongoingBuilder());
        assertWithMessage("notification time (the reading's time)").that(n.when).isEqualTo(READING_TIME);
    }

    @Test
    public void buildKeepsTheTimeVisible() {
        final Notification n = XdripNotification.build(ongoingBuilder());
        assertWithMessage("show-time flag, which makes Android display the reading's age")
                .that(n.extras.getBoolean(Notification.EXTRA_SHOW_WHEN)).isTrue();
    }

    /** Built the way the non-compact ongoing notification is: reading time set and shown. */
    private static Notification.Builder ongoingBuilder() {
        return new Notification.Builder(RuntimeEnvironment.application)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("120")
                .setWhen(READING_TIME)
                .setShowWhen(true);
    }
}
