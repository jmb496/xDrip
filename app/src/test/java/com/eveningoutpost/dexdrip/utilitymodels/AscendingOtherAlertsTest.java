package com.eveningoutpost.dexdrip.utilitymodels;

import static com.google.common.truth.Truth.assertWithMessage;

import android.content.Context;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserNotification;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.RuntimeEnvironment;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * FORK FEATURE tests: ascending volume for the missed reading and falling fast alerts.
 * See docs/fork/FORK-CHANGES.md.
 */
public class AscendingOtherAlertsTest extends RobolectricTestWithConfig {

    private static final String MISSED = AscendingOtherAlerts.MISSED;
    private static final String FALLING = AscendingOtherAlerts.FALLING;
    private static final float STOCK = 0.85f;
    private static final float EPS = 0.001f;

    private Context context() {
        return RuntimeEnvironment.application;
    }

    @Before
    public void clean() {
        reset();
    }

    @After
    public void cleanUp() {
        reset();
    }

    private void reset() {
        for (String key : new String[]{
                AscendingOtherAlerts.prefKey(MISSED), AscendingOtherAlerts.prefKey(FALLING),
                "bg_missed_alerts_enable_alerts_reraise", "bg_missed_alerts_reraise_sec",
                "bg_missed_alerts_snooze", "other_alerts_snooze", "delay_ascending_3min",
                "ascending_volume_to_medium", "falling_alert", "alerts_disabled_until"}) {
            Pref.removeItem(key);
        }
        AscendingOtherAlerts.endEpisode(MISSED);
        AscendingOtherAlerts.endEpisode(FALLING);
        UserNotification.DeleteNotificationByType(FALLING);
        UserNotification.DeleteNotificationByType(MISSED);
    }

    private void enableMissedWithReraise(String seconds) {
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        Pref.setBoolean("bg_missed_alerts_enable_alerts_reraise", true);
        Pref.setString("bg_missed_alerts_reraise_sec", seconds);
    }

    /** Pretend the current episode began this many minutes ago. */
    private void episodeStartedMinutesAgo(String type, int minutes) {
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + type, JoH.tsl() - minutes * Constants.MINUTE_IN_MS - 1000);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + type, JoH.tsl());
    }

    // ---- The ramp itself: identical to the glucose alerts' Ascending profile ----

    @Test
    public void rampWithDelayVibratesTwoMinutesThenReachesFullVolumeAtFive() {
        final float[] expected = {0f, 0f, 0f, 1f / 3, 2f / 3, 1f, 1f, 1f};
        for (int minute = 0; minute < expected.length; minute++) {
            assertWithMessage("volume at minute " + minute + " with the 3 minute delay")
                    .that(AscendingOtherAlerts.volumeFrac(minute, true, false))
                    .isWithin(EPS).of(expected[minute]);
        }
    }

    @Test
    public void rampWithoutDelayStartsAtAThirdAndReachesFullVolumeAtFour() {
        final float[] expected = {0.3333f, 0.5f, 0.6667f, 0.8334f, 1f, 1f};
        for (int minute = 0; minute < expected.length; minute++) {
            assertWithMessage("volume at minute " + minute + " without the delay")
                    .that(AscendingOtherAlerts.volumeFrac(minute, false, false))
                    .isWithin(EPS).of(expected[minute]);
        }
    }

    @Test
    public void rampStopsAtMediumWhenAscendToMediumIsOn() {
        assertWithMessage("volume at minute 10, ascend to medium")
                .that(AscendingOtherAlerts.volumeFrac(10, true, true)).isWithin(EPS).of(0.7f);
        assertWithMessage("volume at minute 3, ascend to medium")
                .that(AscendingOtherAlerts.volumeFrac(3, true, true)).isWithin(EPS).of(1f / 3);
    }

    /**
     * Canary: the fork copies the glucose alerts' formula. If upstream ever changes it, this fails so
     * the copy in AscendingOtherAlerts.volumeFrac is updated to match.
     */
    @Test
    public void glucoseAlertFormulaUpstreamIsUnchanged() throws Exception {
        File source = new File("src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java");
        if (!source.exists()) source = new File("app/" + source.getPath());
        final String text = new String(Files.readAllBytes(source.toPath()), StandardCharsets.UTF_8);
        final String[] lines = {
                "float volumeFrac = (float) (minsFromStartPlaying - MAX_VIBRATING_MINUTES) / (MAX_ASCENDING_MINUTES - MAX_VIBRATING_MINUTES);",
                "volumeFrac = (minsFromStartPlaying * NODELAY_ASCENDING_SLOPE + NODELAY_ASCENDING_INTERCEPT);",
                "volumeFrac = Math.min(volumeFrac, (float) 0.7); // Clamp the ascending volume at the medium level.",
                "final static int MAX_VIBRATING_MINUTES = 2;",
                "final static int MAX_ASCENDING_MINUTES = 5;",
                "final static float NODELAY_ASCENDING_INTERCEPT = 0.3333f;",
                "final static float NODELAY_ASCENDING_SLOPE = 0.166675f;",
        };
        for (String line : lines) {
            assertWithMessage("upstream AlertPlayer still contains: " + line).that(text.contains(line)).isTrue();
        }
    }

    // ---- Off by default: stock behaviour untouched ----

    @Test
    public void switchedOffChangesNothing() {
        Pref.setBoolean("bg_missed_alerts_enable_alerts_reraise", true);
        Pref.setString("bg_missed_alerts_reraise_sec", "60");
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("missed reading volume with the switch off")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isEqualTo(STOCK);
        assertWithMessage("falling fast re-raise with the switch off")
                .that(AscendingOtherAlerts.fallingReraiseSec(context(), 21474)).isEqualTo(21474L);
        assertWithMessage("extra wake-up with the switch off")
                .that(AscendingOtherAlerts.nextWakeTime(context(), JoH.tsl())).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    public void otherAlertTypesAreNeverTouched() {
        Pref.setBoolean(AscendingOtherAlerts.prefKey("bg_unclear_readings_alert"), true);
        assertWithMessage("unclear readings alert volume")
                .that(AscendingOtherAlerts.adjustVolume(context(), "bg_unclear_readings_alert", STOCK)).isEqualTo(STOCK);
        assertWithMessage("persistent high alert volume")
                .that(AscendingOtherAlerts.adjustVolume(context(), "persistent_high_alert", STOCK)).isEqualTo(STOCK);
    }

    // ---- Missed reading ----

    @Test
    public void missedReadingWithoutReraiseKeepsStockVolume() {
        // Without "re-raise" it repeats only every 20 minutes: too slow to ramp, so it must stay loud.
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("missed reading volume when it only repeats every 20 minutes")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isEqualTo(STOCK);
    }

    @Test
    public void missedReadingWithSlowReraiseKeepsStockVolume() {
        enableMissedWithReraise("121");
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("missed reading volume when it repeats every 121 seconds")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isEqualTo(STOCK);
    }

    @Test
    public void missedReadingRampsFromVibrateOnlyToFullVolume() {
        enableMissedWithReraise("60");
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding, delay on")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(0f);

        episodeStartedMinutesAgo(MISSED, 4);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("minute 4")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(2f / 3);

        episodeStartedMinutesAgo(MISSED, 9);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("minute 9")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(1f);
    }

    @Test
    public void missedReadingFollowsTheNoDelaySetting() {
        enableMissedWithReraise("60");
        Pref.setBoolean("delay_ascending_3min", false);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding, delay off")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(0.3333f);
    }

    @Test
    public void endedEpisodeStartsQuietAgain() {
        enableMissedWithReraise("60");
        episodeStartedMinutesAgo(MISSED, 8);
        AscendingOtherAlerts.endEpisode(MISSED);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding after the episode ended")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(0f);
    }

    @Test
    public void staleEpisodeStartsQuietAgain() {
        enableMissedWithReraise("60");
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + MISSED, JoH.tsl() - 3 * Constants.HOUR_IN_MS);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + MISSED, JoH.tsl() - 2 * Constants.HOUR_IN_MS);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding after two idle hours")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(0f);
    }

    @Test
    public void slowDelayedRepeatsStillGetLouder() {
        // Android may delay a wake-up by several minutes in Doze. The ramp is based on elapsed
        // time, so a delayed repeat is louder, never quieter.
        enableMissedWithReraise("60");
        episodeStartedMinutesAgo(MISSED, 0);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + MISSED, JoH.tsl() - 9 * Constants.MINUTE_IN_MS);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + MISSED, JoH.tsl() - 9 * Constants.MINUTE_IN_MS);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("sounding 9 minutes after the previous one")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(1f);
    }

    // ---- Falling fast ----

    @Test
    public void fallingFastRepeatsEveryMinuteOnlyWhenSwitchedOn() {
        Pref.setBoolean("falling_alert", true);
        Notifications.DropAlert(context(), true);
        assertWithMessage("stock falling fast alert is not re-raised for hours")
                .that(dueInSeconds(FALLING)).isGreaterThan(3600L);

        Notifications.DropAlert(context(), false);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(context(), true);
        assertWithMessage("ascending falling fast alert is re-raised after a minute")
                .that(dueInSeconds(FALLING)).isIn(com.google.common.collect.Range.closed(55L, 61L));
        assertWithMessage("alert timer wakes for the replay")
                .that(AscendingOtherAlerts.nextWakeTime(context(), JoH.tsl()) - JoH.tsl())
                .isAtMost(61 * Constants.SECOND_IN_MS);
    }

    @Test
    public void fallingFastStopsRepeatingWhenDropEnds() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(context(), true);
        Notifications.DropAlert(context(), false);
        assertWithMessage("alert record after the drop ended")
                .that(UserNotification.GetNotificationByType(FALLING)).isNull();
        assertWithMessage("extra wake-up after the drop ended")
                .that(AscendingOtherAlerts.nextWakeTime(context(), JoH.tsl())).isEqualTo(Long.MAX_VALUE);
        assertWithMessage("falling fast episode is kept after the drop ended, so a renewed drop is not quiet again")
                .that(PersistentStore.getLong(AscendingOtherAlerts.STORE_START + FALLING)).isNotEqualTo(0L);
    }

    @Test
    public void dismissedFallingFastStopsRepeatingUntilTheDropEnds() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(context(), true);
        AscendingOtherAlerts.onDismissed(FALLING);
        assertWithMessage("dismissed falling fast alert is not re-raised for hours")
                .that(dueInSeconds(FALLING)).isGreaterThan(3600L);
        assertWithMessage("no extra wake-up once dismissed")
                .that(AscendingOtherAlerts.nextWakeTime(context(), JoH.tsl())).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    public void noReplayTimerWhileAllAlertsAreSnoozed() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(context(), true);
        Pref.setLong("alerts_disabled_until", JoH.tsl() + Constants.HOUR_IN_MS);
        assertWithMessage("extra wake-up while all alerts are snoozed")
                .that(AscendingOtherAlerts.nextWakeTime(context(), JoH.tsl())).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    public void missedReadingWithShortSnoozeButNoReraiseKeepsStockVolume() {
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        Pref.setString("bg_missed_alerts_snooze", "2");
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("missed reading volume with a 2 minute snooze but re-raise off")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isEqualTo(STOCK);
    }

    @Test
    public void mutedStreamStaysMuted() {
        enableMissedWithReraise("60");
        episodeStartedMinutesAgo(MISSED, 9);
        assertWithMessage("volume when the stock volume is 0 (stream muted)")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, 0f)).isEqualTo(0f);
    }

    @Test
    public void replayOneMinuteAfterStartCountsAsMinuteOne() {
        enableMissedWithReraise("60");
        Pref.setBoolean("delay_ascending_3min", false);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + MISSED, JoH.tsl() - 59_900);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + MISSED, JoH.tsl() - 59_900);
        assertWithMessage("volume at 59.9 s, no delay")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK)).isWithin(EPS).of(0.5f);
    }

    @Test
    public void fallingFastNeverInterruptsAGlucoseAlarm() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        episodeStartedMinutesAgo(FALLING, 9);
        AlertPlayer.activeTag = "low_glucose_level";
        try {
            assertWithMessage("falling fast volume while a low alarm holds the speaker")
                    .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK)).isEqualTo(0f);
        } finally {
            AlertPlayer.activeTag = "";
        }
        assertWithMessage("falling fast volume once the low alarm is quiet")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK)).isWithin(EPS).of(1f);
    }

    @Test
    public void overdueReplayDoesNotSpin() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(context(), true);
        // Pretend the replay became due 5 minutes ago but no wake-up re-raised it.
        final long now = JoH.tsl() + 6 * Constants.MINUTE_IN_MS;
        assertWithMessage("next wake-up when the replay is overdue")
                .that(AscendingOtherAlerts.nextWakeTime(context(), now) - now)
                .isEqualTo(AscendingOtherAlerts.FALLING_REPEAT_SEC * Constants.SECOND_IN_MS);
    }

    private long dueInSeconds(String type) {
        final UserNotification n = UserNotification.GetNotificationByType(type);
        assertWithMessage("alert record for " + type).that(n).isNotNull();
        return ((long) n.timestamp - JoH.tsl()) / 1000;
    }
}
