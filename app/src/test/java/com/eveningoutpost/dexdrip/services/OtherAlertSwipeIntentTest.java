package com.eveningoutpost.dexdrip.services;

import static com.google.common.truth.Truth.assertWithMessage;
import static org.robolectric.Shadows.shadowOf;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.preference.PreferenceManager;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserNotification;
import com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer;
import com.eveningoutpost.dexdrip.utilitymodels.AscendingOtherAlerts;
import com.eveningoutpost.dexdrip.utilitymodels.Notifications;
import com.eveningoutpost.dexdrip.utilitymodels.PersistentStore;
import com.eveningoutpost.dexdrip.utilitymodels.Pref;

import com.google.common.collect.Range;

import org.junit.After;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;

import java.util.HashSet;
import java.util.Set;

/**
 * FORK FEATURE (story 2.6, D14, E02-REQ-13): each other-alert notification carries its own swipe
 * (delete) intent while a fork "Ascending volume" switch is on. Upstream gives them all request code 0,
 * so they share one PendingIntent whose extras are the newest post's; with falling fast re-posting every
 * minute, swiping another alert used to reach the dismiss service as falling fast and stop its ramp.
 * <p>
 * Each test posts alerts through the real {@link Notifications} code, takes the posted notification's
 * own delete PendingIntent, and hands the intent it holds to the real dismiss service. The swipe happens
 * 10 s after the post (outside upstream's 2 s guard): the copy handed to the service has its raise time
 * moved back by 10 s. The outcome is checked first (what the owner hears), then the intent's own type and
 * raise time.
 */
public class OtherAlertSwipeIntentTest extends RobolectricTestWithConfig {

    private static final String FALLING = AscendingOtherAlerts.FALLING;
    private static final String MISSED = AscendingOtherAlerts.MISSED;
    private static final String PREDICT = "bg_predict_alert";
    private static final String MISSED_RERAISE = "bg_missed_alerts_enable_alerts_reraise";

    // Notification ids from Notifications (octal there): missed 010, fall 012, low predict 013.
    private static final int MISSED_ID = Notifications.missedAlertNotificationId;
    private static final int FALLING_ID = Notifications.failAlertNotificationId;
    private static final int PREDICT_ID = Notifications.lowPredictAlertNotificationId;

    // Every type posted through Notifications.OtherAlert; "BlueReader Alarm" comes from blueReader.java (RiseDropAlert).
    private static final String[] KNOWN_TYPES = {"bg_unclear_readings_alert", MISSED, "bg_rise_alert", FALLING,
            PREDICT, "persistent_high_alert", "ob1_session_restart", "BlueReader Alarm"};

    private final Context context = RuntimeEnvironment.application;

    @After
    public void cleanUp() {
        Pref.removeItem(AscendingOtherAlerts.prefKey(FALLING));
        Pref.removeItem(AscendingOtherAlerts.prefKey(MISSED));
        Pref.removeItem("falling_alert");
        Pref.removeItem(MISSED_RERAISE);
        Pref.removeItem("bg_missed_alerts_reraise_sec");
        PreferenceManager.getDefaultSharedPreferences(context).edit().remove(MISSED_RERAISE).commit();
        for (final String type : KNOWN_TYPES) UserNotification.DeleteNotificationByType(type);
        AscendingOtherAlerts.endEpisode(FALLING);
        AscendingOtherAlerts.endEpisode(MISSED);
        notificationManager().cancelAll();
        // Set by playFile when an alert sounds; Robolectric never runs the completion callback that clears it.
        AlertPlayer.activeTag = "";
    }

    // ---- setup helpers ----

    private void fallingSwitchOn() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
    }

    /** Missed reading re-raise every 60 s, in both stores (the dismiss service reads the app's own preferences). */
    private void missedReraiseOn() {
        Pref.setBoolean(MISSED_RERAISE, true);
        Pref.setString("bg_missed_alerts_reraise_sec", "60");
        PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean(MISSED_RERAISE, true).commit();
    }

    /** Posts an alert through the real Notifications code; returns the time window of the post. */
    private long[] post(Runnable poster) {
        final long before = JoH.tsl();
        poster.run();
        final long after = JoH.tsl();
        AlertPlayer.activeTag = ""; // left by the stock player; not part of these tests
        sleepPastMillisecond();
        return new long[]{before, after};
    }

    private void postMissed() {
        Notifications.bgMissedAlert(context);
    }

    private void postFalling() {
        Notifications.DropAlert(context, true);
    }

    private void postPredict() {
        Notifications.lowPredictAlert(context, true, "Low predicted");
    }

    /** So the next post's raise time is strictly later than this one's. */
    private static void sleepPastMillisecond() {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---- notification / intent helpers ----

    private NotificationManager notificationManager() {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private PendingIntent deleteIntentOf(int notificationId) {
        final Notification n = shadowOf(notificationManager()).getNotification(notificationId);
        assertWithMessage("notification " + notificationId + " posted").that(n).isNotNull();
        assertWithMessage("notification " + notificationId + " delete intent").that(n.deleteIntent).isNotNull();
        return n.deleteIntent;
    }

    private static Intent savedIntent(PendingIntent pi) {
        return shadowOf(pi).getSavedIntent();
    }

    private static int requestCode(PendingIntent pi) {
        return shadowOf(pi).getRequestCode();
    }

    /**
     * Hands the swiped notification's own delete intent to the real dismiss service, as if the owner swiped
     * it 10 s after it appeared (the service gets a copy with the raise time moved back 10 s). Returns the
     * swipe intent the notification holds, unmodified, for {@link #assertOwnIntent}.
     */
    private Intent swipeNotification(int notificationId) {
        final Intent saved = savedIntent(deleteIntentOf(notificationId));
        final Intent swiped = new Intent(saved);
        swiped.putExtra("raisedTimeStamp", saved.getLongExtra("raisedTimeStamp", 0) - 10_000); // swiped 10 s after it appeared
        final SnoozeOnNotificationDismissService service = Robolectric.setupService(SnoozeOnNotificationDismissService.class);
        service.onHandleIntent(swiped);
        return saved;
    }

    /** E02-REQ-13: the swipe intent the notification holds carries the swiped alert's own type and raise time. */
    private static void assertOwnIntent(String what, Intent saved, String expectedType, long[] postedWindow) {
        assertWithMessage(what + " swipe intent the notification holds: alert type")
                .that(saved.getStringExtra("alertType")).isEqualTo(expectedType);
        assertWithMessage(what + " swipe intent the notification holds: raise time (its own post)")
                .that(saved.getLongExtra("raisedTimeStamp", 0)).isIn(Range.closed(postedWindow[0], postedWindow[1]));
    }

    private static long dueInSeconds(String type) {
        final UserNotification n = UserNotification.GetNotificationByType(type);
        assertWithMessage(type + " alert record").that(n).isNotNull();
        return ((long) n.timestamp - JoH.tsl()) / 1000;
    }

    private static long fallingEpisodeStart() {
        return PersistentStore.getLong(AscendingOtherAlerts.STORE_START + FALLING);
    }

    // ---- matrix rows ----

    /** E02-REQ-13, INV-2: swiping missed reading while falling fast ramps leaves falling fast alone. */
    @Test
    public void missedReadingSwipeLeavesTheFallingFastRampAlone() {
        fallingSwitchOn();
        missedReraiseOn();
        final long[] missedPosted = post(this::postMissed);
        post(this::postFalling); // newest post
        final long start = fallingEpisodeStart();
        assertWithMessage("precondition: falling fast episode started").that(start).isNotEqualTo(0L);

        final Intent held = swipeNotification(MISSED_ID);

        assertWithMessage("falling fast replay due after a missed reading swipe").that(dueInSeconds(FALLING)).isAtMost(61L);
        assertWithMessage("falling fast episode after a missed reading swipe").that(fallingEpisodeStart()).isEqualTo(start);
        assertWithMessage("missed reading stock snooze after its swipe, in minutes")
                .that(dueInSeconds(MISSED) / 60).isAtLeast(15L);
        assertOwnIntent("missed reading", held, MISSED, missedPosted);
    }

    /** E02-REQ-13, INV-2: swiping a forecasted low while falling fast ramps leaves falling fast alone. */
    @Test
    public void forecastedLowSwipeLeavesTheFallingFastRampAlone() {
        fallingSwitchOn();
        final long[] predictPosted = post(this::postPredict);
        post(this::postFalling); // newest post
        final long start = fallingEpisodeStart();
        assertWithMessage("precondition: falling fast episode started").that(start).isNotEqualTo(0L);

        final Intent held = swipeNotification(PREDICT_ID);

        assertWithMessage("falling fast replay due after a forecasted low swipe").that(dueInSeconds(FALLING)).isAtMost(61L);
        assertWithMessage("falling fast episode after a forecasted low swipe").that(fallingEpisodeStart()).isEqualTo(start);
        assertOwnIntent("forecasted low", held, PREDICT, predictPosted);
    }

    /** E02-REQ-06, E02-REQ-13: swiping falling fast while missed reading re-posts stops falling fast only. */
    @Test
    public void fallingFastSwipeStopsFallingFastAndNotMissedReading() {
        fallingSwitchOn();
        missedReraiseOn();
        final long[] fallingPosted = post(this::postFalling);
        post(this::postMissed); // newest post

        final Intent held = swipeNotification(FALLING_ID);

        assertWithMessage("falling fast replay due after its swipe").that(dueInSeconds(FALLING)).isGreaterThan(3600L);
        assertWithMessage("missed reading due after a falling fast swipe (not snoozed)").that(dueInSeconds(MISSED)).isAtMost(61L);
        assertOwnIntent("falling fast", held, FALLING, fallingPosted);
    }

    /** E02-REQ-07: the missed reading switch alone also gives each alert its own swipe intent. */
    @Test
    public void missedReadingSwitchAloneGivesEachAlertItsOwnSwipeIntent() {
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        missedReraiseOn();
        final long[] missedPosted = post(this::postMissed);
        final long[] fallingPosted = post(this::postFalling);

        final PendingIntent missed = deleteIntentOf(MISSED_ID);
        final PendingIntent falling = deleteIntentOf(FALLING_ID);
        assertWithMessage("missed reading swipe request code").that(requestCode(missed)).isNotEqualTo(0);
        assertWithMessage("falling fast swipe request code").that(requestCode(falling)).isNotEqualTo(0);
        assertWithMessage("the two swipe request codes differ").that(requestCode(missed)).isNotEqualTo(requestCode(falling));
        assertWithMessage("missed reading swipe type").that(savedIntent(missed).getStringExtra("alertType")).isEqualTo(MISSED);
        assertWithMessage("missed reading swipe raise time").that(savedIntent(missed).getLongExtra("raisedTimeStamp", 0))
                .isIn(Range.closed(missedPosted[0], missedPosted[1]));
        assertWithMessage("falling fast swipe type").that(savedIntent(falling).getStringExtra("alertType")).isEqualTo(FALLING);
        assertWithMessage("falling fast swipe raise time").that(savedIntent(falling).getLongExtra("raisedTimeStamp", 0))
                .isIn(Range.closed(fallingPosted[0], fallingPosted[1]));
    }

    /** INV-1: with both switches off, every other alert uses upstream's shared swipe intent (request code 0). */
    @Test
    public void bothSwitchesOffKeepTheStockSharedSwipeIntent() {
        Pref.setBoolean("falling_alert", true);
        missedReraiseOn();
        post(this::postMissed);
        post(this::postFalling); // newest post

        final PendingIntent missed = deleteIntentOf(MISSED_ID);
        final PendingIntent falling = deleteIntentOf(FALLING_ID);
        assertWithMessage("missed reading swipe request code").that(requestCode(missed)).isEqualTo(0);
        assertWithMessage("falling fast swipe request code").that(requestCode(falling)).isEqualTo(0);
        // Stock: one shared PendingIntent, its extras replaced by the newest post.
        assertWithMessage("missed reading swipe type (shared, newest post)")
                .that(savedIntent(missed).getStringExtra("alertType")).isEqualTo(FALLING);
        for (final String type : KNOWN_TYPES) {
            assertWithMessage("request code for " + type + " with both switches off")
                    .that(AscendingOtherAlerts.deleteRequestCode(type)).isEqualTo(0);
        }
    }

    /** Each known other-alert type gets its own non-zero request code while a switch is on. */
    @Test
    public void knownTypesGetDistinctNonZeroCodes() {
        for (final String sw : new String[]{FALLING, MISSED}) {
            Pref.setBoolean(AscendingOtherAlerts.prefKey(sw), true);
            final Set<Integer> codes = new HashSet<>();
            for (final String type : KNOWN_TYPES) {
                final int code = AscendingOtherAlerts.deleteRequestCode(type);
                assertWithMessage("request code for " + type + " with the " + sw + " switch on").that(code).isNotEqualTo(0);
                codes.add(code);
            }
            assertWithMessage("distinct request codes with the " + sw + " switch on").that(codes).hasSize(KNOWN_TYPES.length);
            Pref.removeItem(AscendingOtherAlerts.prefKey(sw));
        }
    }
}
