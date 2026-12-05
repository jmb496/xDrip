package com.eveningoutpost.dexdrip.services;

import static com.google.common.truth.Truth.assertWithMessage;

import android.content.Intent;
import android.preference.PreferenceManager;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserNotification;
import com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer;
import com.eveningoutpost.dexdrip.utilitymodels.AscendingOtherAlerts;
import com.eveningoutpost.dexdrip.utilitymodels.Constants;
import com.eveningoutpost.dexdrip.utilitymodels.Notifications;
import com.eveningoutpost.dexdrip.utilitymodels.PersistentStore;
import com.eveningoutpost.dexdrip.utilitymodels.Pref;

import org.junit.After;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;

/**
 * FORK FEATURE: swiping away a ramping falling fast alert, through the real dismiss service,
 * stops its replays until the drop ends and restarts its ramp; swiping away a ramping missed
 * reading alert keeps the stock snooze and restarts its ramp. With the switch off the stock path
 * is unchanged.
 */
public class SnoozeOnDismissAscendingTest extends RobolectricTestWithConfig {

    private static final String FALLING = AscendingOtherAlerts.FALLING;
    private static final String MISSED = AscendingOtherAlerts.MISSED;
    private static final String MISSED_RERAISE = "bg_missed_alerts_enable_alerts_reraise";
    private static final float STOCK = 0.85f;

    @After
    public void cleanUp() {
        Pref.removeItem(AscendingOtherAlerts.prefKey(FALLING));
        Pref.removeItem(AscendingOtherAlerts.prefKey(MISSED));
        Pref.removeItem("falling_alert");
        Pref.removeItem(MISSED_RERAISE);
        Pref.removeItem("bg_missed_alerts_reraise_sec");
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.application).edit().remove(MISSED_RERAISE).commit();
        UserNotification.DeleteNotificationByType(FALLING);
        UserNotification.DeleteNotificationByType(MISSED);
        AscendingOtherAlerts.endEpisode(FALLING);
        AscendingOtherAlerts.endEpisode(MISSED);
        // Set by playFile when DropAlert sounds; Robolectric never runs the completion callback that clears it.
        AlertPlayer.activeTag = "";
    }

    private void swipe(long shownForMs) {
        swipe(FALLING, shownForMs);
    }

    private void swipe(String type, long shownForMs) {
        final Intent intent = new Intent();
        intent.putExtra("alertType", type);
        intent.putExtra("raisedTimeStamp", JoH.tsl() - shownForMs);
        final SnoozeOnNotificationDismissService service = Robolectric.setupService(SnoozeOnNotificationDismissService.class);
        service.onHandleIntent(intent);
    }

    private long dueInSeconds() {
        final UserNotification n = UserNotification.GetNotificationByType(FALLING);
        assertWithMessage("falling fast alert record").that(n).isNotNull();
        return ((long) n.timestamp - JoH.tsl()) / 1000;
    }

    @Test
    public void swipeStopsReplaysAndRestartsTheRamp() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        assertWithMessage("replay due before the swipe").that(dueInSeconds()).isAtMost(61L);
        episodeStartedMinutesAgo(FALLING, 8); // the ramp is at full volume when the owner swipes

        swipe(10_000);

        assertWithMessage("replay due after the swipe").that(dueInSeconds()).isGreaterThan(3600L);

        // The drop ends and a new one starts: the alert sounds again, and its ramp starts over.
        Notifications.DropAlert(RuntimeEnvironment.application, false);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        assertWithMessage("replay due during a new drop").that(dueInSeconds()).isAtMost(61L);
        AlertPlayer.activeTag = ""; // left by the stock player; the next check is about the ramp only
        assertWithMessage("falling fast volume for the new drop, delay on")
                .that(AscendingOtherAlerts.adjustVolume(RuntimeEnvironment.application, FALLING, STOCK, true)).isEqualTo(0f);
    }

    /**
     * Upstream's 2 s guard reaches the fork as {@code accepted}: a swipe within 2 s of the alert
     * appearing is ignored, so a ramping falling fast alert keeps repeating and keeps its ramp.
     */
    @Test
    public void swipeWithinTwoSecondsIsIgnored() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        episodeStartedMinutesAgo(FALLING, 5);
        final long start = PersistentStore.getLong(AscendingOtherAlerts.STORE_START + FALLING);

        swipe(1_000);

        assertWithMessage("replay due after a swipe within 2 s").that(dueInSeconds()).isAtMost(61L);
        assertWithMessage("falling fast episode after a swipe within 2 s")
                .that(PersistentStore.getLong(AscendingOtherAlerts.STORE_START + FALLING)).isEqualTo(start);
    }

    /** A swipe of another alert type that reaches the fork's line leaves falling fast alone. */
    @Test
    public void swipeOfAnotherAlertLeavesFallingFastAlone() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        episodeStartedMinutesAgo(FALLING, 5);
        final long start = PersistentStore.getLong(AscendingOtherAlerts.STORE_START + FALLING);

        swipe("bg_rise_alert", 10_000);

        assertWithMessage("falling fast replay due after a rising fast swipe").that(dueInSeconds()).isAtMost(61L);
        assertWithMessage("falling fast episode after a rising fast swipe")
                .that(PersistentStore.getLong(AscendingOtherAlerts.STORE_START + FALLING)).isEqualTo(start);
    }

    /** F7 / E02-REQ-07: swiping a ramping missed reading alert keeps the stock snooze and ends the episode. */
    @Test
    public void missedReadingSwipeKeepsTheStockSnoozeAndRestartsTheRamp() {
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        Pref.setBoolean(MISSED_RERAISE, true);
        Pref.setString("bg_missed_alerts_reraise_sec", "60");
        // The dismiss service reads re-raise from the current app's own preferences, not Pref's cache.
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.application).edit().putBoolean(MISSED_RERAISE, true).commit();
        UserNotification.create("missed reading", MISSED, JoH.tsl() + 60_000);
        episodeStartedMinutesAgo(MISSED, 8);

        swipe(MISSED, 10_000);

        final UserNotification snoozed = UserNotification.GetNotificationByType(MISSED);
        assertWithMessage("missed reading alert record after the swipe").that(snoozed).isNotNull();
        assertWithMessage("stock snooze after the swipe, in minutes")
                .that(((long) snoozed.timestamp - JoH.tsl()) / Constants.MINUTE_IN_MS).isAtLeast(15L);
        assertWithMessage("missed reading episode after the swipe")
                .that(PersistentStore.getLong(AscendingOtherAlerts.STORE_START + MISSED)).isEqualTo(0L);
    }

    private void episodeStartedMinutesAgo(String type, int minutes) {
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + type, JoH.tsl() - minutes * Constants.MINUTE_IN_MS - 1000);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + type, JoH.tsl());
    }

    @Test
    public void swipeWithSwitchOffKeepsStockBehaviour() {
        Pref.setBoolean("falling_alert", true);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        final long before = dueInSeconds();
        swipe(10_000);
        assertWithMessage("stock alert record untouched by the swipe").that(Math.abs(dueInSeconds() - before)).isAtMost(1L);
    }
}
