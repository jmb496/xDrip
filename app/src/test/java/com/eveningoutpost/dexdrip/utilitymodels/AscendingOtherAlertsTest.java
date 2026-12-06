package com.eveningoutpost.dexdrip.utilitymodels;

import static com.google.common.truth.Truth.assertWithMessage;

import android.content.Context;
import android.preference.PreferenceManager;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.ActiveBgAlert;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserNotification;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.RuntimeEnvironment;

import java.io.File;
import java.lang.reflect.Method;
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
                "ascending_volume_to_medium", "falling_alert", "alerts_disabled_until", "bg_alert_profile",
                AscendingShortDelay.PREF}) {
            Pref.removeItem(key);
        }
        // AlertPlayer reads the glucose profile from the current app's own preferences, not Pref's cache.
        PreferenceManager.getDefaultSharedPreferences(context()).edit().remove("bg_alert_profile").commit();
        AscendingOtherAlerts.endEpisode(MISSED);
        AscendingOtherAlerts.endEpisode(FALLING);
        UserNotification.DeleteNotificationByType(FALLING);
        UserNotification.DeleteNotificationByType(MISSED);
        ActiveBgAlert.ClearData();
        // Set by playFile when DropAlert sounds; Robolectric never runs the completion callback that clears it.
        AlertPlayer.activeTag = "";
    }

    private void enableFalling() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
    }

    /** Pretend the last sounding was this many minutes ago, in an episode that began earlier still. */
    private void lastSoundedMinutesAgo(String type, int startMinutesAgo, int lastMinutesAgo) {
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + type, JoH.tsl() - startMinutesAgo * Constants.MINUTE_IN_MS);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + type, JoH.tsl() - lastMinutesAgo * Constants.MINUTE_IN_MS);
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
                // The fork applies "Ascend to medium" only under the Ascending profile, like this line.
                "if (Pref.getBooleanDefaultFalse(\"ascending_volume_to_medium\") && profile == ALERT_PROFILE_ASCENDING) {",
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
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(STOCK);
        assertWithMessage("falling fast re-raise with the switch off")
                .that(AscendingOtherAlerts.fallingReraiseSec(context(), 21474)).isEqualTo(21474L);
        assertWithMessage("extra wake-up with the switch off")
                .that(AscendingOtherAlerts.nextWakeTime(context(), JoH.tsl())).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    public void otherAlertTypesAreNeverTouched() {
        Pref.setBoolean(AscendingOtherAlerts.prefKey("bg_unclear_readings_alert"), true);
        assertWithMessage("unclear readings alert volume")
                .that(AscendingOtherAlerts.adjustVolume(context(), "bg_unclear_readings_alert", STOCK, true)).isEqualTo(STOCK);
        assertWithMessage("persistent high alert volume")
                .that(AscendingOtherAlerts.adjustVolume(context(), "persistent_high_alert", STOCK, true)).isEqualTo(STOCK);
    }

    // ---- Missed reading ----

    @Test
    public void missedReadingWithoutReraiseKeepsStockVolume() {
        // Without "re-raise" it repeats only every 20 minutes: too slow to ramp, so it must stay loud.
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("missed reading volume when it only repeats every 20 minutes")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(STOCK);
    }

    @Test
    public void missedReadingWithSlowReraiseKeepsStockVolume() {
        enableMissedWithReraise("121");
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("missed reading volume when it repeats every 121 seconds")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(STOCK);
    }

    @Test
    public void missedReadingRampsFromVibrateOnlyToFullVolume() {
        enableMissedWithReraise("60");
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding, delay on")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0f);

        episodeStartedMinutesAgo(MISSED, 4);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("minute 4")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(2f / 3);

        episodeStartedMinutesAgo(MISSED, 9);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("minute 9")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(1f);
    }

    @Test
    public void missedReadingFollowsTheNoDelaySetting() {
        enableMissedWithReraise("60");
        Pref.setBoolean("delay_ascending_3min", false);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding, delay off")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0.3333f);
    }

    @Test
    public void endedEpisodeStartsQuietAgain() {
        enableMissedWithReraise("60");
        episodeStartedMinutesAgo(MISSED, 8);
        AscendingOtherAlerts.endEpisode(MISSED);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding after the episode ended")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0f);
    }

    /** Falling fast only (D12 F12): a drop two hours after the last sounding is a new, quiet episode. */
    @Test
    public void staleEpisodeStartsQuietAgain() {
        enableFalling();
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + FALLING, JoH.tsl() - 3 * Constants.HOUR_IN_MS);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + FALLING, JoH.tsl() - 2 * Constants.HOUR_IN_MS);
        AscendingOtherAlerts.onAlertRaised(context(), FALLING);
        assertWithMessage("first falling fast sounding after two idle hours")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(0f);
    }

    /**
     * D12 F12 / E02-REQ-09: missed reading has real end events, so a sounding delayed two hours (reboot,
     * deep Doze) continues at the elapsed-time volume instead of starting quiet again.
     */
    @Test
    public void missedReadingContinuesLoudAfterALongDelayedWakeUp() {
        enableMissedWithReraise("60");
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + MISSED, JoH.tsl() - 3 * Constants.HOUR_IN_MS);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + MISSED, JoH.tsl() - 2 * Constants.HOUR_IN_MS);
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("missed reading sounding two hours after the previous one")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(1f);
    }

    /** F3: a backward clock jump must not make the next sounding quieter than the elapsed time says. */
    @Test
    public void clockMovedBackKeepsTheElapsedTimeVolume() {
        enableFalling();
        // Episode began 9 minutes before its last sounding, which the clock now says is an hour away.
        final long hourAhead = JoH.tsl() + Constants.HOUR_IN_MS;
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + FALLING, hourAhead - 9 * Constants.MINUTE_IN_MS - 1000);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + FALLING, hourAhead);
        AscendingOtherAlerts.onAlertRaised(context(), FALLING);
        assertWithMessage("falling fast volume after the clock moved back an hour")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(1f);
        assertWithMessage("last sounding is now, not in the future")
                .that(PersistentStore.getLong(AscendingOtherAlerts.STORE_LAST + FALLING)).isAtMost(JoH.tsl());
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
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(1f);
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
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(STOCK);
    }

    @Test
    public void mutedStreamStaysMuted() {
        enableMissedWithReraise("60");
        episodeStartedMinutesAgo(MISSED, 9);
        assertWithMessage("volume when the stock volume is 0 (stream muted)")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, 0f, true)).isEqualTo(0f);
    }

    @Test
    public void replayOneMinuteAfterStartCountsAsMinuteOne() {
        enableMissedWithReraise("60");
        Pref.setBoolean("delay_ascending_3min", false);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + MISSED, JoH.tsl() - 59_900);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + MISSED, JoH.tsl() - 59_900);
        assertWithMessage("volume at 59.9 s, no delay")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0.5f);
    }

    @Test
    public void fallingFastNeverInterruptsAGlucoseAlarm() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        episodeStartedMinutesAgo(FALLING, 9);
        AlertPlayer.activeTag = "low_glucose_level";
        try {
            assertWithMessage("falling fast volume while a low alarm holds the speaker")
                    .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isEqualTo(0f);
        } finally {
            AlertPlayer.activeTag = "";
        }
        assertWithMessage("falling fast volume once the low alarm is quiet")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(1f);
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
        // F15: the 10 minute bound. 9 minutes overdue still re-checks in a minute; 11 minutes does not.
        final long due = (long) UserNotification.GetNotificationByType(FALLING).timestamp;
        final long nineLate = due + 9 * Constants.MINUTE_IN_MS;
        assertWithMessage("next wake-up when the replay is 9 minutes overdue")
                .that(AscendingOtherAlerts.nextWakeTime(context(), nineLate) - nineLate)
                .isEqualTo(AscendingOtherAlerts.FALLING_REPEAT_SEC * Constants.SECOND_IN_MS);
        assertWithMessage("extra wake-up when the replay is 11 minutes overdue")
                .that(AscendingOtherAlerts.nextWakeTime(context(), due + 11 * Constants.MINUTE_IN_MS)).isEqualTo(Long.MAX_VALUE);
        // Two hours overdue (readings unclear all along): no more minute-by-minute wake-ups.
        final long muchLater = JoH.tsl() + 2 * Constants.HOUR_IN_MS;
        assertWithMessage("extra wake-up when the replay is two hours overdue")
                .that(AscendingOtherAlerts.nextWakeTime(context(), muchLater)).isEqualTo(Long.MAX_VALUE);
    }

    // ---- Story 2.5: BMAD review findings ----

    /** F2: with "Vibrate on alert" off, the vibrate-only minutes would be silent; they play at 33%. */
    @Test
    public void vibrationOffSkipsTheVibrateOnlyMinutes() {
        enableMissedWithReraise("60");
        for (int minute = 0; minute <= 2; minute++) {
            episodeStartedMinutesAgo(MISSED, minute);
            AscendingOtherAlerts.onAlertRaised(context(), MISSED);
            assertWithMessage("minute " + minute + ", vibration off")
                    .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, false)).isWithin(EPS).of(1f / 3);
            assertWithMessage("minute " + minute + ", vibration on (unchanged)")
                    .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0f);
        }
        episodeStartedMinutesAgo(MISSED, 4);
        assertWithMessage("minute 4, vibration off: the ramp itself is unchanged")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, false)).isWithin(EPS).of(2f / 3);
    }

    /**
     * F2 design note: the vibration-off floor must not override the F1 mute. While a louder alarm
     * holds the speaker, falling fast stays at 0 even with vibration off; that alarm is sounding.
     * (That the lock itself survives is checked through the real player in AscendingOtherAlertsPlayerTest.)
     */
    @Test
    public void fallingFastStaysMutedUnderALouderAlarmEvenWithVibrationOff() {
        enableFalling();
        episodeStartedMinutesAgo(FALLING, 0);
        AlertPlayer.activeTag = "low_glucose_level";
        assertWithMessage("falling fast volume while a low alarm holds the speaker, vibration off")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, false)).isEqualTo(0f);
    }

    /** F1 / F5: a glucose alert that is active but silent between its plays does not mute falling fast. */
    @Test
    public void fallingFastSoundsBetweenGlucoseAlarmPlays() {
        enableFalling();
        episodeStartedMinutesAgo(FALLING, 9);
        ActiveBgAlert.Create("fork-test-alert", false, JoH.tsl() + 10 * Constants.MINUTE_IN_MS);
        assertWithMessage("precondition: a glucose alert is active and unsnoozed")
                .that(ActiveBgAlert.currentlyAlerting()).isTrue();
        assertWithMessage("falling fast volume while the glucose alert waits for its next play")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(1f);
    }

    /** F11: "Ascend to medium" caps the fork ramp only under the Ascending glucose profile. */
    @Test
    public void ascendToMediumCapsOnlyUnderTheAscendingProfile() {
        enableMissedWithReraise("60");
        Pref.setBoolean("ascending_volume_to_medium", true);
        episodeStartedMinutesAgo(MISSED, 9);
        assertWithMessage("minute 9, ascend to medium, Ascending profile (the default)")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0.7f);
        PreferenceManager.getDefaultSharedPreferences(context()).edit().putString("bg_alert_profile", "High").commit();
        assertWithMessage("minute 9, ascend to medium left on, High profile")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(1f);
    }

    /** F8: re-raise every 120 s is the slowest setting that still ramps (E02-REQ-08). */
    @Test
    public void missedReadingWithReraiseOf120SecondsRamps() {
        enableMissedWithReraise("120");
        AscendingOtherAlerts.onAlertRaised(context(), MISSED);
        assertWithMessage("first sounding with re-raise 120 s, delay on")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0f);
    }

    /** F10 / E02-REQ-05: a drop renewed 10 minutes after the last sounding continues the ramp. */
    @Test
    public void renewedDropContinuesTheRamp() {
        enableFalling();
        Notifications.DropAlert(context(), true);
        lastSoundedMinutesAgo(FALLING, 12, 10);
        Notifications.DropAlert(context(), false);
        Notifications.DropAlert(context(), true);
        assertWithMessage("falling fast volume for a drop renewed 10 minutes after the last sounding")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(1f);
    }

    /** F10 / F12: a drop more than 30 minutes after the last sounding is a new, quiet episode. */
    @Test
    public void renewedDropAfterHalfAnHourStartsQuiet() {
        enableFalling();
        Notifications.DropAlert(context(), true);
        lastSoundedMinutesAgo(FALLING, 35, 31);
        Notifications.DropAlert(context(), false);
        Notifications.DropAlert(context(), true);
        assertWithMessage("falling fast volume for a drop 31 minutes after the last sounding, delay on")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(0f);
    }

    /** F6: the replay timer reaches the alert service's real wake-up calculation (E02-REQ-04). */
    @Test
    public void alertServiceTimerWakesForTheReplay() throws Exception {
        final Method armTime = Notifications.class.getDeclaredMethod("calcuatleArmTime", Context.class, long.class, boolean.class);
        armTime.setAccessible(true);
        final Notifications service = new Notifications();

        enableFalling();
        Notifications.DropAlert(context(), true);
        long now = JoH.tsl();
        assertWithMessage("alert service wake-up while falling fast is ramping")
                .that((long) armTime.invoke(service, context(), now, false) - now)
                .isAtMost(61 * Constants.SECOND_IN_MS);

        Notifications.DropAlert(context(), false);
        Pref.removeItem(AscendingOtherAlerts.prefKey(FALLING));
        Notifications.DropAlert(context(), true);
        now = JoH.tsl();
        assertWithMessage("alert service wake-up with the switch off (stock)")
                .that((long) armTime.invoke(service, context(), now, false)).isEqualTo(Long.MAX_VALUE);
    }

    // ---- Epic 5 (D19): "Delay only 1 minute" ----

    private void shortDelayOn() {
        Pref.setBoolean(AscendingShortDelay.PREF, true);
        Pref.setBoolean("delay_ascending_3min", true);
    }

    private void assertShortRamp(String type) {
        final float[] expected = {0f, 1f / 3, 2f / 3, 1f, 1f, 1f, 1f};
        for (int minute = 0; minute < expected.length; minute++) {
            episodeStartedMinutesAgo(type, minute);
            assertWithMessage(type + " at minute " + minute + ", delay only 1 minute")
                    .that(AscendingOtherAlerts.adjustVolume(context(), type, STOCK, true)).isWithin(EPS).of(expected[minute]);
        }
    }

    /** E05-REQ-07: the missed reading ramp follows the switch: vibrate, 33%, 67%, then full. */
    @Test
    public void missedReadingFollowsTheOneMinuteDelay() {
        enableMissedWithReraise("60");
        shortDelayOn();
        assertShortRamp(MISSED);
    }

    /** E05-REQ-07: so does the falling fast ramp. */
    @Test
    public void fallingFastFollowsTheOneMinuteDelay() {
        enableFalling();
        shortDelayOn();
        assertShortRamp(FALLING);
    }

    /**
     * The fork ramps do not look at the glucose volume profile ({@code applies} never reads it), so
     * they follow the switch under High and Medium too; with the switch off, upstream's 3-minute delay.
     */
    @Test
    public void oneMinuteDelayAppliesToTheForkRampsWhateverTheGlucoseProfile() {
        enableMissedWithReraise("60");
        enableFalling();
        for (String profile : new String[]{"High", "medium"}) {
            PreferenceManager.getDefaultSharedPreferences(context()).edit().putString("bg_alert_profile", profile).commit();
            shortDelayOn();
            assertShortRamp(MISSED);
            assertShortRamp(FALLING);
            Pref.setBoolean(AscendingShortDelay.PREF, false);
            final float[] upstream = {0f, 0f, 0f, 1f / 3};
            for (int minute = 0; minute < upstream.length; minute++) {
                episodeStartedMinutesAgo(MISSED, minute);
                assertWithMessage(profile + " profile, switch off, missed reading at minute " + minute)
                        .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(upstream[minute]);
            }
        }
    }

    /** E05-REQ-07, error row: an alert that is not ramping keeps its stock volume whatever the switch says. */
    @Test
    public void oneMinuteDelayLeavesAnAlertThatIsNotRampingAtStockVolume() {
        shortDelayOn();
        episodeStartedMinutesAgo(MISSED, 1);
        assertWithMessage("missed reading, fork ramp switch off")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(STOCK);
        enableMissedWithReraise("121");
        assertWithMessage("missed reading, re-raise too slow to ramp")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(STOCK);
        assertWithMessage("persistent high alert")
                .that(AscendingOtherAlerts.adjustVolume(context(), "persistent_high_alert", STOCK, true)).isEqualTo(STOCK);
    }

    /** E05-REQ-08: with "Vibrate on alert" off the short ramp starts at 33%: not silent, not full. */
    @Test
    public void oneMinuteDelayWithVibrationOffStartsAtAThird() {
        enableMissedWithReraise("60");
        enableFalling();
        shortDelayOn();
        for (String type : new String[]{MISSED, FALLING}) {
            episodeStartedMinutesAgo(type, 0);
            assertWithMessage(type + " minute 0, vibration off")
                    .that(AscendingOtherAlerts.adjustVolume(context(), type, STOCK, false)).isWithin(EPS).of(1f / 3);
            assertWithMessage(type + " minute 0, vibration on (vibrate only)")
                    .that(AscendingOtherAlerts.adjustVolume(context(), type, STOCK, true)).isWithin(EPS).of(0f);
            episodeStartedMinutesAgo(type, 1);
            assertWithMessage(type + " minute 1, vibration off")
                    .that(AscendingOtherAlerts.adjustVolume(context(), type, STOCK, false)).isWithin(EPS).of(1f / 3);
            episodeStartedMinutesAgo(type, 2);
            assertWithMessage(type + " minute 2, vibration off: the ramp itself is unchanged")
                    .that(AscendingOtherAlerts.adjustVolume(context(), type, STOCK, false)).isWithin(EPS).of(2f / 3);
        }
    }

    /** E05-REQ-05: "Ascend to medium" stops the short ramp at 70%, under the Ascending profile only (F11). */
    @Test
    public void oneMinuteDelayStopsAtMediumWithAscendToMedium() {
        enableMissedWithReraise("60");
        shortDelayOn();
        Pref.setBoolean("ascending_volume_to_medium", true);
        episodeStartedMinutesAgo(MISSED, 2);
        assertWithMessage("minute 2, ascend to medium")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(2f / 3);
        episodeStartedMinutesAgo(MISSED, 3);
        assertWithMessage("minute 3, ascend to medium")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(0.7f);
        PreferenceManager.getDefaultSharedPreferences(context()).edit().putString("bg_alert_profile", "High").commit();
        assertWithMessage("minute 3, ascend to medium left on, High profile")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(1f);
    }

    /** E05-REQ-03: with "Delay Ascending Volume" off the switch changes nothing: the no-delay ramp. */
    @Test
    public void oneMinuteDelaySwitchDoesNothingWithTheDelayOff() {
        enableMissedWithReraise("60");
        Pref.setBoolean(AscendingShortDelay.PREF, true);
        Pref.setBoolean("delay_ascending_3min", false);
        final float[] expected = {0.3333f, 0.5f, 0.6667f, 0.8334f, 1f};
        for (int minute = 0; minute < expected.length; minute++) {
            episodeStartedMinutesAgo(MISSED, minute);
            assertWithMessage("minute " + minute + ", new switch on, delay off")
                    .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(expected[minute]);
        }
    }

    /**
     * E05-REQ-04 / INV-2 for the fork ramp: at every minute, with every mix of delay, "Ascend to
     * medium" and vibration, the switch never makes a missed reading or falling fast sounding quieter.
     */
    @Test
    public void oneMinuteDelayNeverMakesTheForkRampQuieter() {
        enableMissedWithReraise("60");
        enableFalling();
        for (String type : new String[]{MISSED, FALLING}) {
            for (boolean delay : new boolean[]{true, false}) {
                for (boolean toMedium : new boolean[]{true, false}) {
                    for (boolean vibrate : new boolean[]{true, false}) {
                        for (int minute = 0; minute <= 10; minute++) {
                            final String cell = type + ", delay " + delay + ", to medium " + toMedium + ", vibrate " + vibrate + ", minute " + minute;
                            Pref.setBoolean("delay_ascending_3min", delay);
                            Pref.setBoolean("ascending_volume_to_medium", toMedium);
                            episodeStartedMinutesAgo(type, minute);
                            Pref.setBoolean(AscendingShortDelay.PREF, false);
                            final float off = AscendingOtherAlerts.adjustVolume(context(), type, STOCK, vibrate);
                            Pref.setBoolean(AscendingShortDelay.PREF, true);
                            final float on = AscendingOtherAlerts.adjustVolume(context(), type, STOCK, vibrate);
                            assertWithMessage("volume with the switch on: " + cell).that(on).isAtLeast(off);
                            assertWithMessage("volume with the switch on: " + cell).that(on).isAtMost(toMedium ? 0.7f : 1f);
                            if (!delay) {
                                assertWithMessage("volume with the delay off: " + cell).that(on).isEqualTo(off);
                            }
                            if (!vibrate) {
                                assertWithMessage("volume with vibration off (never silent): " + cell).that(on).isGreaterThan(0f);
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- D19: a quiet ramp step never replaces another alert's sound ----

    /**
     * Playing a missed reading step stops a low alarm's sound (upstream's priority rule). So while
     * that sound is active, a step quieter than stock plays at stock volume; with nothing else
     * sounding, or only this alert's own earlier tone, the ramp is unchanged.
     */
    @Test
    public void quietMissedReadingStepPlaysAtStockVolumeWhileAnotherAlertSounds() {
        enableMissedWithReraise("60");
        Pref.setBoolean("delay_ascending_3min", true);
        final float[] ramp = {1f / 3, 2f / 3};
        for (boolean shortDelay : new boolean[]{true, false}) {
            Pref.setBoolean(AscendingShortDelay.PREF, shortDelay);
            for (int i = 0; i < ramp.length; i++) {
                final int minute = (shortDelay ? 1 : 3) + i;
                final String cell = "missed reading at minute " + minute + (shortDelay ? ", 1-minute delay" : ", 3-minute delay");
                episodeStartedMinutesAgo(MISSED, minute);
                AlertPlayer.activeTag = "low_glucose_level";
                assertWithMessage("volume while a low alarm's sound is active: " + cell)
                        .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(STOCK);
                AlertPlayer.activeTag = "";
                assertWithMessage("volume with no sound active: " + cell)
                        .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(ramp[i]);
                AlertPlayer.activeTag = MISSED;
                assertWithMessage("volume while its own earlier tone is active: " + cell)
                        .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(ramp[i]);
            }
        }
    }

    /** The rule only raises a quiet audible step: a step at or above stock is kept, and a vibrate-only step stays at 0. */
    @Test
    public void stepsAtOrAboveStockAndVibrateOnlyStepsAreUnchangedWhileAnotherAlertSounds() {
        enableMissedWithReraise("60");
        Pref.setBoolean("delay_ascending_3min", true);
        AlertPlayer.activeTag = "low_glucose_level";
        episodeStartedMinutesAgo(MISSED, 5);
        assertWithMessage("full-volume step while a low alarm's sound is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isWithin(EPS).of(1f);
        episodeStartedMinutesAgo(MISSED, 3);
        assertWithMessage("step of 1/3 with stock at 0.2, while a low alarm's sound is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, 0.2f, true)).isWithin(EPS).of(1f / 3);
        assertWithMessage("step of 1/3 with stock also at 1/3, while a low alarm's sound is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, 1f / 3, true)).isWithin(EPS).of(1f / 3);
        episodeStartedMinutesAgo(MISSED, 0);
        assertWithMessage("vibrate-only step while a low alarm's sound is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, true)).isEqualTo(0f);
        assertWithMessage("minute 0 with vibration off (first audible step) while a low alarm's sound is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), MISSED, STOCK, false)).isEqualTo(STOCK);
    }

    /** Falling fast: stock volume over a lower-ranked sound it would replace; still fully quiet under a low alarm. */
    @Test
    public void quietFallingFastStepPlaysAtStockVolumeOverALowerRankedSound() {
        enableFalling();
        shortDelayOn();
        episodeStartedMinutesAgo(FALLING, 1);
        AlertPlayer.activeTag = "reminder";
        assertWithMessage("falling fast at minute 1 while a reminder's sound is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isEqualTo(STOCK);
        AlertPlayer.activeTag = "low_glucose_level";
        assertWithMessage("falling fast at minute 1 while a low alarm's sound is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isEqualTo(0f);
        AlertPlayer.activeTag = FALLING;
        assertWithMessage("falling fast at minute 1 while its own earlier tone is active")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(1f / 3);
        AlertPlayer.activeTag = "";
        assertWithMessage("falling fast at minute 1 with no sound active")
                .that(AscendingOtherAlerts.adjustVolume(context(), FALLING, STOCK, true)).isWithin(EPS).of(1f / 3);
    }

    private long dueInSeconds(String type) {
        final UserNotification n = UserNotification.GetNotificationByType(type);
        assertWithMessage("alert record for " + type).that(n).isNotNull();
        return ((long) n.timestamp - JoH.tsl()) / 1000;
    }
}
