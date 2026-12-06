package com.eveningoutpost.dexdrip.utilitymodels;

import static com.google.common.truth.Truth.assertWithMessage;

import static org.robolectric.Shadows.shadowOf;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioManager;
import android.os.Looper;
import android.os.Vibrator;
import android.preference.PreferenceManager;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.ActiveBgAlert;
import com.eveningoutpost.dexdrip.models.AlertType;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.xdrip;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowMediaPlayer;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * FORK FEATURE tests: "Delay only 1 minute" (D19) through upstream's own glucose alert code,
 * {@code AlertPlayer.VibrateNotifyMakeNoise}. They fail if the one-line hook is removed, or if it is
 * moved below upstream's limits (0..1, "Ascend to medium", the Medium profile). See
 * docs/fork/FORK-CHANGES.md.
 * <p>
 * Two ways of looking at the same code. The first tests use the real player with the media player
 * harness of {@link AscendingOtherAlertsPlayerTest}: the volume step the player sets for the alarm
 * stream is read from {@code AlertPlayer.volumeForThisAlert}. Stream steps are coarse (2/3 and 70%
 * are the same step), so the table tests use a player whose only change is that it records the exact
 * volume upstream's code asks the sound player for, instead of playing it.
 */
public class AscendingShortDelayPlayerTest extends RobolectricTestWithConfig {

    private static final String PREF = AscendingShortDelay.PREF;
    private static final String DELAY = "delay_ascending_3min";
    private static final String TO_MEDIUM = "ascending_volume_to_medium";
    private static final String PROFILE = "bg_alert_profile";
    private static final String ASCENDING = "ascending";
    private static final String[] PROFILES = {ASCENDING, "High", "medium", "vibrate only", "Silent"};
    private static final String FALLING = AscendingOtherAlerts.FALLING;
    private static final String LOW_GLUCOSE = "low_glucose_level"; // priority 90, above falling fast's 75
    private static final String SAVED_UUID = "fork-test-short-delay-saved";
    private static final int NO_SOUND = -1;
    private static final float EPS = 0.001f;

    /** One entry per sound the media player was given. */
    private final List<String> requestedSounds = new ArrayList<>();
    private int alarmVolumeBefore;

    @Before
    public void recordEverySoundTheMediaPlayerIsGiven() throws Exception {
        alarmVolumeBefore = playerAudioManager().getStreamVolume(AudioManager.STREAM_ALARM);
        ShadowMediaPlayer.setMediaInfoProvider(dataSource -> {
            requestedSounds.add("sound");
            return new ShadowMediaPlayer.MediaInfo(1000, 0);
        });
        AlertPlayer.activeTag = "";
        resetSettings();
    }

    @After
    public void clearStateLeftForOtherTestClasses() throws Exception {
        // The player's own stop: releases the media player a test started; clears no data, cancels no notification.
        AlertPlayer.getPlayer().stopAlert(context(), false, false, false);
        ShadowMediaPlayer.resetStaticState();
        playerAudioManager().setStreamVolume(AudioManager.STREAM_ALARM, alarmVolumeBefore, 0);
        AlertPlayer.getPlayer().volumeBeforeAlert = -1; // no completion callback runs to reset these
        AlertPlayer.getPlayer().volumeForThisAlert = -1;
        AlertPlayer.activeTag = ""; // Cleared by a media player callback the test does not control
        ((NotificationManager) context().getSystemService(Context.NOTIFICATION_SERVICE)).cancel(Notifications.exportAlertNotificationId);
        ActiveBgAlert.ClearData();
        AlertType.remove_alert(SAVED_UUID);
        resetSettings();
    }

    private void resetSettings() {
        Pref.removeItem(PREF);
        Pref.removeItem(DELAY);
        Pref.removeItem(TO_MEDIUM);
        Pref.removeItem("falling_alert");
        Pref.removeItem(AscendingOtherAlerts.prefKey(FALLING));
        AscendingOtherAlerts.endEpisode(FALLING);
        // AlertPlayer reads the glucose profile from the current app's own preferences, not Pref's cache.
        PreferenceManager.getDefaultSharedPreferences(context()).edit().remove(PROFILE).commit();
    }

    // ---- Through the real player and media player ----

    /** E05-REQ-01: with both switches on, a low vibrates at minute 0 and sounds from minute 1. */
    @Test
    public void bothSwitchesOnSoundFromMinuteOneAndFullAtMinuteThree() throws Exception {
        settings(true, true, false, ASCENDING);
        assertWithMessage("minute 0").that(playedSteps(0)).isEqualTo(NO_SOUND);
        assertWithMessage("minute 1").that(playedSteps(1)).isEqualTo(alarmSteps(1f / 3));
        assertWithMessage("minute 2").that(playedSteps(2)).isEqualTo(alarmSteps(2f / 3));
        assertWithMessage("minute 3").that(playedSteps(3)).isEqualTo(alarmSteps(1f));
        assertWithMessage("minute 6").that(playedSteps(6)).isEqualTo(alarmSteps(1f));
    }

    /** E05-REQ-02 / INV-1: with the new switch off, upstream's ramp: no sound until minute 3, full at 5. */
    @Test
    public void switchOffPlaysUpstreamsThreeMinuteDelay() throws Exception {
        settings(false, true, false, ASCENDING);
        final int[] expected = {NO_SOUND, NO_SOUND, NO_SOUND, alarmSteps(1f / 3), alarmSteps(2f / 3), alarmSteps(1f), alarmSteps(1f)};
        for (int minute = 0; minute < expected.length; minute++) {
            assertWithMessage("minute " + minute + ", switch off").that(playedSteps(minute)).isEqualTo(expected[minute]);
        }
        Pref.removeItem(PREF);
        Pref.removeItem(DELAY);
        for (int minute = 0; minute < expected.length; minute++) {
            assertWithMessage("minute " + minute + ", nothing set (a fresh install)").that(playedSteps(minute)).isEqualTo(expected[minute]);
        }
    }

    /** E05-REQ-06: High, Medium, Vibrate only and Silent play what upstream plays, switch on or off. */
    @Test
    public void otherProfilesPlayAsUpstream() throws Exception {
        for (boolean shortDelay : new boolean[]{true, false}) {
            final String with = shortDelay ? ", switch on" : ", switch off";
            settings(shortDelay, true, false, "High");
            assertWithMessage("High profile, minute 0" + with).that(playedSteps(0)).isEqualTo(alarmSteps(1f));
            settings(shortDelay, true, false, "medium");
            assertWithMessage("Medium profile, minute 0" + with).that(playedSteps(0)).isEqualTo(alarmSteps(0.7f));
            settings(shortDelay, true, false, "vibrate only");
            assertWithMessage("Vibrate only profile, minute 0" + with).that(playedSteps(0)).isEqualTo(NO_SOUND);
            settings(shortDelay, true, false, "Silent");
            assertWithMessage("Silent profile, minute 0" + with).that(playedSteps(0)).isEqualTo(NO_SOUND);
        }
    }

    // ---- The exact volume upstream's code asks for ----

    /** E05-REQ-01 and E05-REQ-02, as exact volumes. */
    @Test
    public void exactVolumesWithTheSwitchOnAndOff() {
        settings(true, true, false, ASCENDING);
        assertVolumes("both switches on", new int[]{0, 1, 2, 3, 6}, new float[]{0f, 1f / 3, 2f / 3, 1f, 1f});
        settings(false, true, false, ASCENDING);
        assertVolumes("new switch off", new int[]{0, 1, 2, 3, 4, 5, 6}, new float[]{0f, 0f, 0f, 1f / 3, 2f / 3, 1f, 1f});
    }

    /** E05-REQ-03: with "Delay Ascending Volume" off the new switch changes nothing. */
    @Test
    public void delayAscendingVolumeOffKeepsUpstreamsNoDelayRamp() {
        settings(true, false, false, ASCENDING);
        assertVolumes("new switch on, delay off", new int[]{0, 1, 2, 3, 4}, new float[]{0.3333f, 0.5f, 0.6667f, 0.8334f, 1f});
    }

    /** E05-REQ-05: "Ascend to medium" stops the short ramp at 70%, as it stops upstream's. */
    @Test
    public void ascendToMediumCapsTheShortRampAtSeventyPercent() {
        settings(true, true, true, ASCENDING);
        assertVolumes("both switches and ascend to medium on", new int[]{0, 1, 2, 3, 6}, new float[]{0f, 1f / 3, 2f / 3, 0.7f, 0.7f});
    }

    /** E05-REQ-06, as exact volumes: a hook below upstream's Medium line would play Medium at full volume. */
    @Test
    public void otherProfilesExactVolumes() {
        for (int minute : new int[]{0, 1, 3}) {
            settings(true, true, false, "High");
            assertWithMessage("High profile, minute " + minute).that(requestedVolume(minute)).isEqualTo(1f);
            settings(true, true, false, "medium");
            assertWithMessage("Medium profile, minute " + minute).that(requestedVolume(minute)).isEqualTo(0.7f);
            settings(true, true, true, "High");
            assertWithMessage("High profile, ascend to medium left on, minute " + minute).that(requestedVolume(minute)).isEqualTo(1f);
            settings(true, true, false, "vibrate only");
            assertWithMessage("Vibrate only profile, minute " + minute).that(requestedVolume(minute)).isNull();
            settings(true, true, false, "Silent");
            assertWithMessage("Silent profile, minute " + minute).that(requestedVolume(minute)).isNull();
        }
    }

    /**
     * E05-REQ-04 / INV-2: at every minute, with every mix of "Delay Ascending Volume", "Ascend to
     * medium" and volume profile, the alert with the switch on is at least as loud as with it off.
     * Where the switch must do nothing (delay off, another profile) the two are identical.
     */
    @Test
    public void neverQuieterThanUpstreamInAnyCell() {
        int raised = 0;
        for (String profile : PROFILES) {
            for (boolean delay : new boolean[]{true, false}) {
                for (boolean toMedium : new boolean[]{true, false}) {
                    for (int minute = -1; minute <= 10; minute++) {
                        final String cell = profile + ", delay " + delay + ", to medium " + toMedium + ", minute " + minute;
                        settings(false, delay, toMedium, profile);
                        final Float off = requestedVolume(minute);
                        settings(true, delay, toMedium, profile);
                        final Float on = requestedVolume(minute);
                        if (off == null) {
                            assertWithMessage("sound asked for where upstream asks for none: " + cell).that(on).isNull();
                            continue;
                        }
                        assertWithMessage("volume with the switch on: " + cell).that(on).isNotNull();
                        assertWithMessage("volume with the switch on: " + cell).that(on).isAtLeast(off);
                        assertWithMessage("volume with the switch on: " + cell).that(on).isAtMost(toMedium && ASCENDING.equals(profile) ? 0.7f : 1f);
                        if (!delay || !ASCENDING.equals(profile)) {
                            assertWithMessage("volume where the switch must do nothing: " + cell).that(on).isEqualTo(off);
                        }
                        if (minute < 0 && delay) {
                            assertWithMessage("volume at a negative minute: " + cell).that(on).isEqualTo(off);
                        }
                        if (on > off) raised++;
                    }
                }
            }
        }
        // Ascending with the delay: minutes 1 to 4, with and without "Ascend to medium". So the table
        // is not passing only because the switch did nothing.
        assertWithMessage("cells where the switch made the alert louder").that(raised).isEqualTo(8);
    }

    // ---- Where the minute comes from: startAlert and ClockTick with a saved alert ----

    /** With the switch on, the alert's own clock gives: vibrate at the start, 1/3 a minute later, 2/3, then full. */
    @Test
    public void startAlertAndClockTickFollowTheShortRamp() {
        settings(true, true, false, ASCENDING);
        final RecordingPlayer player = new RecordingPlayer();

        player.startAlert(context(), false, savedLowAlert(), "80", false);
        assertWithMessage("volumes asked for when the alert starts").that(player.volumes).containsExactly(0f);
        assertWithMessage("a check before the next repeat is due").that(tick(player)).isNull();

        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("60 s after the start").that(tick(player)).isWithin(EPS).of(1f / 3);
        assertWithMessage("a second check in the same minute").that(tick(player)).isNull();
        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("120 s after the start").that(tick(player)).isWithin(EPS).of(2f / 3);
        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("180 s after the start").that(tick(player)).isWithin(EPS).of(1f);
        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("240 s after the start").that(tick(player)).isWithin(EPS).of(1f);
    }

    /** The same sequence with the switch off is upstream's: no sound at the start, 60 s and 120 s, then 1/3. */
    @Test
    public void startAlertAndClockTickWithTheSwitchOffFollowUpstreamsRamp() {
        settings(false, true, false, ASCENDING);
        final RecordingPlayer player = new RecordingPlayer();

        player.startAlert(context(), false, savedLowAlert(), "80", false);
        assertWithMessage("volumes asked for when the alert starts").that(player.volumes).containsExactly(0f);
        final float[] expected = {0f, 0f, 1f / 3, 2f / 3, 1f};
        for (int i = 0; i < expected.length; i++) {
            timePasses(Constants.MINUTE_IN_MS);
            assertWithMessage((i + 1) + " minutes after the start, switch off").that(tick(player)).isWithin(EPS).of(expected[i]);
        }
    }

    /** A snoozed alert that comes back starts its ramp over: vibrate only, then 1/3 a minute later (as upstream). */
    @Test
    public void alertReturningAfterASnoozeStartsAgainFromMinuteZero() {
        settings(true, true, false, ASCENDING);
        final RecordingPlayer player = new RecordingPlayer();
        player.startAlert(context(), false, savedLowAlert(), "80", false);
        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("60 s after the start").that(tick(player)).isWithin(EPS).of(1f / 3);
        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("120 s after the start").that(tick(player)).isWithin(EPS).of(2f / 3);

        player.Snooze(context(), 10, false);
        assertWithMessage("alert is snoozed").that(ActiveBgAlert.getOnly().is_snoozed).isTrue();
        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("a check during the snooze").that(tick(player)).isNull();

        timePasses(10 * Constants.MINUTE_IN_MS);
        assertWithMessage("first sounding after the snooze ran out").that(tick(player)).isEqualTo(0f);
        assertWithMessage("alert is no longer snoozed").that(ActiveBgAlert.getOnly().is_snoozed).isFalse();
        timePasses(Constants.MINUTE_IN_MS);
        assertWithMessage("a minute after the snooze ran out").that(tick(player)).isWithin(EPS).of(1f / 3);
    }

    /** A wake-up that comes late plays the step for the time that has passed, not the step it missed. */
    @Test
    public void lateWakeUpPlaysTheStepForTheElapsedTime() {
        settings(true, true, false, ASCENDING);
        final RecordingPlayer player = new RecordingPlayer();
        player.startAlert(context(), false, savedLowAlert(), "80", false);

        timePasses(130 * Constants.SECOND_IN_MS);
        assertWithMessage("first repeat, 130 s after the start").that(tick(player)).isWithin(EPS).of(2f / 3);
    }

    // ---- Vibration, the legacy low alert, and upstream's priority lock ----

    /** "Vibrates at once": minute 0 of a low alert with "Vibrate on alert" on still vibrates, and plays no sound. */
    @Test
    public void minuteZeroStillVibratesAndPlaysNoSound() {
        settings(true, true, false, ASCENDING);
        final Vibrator vibrator = (Vibrator) xdrip.getAppContext().getSystemService(Context.VIBRATOR_SERVICE);
        vibrator.cancel();
        assertWithMessage("vibrating before the alert").that(shadowOf(vibrator).isVibrating()).isFalse();
        final AlertType alert = lowAlert();
        alert.vibrate = true;

        assertWithMessage("minute 0, vibrate on").that(playedSteps(alert, 0)).isEqualTo(NO_SOUND);

        assertWithMessage("vibrating after minute 0 of the alert").that(shadowOf(vibrator).isVibrating()).isTrue();
        vibrator.cancel();
    }

    /**
     * Upstream turns the Vibrate only profile into Ascending for one alert: the low alert with the
     * fixed uuid LOW_ALERT_55 (old installs). The switch follows the profile upstream applies to it:
     * off is upstream's ramp, on is the short ramp, never quieter.
     */
    @Test
    public void legacyLowAlertUnderVibrateOnlyFollowsTheProfileUpstreamGivesIt() {
        final AlertType legacy = lowAlert();
        legacy.uuid = AlertType.LOW_ALERT_55;
        final float[] upstream = {0f, 0f, 0f, 1f / 3, 2f / 3, 1f, 1f};
        final float[] shortRamp = {0f, 1f / 3, 2f / 3, 1f, 1f, 1f, 1f};
        for (int minute = 0; minute < upstream.length; minute++) {
            settings(false, true, false, "vibrate only");
            final Float off = requestedVolume(legacy, minute);
            settings(true, true, false, "vibrate only");
            final Float on = requestedVolume(legacy, minute);
            assertWithMessage("legacy low alert, Vibrate only, switch off, minute " + minute).that(off).isWithin(EPS).of(upstream[minute]);
            assertWithMessage("legacy low alert, Vibrate only, switch on, minute " + minute).that(on).isWithin(EPS).of(shortRamp[minute]);
            assertWithMessage("legacy low alert, Vibrate only, switch on, minute " + minute).that(on).isAtLeast(off);
            assertWithMessage("any other low alert, Vibrate only, switch on, minute " + minute).that(requestedVolume(minute)).isNull();
        }
    }

    /**
     * Upstream's priority rule, kept (D8, D19): once the low alarm makes sound it holds the audio
     * lock, so a ramping falling fast replay in that moment plays nothing. With the switch on that
     * starts at the low alarm's minute 1.
     */
    @Test
    public void lowAlarmSoundingAtMinuteOneMakesAFallingFastReplayWait() throws Exception {
        settings(true, true, false, ASCENDING);
        fallingFastHasBeenRampingForNineMinutes();

        assertWithMessage("low alarm, minute 1").that(playedSteps(1)).isEqualTo(alarmSteps(1f / 3));
        assertWithMessage("audio lock after the low alarm's minute 1").that(AlertPlayer.activeTag).isEqualTo(LOW_GLUCOSE);
        requestedSounds.clear();
        replayFallingFast();

        assertWithMessage("sounds requested for falling fast while the low alarm sounds").that(requestedSounds).isEmpty();
        assertWithMessage("audio lock after the falling fast replay").that(AlertPlayer.activeTag).isEqualTo(LOW_GLUCOSE);
    }

    /** At the low alarm's vibrate-only minute 0 nothing holds the lock: falling fast plays at its ramp volume. */
    @Test
    public void lowAlarmVibrateOnlyStepLetsAFallingFastReplaySound() throws Exception {
        settings(true, true, false, ASCENDING);
        fallingFastHasBeenRampingForNineMinutes();

        assertWithMessage("low alarm, minute 0").that(playedSteps(0)).isEqualTo(NO_SOUND);
        assertWithMessage("audio lock after the low alarm's minute 0").that(AlertPlayer.activeTag).isEmpty();
        AlertPlayer.getPlayer().volumeForThisAlert = -1;
        replayFallingFast();

        assertWithMessage("sounds requested for falling fast after the low alarm's vibrate-only step").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used for falling fast").that(AlertPlayer.getPlayer().volumeForThisAlert).isEqualTo(alarmSteps(1f));
        assertWithMessage("audio lock after the falling fast replay").that(AlertPlayer.activeTag).isEqualTo(FALLING);
    }

    /**
     * The owner's setup (D19): official falling fast (the fork's ramp off) sounds once per drop, and
     * is checked in the same pass right after the glucose alert. With the switch on, the low alarm's
     * minute-1 tone is still loading then, so upstream lets falling fast take over: its sound plays at
     * its normal volume and the lock is falling fast's. Upstream drops falling fast's vibration (the
     * low alarm held the lock) and cancels the low alarm's, so that one sounding has no vibration.
     */
    @Test
    public void officialFallingFastRightAfterTheLowAlarmsMinuteOneSoundsAtItsNormalVolume() throws Exception {
        settings(true, true, false, ASCENDING);
        final int fallingFastSteps = alarmStreamAtFullSoFallingFastDiffersFromAThird();
        final Vibrator vibrator = (Vibrator) xdrip.getAppContext().getSystemService(Context.VIBRATOR_SERVICE);
        final AlertType alert = lowAlert();
        alert.vibrate = true;
        assertWithMessage("volume asked for at the low alarm's minute 1").that(requestedVolume(alert, 1)).isWithin(EPS).of(1f / 3);

        lowAlarmSoundingStillLoading(alert, 1);
        assertWithMessage("sounds requested at the low alarm's minute 1").that(requestedSounds).hasSize(1);
        assertWithMessage("audio lock while the low alarm's tone loads").that(AlertPlayer.activeTag).isEqualTo(LOW_GLUCOSE);
        assertWithMessage("vibrating after the low alarm's minute 1").that(shadowOf(vibrator).isVibrating()).isTrue();
        requestedSounds.clear();
        replayFallingFast(); // the fork's falling fast ramp is off: this is the official alert

        assertWithMessage("sounds requested for official falling fast").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used for official falling fast (its own, not the low tone's 1/3)")
                .that(AlertPlayer.getPlayer().volumeForThisAlert).isEqualTo(fallingFastSteps);
        assertWithMessage("audio lock after official falling fast").that(AlertPlayer.activeTag).isEqualTo(FALLING);
        assertWithMessage("vibrating after official falling fast took over").that(shadowOf(vibrator).isVibrating()).isFalse();
    }

    /** The same pass with the switch off (upstream): minute 1 only vibrates, and falling fast sounds at the same volume. */
    @Test
    public void officialFallingFastRightAfterAVibrateOnlyMinuteOneSoundsAtTheSameVolume() throws Exception {
        settings(false, true, false, ASCENDING);
        final int fallingFastSteps = alarmStreamAtFullSoFallingFastDiffersFromAThird();
        final Vibrator vibrator = (Vibrator) xdrip.getAppContext().getSystemService(Context.VIBRATOR_SERVICE);
        final AlertType alert = lowAlert();
        alert.vibrate = true;
        assertWithMessage("volume asked for at the low alarm's minute 1, switch off").that(requestedVolume(alert, 1)).isEqualTo(0f);

        lowAlarmSoundingStillLoading(alert, 1);
        assertWithMessage("sounds requested at the low alarm's minute 1, switch off").that(requestedSounds).isEmpty();
        assertWithMessage("audio lock after a vibrate-only minute 1").that(AlertPlayer.activeTag).isEmpty();
        assertWithMessage("vibrating after the low alarm's minute 1, switch off").that(shadowOf(vibrator).isVibrating()).isTrue();
        vibrator.cancel(); // so the check below is of falling fast's own vibration
        replayFallingFast();

        assertWithMessage("sounds requested for official falling fast, switch off").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used for official falling fast, switch off")
                .that(AlertPlayer.getPlayer().volumeForThisAlert).isEqualTo(fallingFastSteps);
        assertWithMessage("audio lock after official falling fast, switch off").that(AlertPlayer.activeTag).isEqualTo(FALLING);
        assertWithMessage("vibrating after official falling fast, switch off").that(shadowOf(vibrator).isVibrating()).isTrue();
    }

    // ---- Helpers ----

    /**
     * Sets the alarm stream to its maximum, so official falling fast's stock volume (the stream's own
     * volume) is the top step. Returns that step, having checked that it is not the step of the low
     * alarm's 1/3: the stream has few steps, and falling fast's 0.4 minimum would be the same step as 1/3.
     */
    private int alarmStreamAtFullSoFallingFastDiffersFromAThird() throws Exception {
        final AudioManager audio = playerAudioManager();
        final int max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM);
        audio.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
        assertWithMessage("alarm stream volume after setting it to its maximum").that(audio.getStreamVolume(AudioManager.STREAM_ALARM)).isEqualTo(max);
        assertWithMessage("falling fast's stock step and the low tone's 1/3 step differ").that(alarmSteps(1f)).isNotEqualTo(alarmSteps(1f / 3));
        return alarmSteps(1f);
    }

    /** One sounding of the low alert through the real player, left where the same pass leaves it: the tone not yet prepared. */
    private void lowAlarmSoundingStillLoading(AlertType alert, int minute) {
        requestedSounds.clear();
        AlertPlayer.activeTag = "";
        AlertPlayer.getPlayer().volumeForThisAlert = -1;
        AlertPlayer.getPlayer().VibrateNotifyMakeNoise(context(), alert, "80", minute);
    }

    /** A low alert saved in the alert list, so ClockTick can find it by its uuid. */
    private static AlertType savedLowAlert() {
        AlertType.add_alert(SAVED_UUID, "fork test low", false, 85, true, 1, "default", 0, 0, true, true, 10, false, true);
        return AlertType.get_alert(SAVED_UUID);
    }

    /** Pretend this much more time has passed: the active alert started, and is due, that much earlier. */
    private static void timePasses(long ms) {
        final ActiveBgAlert active = ActiveBgAlert.getOnly();
        active.alert_started_at -= ms;
        active.next_alert_at -= ms + Constants.SECOND_IN_MS; // "due" is strictly before now
        active.save();
    }

    /** The volume one ClockTick asks the sound player for; null when it does not sound the alert at all. */
    private Float tick(RecordingPlayer player) {
        player.volumes.clear();
        player.ClockTick(context(), false, "80");
        assertWithMessage("sounds asked for by one ClockTick").that(player.volumes.size()).isAtMost(1);
        return player.volumes.isEmpty() ? null : player.volumes.get(0);
    }

    private void fallingFastHasBeenRampingForNineMinutes() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + FALLING, JoH.tsl() - 9 * Constants.MINUTE_IN_MS - 1000);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + FALLING, JoH.tsl());
    }

    /** As {@code Notifications.OtherAlert} plays the falling fast alert, set to override silent mode. */
    private void replayFallingFast() {
        AlertPlayer.getPlayer().triggerSoundAndVibration(context(), true, "default", true,
                Constants.MIN_ALERT_VOLUME, FALLING, true, Notifications.vibratePattern);
        shadowOf(Looper.getMainLooper()).idle(); // runs the media player's prepared callback
    }

    private void settings(boolean shortDelay, boolean delay, boolean toMedium, String profile) {
        Pref.setBoolean(PREF, shortDelay);
        Pref.setBoolean(DELAY, delay);
        Pref.setBoolean(TO_MEDIUM, toMedium);
        PreferenceManager.getDefaultSharedPreferences(context()).edit().putString(PROFILE, profile).commit();
    }

    private void assertVolumes(String what, int[] minutes, float[] expected) {
        for (int i = 0; i < minutes.length; i++) {
            final Float volume = requestedVolume(minutes[i]);
            assertWithMessage(what + ": a volume is asked for at minute " + minutes[i]).that(volume).isNotNull();
            assertWithMessage(what + ": volume at minute " + minutes[i]).that(volume).isWithin(EPS).of(expected[i]);
        }
    }

    /** A low alert that overrides silent mode and uses the alarm stream, as new alerts do. */
    private static AlertType lowAlert() {
        final AlertType alert = new AlertType();
        alert.uuid = "fork-test-short-delay";
        alert.name = "fork test low";
        alert.above = false;
        alert.threshold = 85;
        alert.mp3_file = "default";
        alert.override_silent_mode = true;
        alert.force_speaker = true;
        alert.vibrate = false;
        alert.default_snooze = 10;
        return alert;
    }

    /**
     * The alarm stream step the real player set for a sounding of a low alert this many minutes after
     * it started, or NO_SOUND when the media player was given nothing to play.
     */
    private int playedSteps(int minute) {
        return playedSteps(lowAlert(), minute);
    }

    private int playedSteps(AlertType alert, int minute) {
        requestedSounds.clear();
        AlertPlayer.activeTag = "";
        AlertPlayer.getPlayer().volumeForThisAlert = -1;
        AlertPlayer.getPlayer().VibrateNotifyMakeNoise(context(), alert, "80", minute);
        shadowOf(Looper.getMainLooper()).idle(); // runs the media player's prepared callback
        if (requestedSounds.isEmpty()) return NO_SOUND;
        assertWithMessage("sounds requested at minute " + minute).that(requestedSounds).hasSize(1);
        return AlertPlayer.getPlayer().volumeForThisAlert;
    }

    /**
     * The exact volume upstream's glucose alert code asks the sound player for at this minute; 0 is
     * its "vibrate only" step (the player plays nothing at 0). Null when it asks for no sound at all
     * (the Vibrate only and Silent profiles).
     */
    private Float requestedVolume(int minute) {
        return requestedVolume(lowAlert(), minute);
    }

    private Float requestedVolume(AlertType alert, int minute) {
        final RecordingPlayer player = new RecordingPlayer();
        player.VibrateNotifyMakeNoise(context(), alert, "80", minute);
        assertWithMessage("sounds asked for at minute " + minute).that(player.volumes.size()).isAtMost(1);
        return player.volumes.isEmpty() ? null : player.volumes.get(0);
    }

    /** Upstream's player, unchanged except that it records the volume it is asked to play at. */
    private static final class RecordingPlayer extends AlertPlayer {
        final List<Float> volumes = new ArrayList<>();

        @Override
        protected synchronized void playFile(final Context ctx, final String fileName, final float volumeFrac, final boolean forceSpeaker,
                                             final boolean overrideSilentMode, final int priority, final String tag) {
            volumes.add(volumeFrac);
        }
    }

    /** The alarm stream step the player computes for a requested volume, from the player's own AudioManager. */
    private int alarmSteps(float volumeFrac) throws Exception {
        final int max = playerAudioManager().getStreamMaxVolume(AudioManager.STREAM_ALARM);
        assertWithMessage("alarm stream max volume").that(max).isGreaterThan(3); // 1/3, 2/3 and 1 must differ
        return (int) (max * volumeFrac);
    }

    /** The AudioManager the player took when it was constructed, possibly by another test class. */
    private AudioManager playerAudioManager() throws Exception {
        final Field field = AlertPlayer.class.getDeclaredField("manager");
        field.setAccessible(true);
        return (AudioManager) field.get(AlertPlayer.getPlayer());
    }

    private Context context() {
        return RuntimeEnvironment.application;
    }
}
