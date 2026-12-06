package com.eveningoutpost.dexdrip.utilitymodels;

import static com.google.common.truth.Truth.assertWithMessage;

import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.media.AudioManager;
import android.os.Looper;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.xdrip;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.shadows.ShadowMediaPlayer;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * FORK FEATURE tests: the two {@code AlertPlayer.triggerSoundAndVibration} hooks for ascending
 * volume on the other alerts (BMAD review F4), driven through the real player. They fail if the
 * volume hook is removed or moved above the minimum-volume floor, if a vibrate-only ramp step
 * releases another alarm's audio lock again (the D9 bug), or if the player stops passing the
 * alert's "Vibrate on alert" setting (D12 F2). See docs/fork/FORK-CHANGES.md.
 * <p>
 * The harness is the one {@code AlertPlayerSystemSoundTest} uses: the media player records each
 * sound it is given, and the alert overrides silent mode so the player plays at no less than the
 * minimum volume whatever the stream volume of the test device. The volume actually used is read
 * from {@code AlertPlayer.volumeForThisAlert}, which the player sets from the requested volume when
 * the media player is prepared: stock plays at the minimum volume (0.6) or the stream volume, so a
 * missing hook shows as a wrong volume even though one sound is still played.
 */
public class AscendingOtherAlertsPlayerTest extends RobolectricTestWithConfig {

    private static final String MISSED = AscendingOtherAlerts.MISSED;
    private static final String FALLING = AscendingOtherAlerts.FALLING;
    private static final String LOW_GLUCOSE = "low_glucose_level"; // priority 90, below missed reading's 95

    /** One entry per sound the media player was given. */
    private final List<String> requestedSounds = new ArrayList<>();
    private int alarmVolumeBefore;

    @Before
    public void recordEverySoundTheMediaPlayerIsGiven() throws Exception {
        // A low alarm stream, so stock would play at the 0.6 minimum: distinct from the ramp's 1/3 and 1.
        alarmVolumeBefore = playerAudioManager().getStreamVolume(AudioManager.STREAM_ALARM);
        playerAudioManager().setStreamVolume(AudioManager.STREAM_ALARM, 1, 0);
        ShadowMediaPlayer.setMediaInfoProvider(dataSource -> {
            requestedSounds.add("sound");
            return new ShadowMediaPlayer.MediaInfo(1000, 0);
        });
        AlertPlayer.activeTag = "";
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        Pref.setBoolean("bg_missed_alerts_enable_alerts_reraise", true);
        Pref.setString("bg_missed_alerts_reraise_sec", "60");
    }

    @After
    public void clearStateLeftForOtherTestClasses() throws Exception {
        ShadowMediaPlayer.resetStaticState();
        playerAudioManager().setStreamVolume(AudioManager.STREAM_ALARM, alarmVolumeBefore, 0);
        AlertPlayer.getPlayer().volumeBeforeAlert = -1; // no completion callback runs to reset these
        AlertPlayer.getPlayer().volumeForThisAlert = -1;
        AlertPlayer.activeTag = ""; // Cleared by a media player callback the test does not control
        Pref.removeItem(AscendingOtherAlerts.prefKey(MISSED));
        Pref.removeItem("bg_missed_alerts_enable_alerts_reraise");
        Pref.removeItem("bg_missed_alerts_reraise_sec");
        Pref.removeItem(AscendingOtherAlerts.prefKey(FALLING));
        Pref.removeItem("falling_alert");
        Pref.removeItem(AscendingShortDelay.PREF);
        Pref.removeItem("delay_ascending_3min");
        AscendingOtherAlerts.endEpisode(MISSED);
        AscendingOtherAlerts.endEpisode(FALLING);
    }

    /** INV-1 / D9: a vibrate-only ramp step plays nothing and leaves a low alarm's audio lock in place. */
    @Test
    public void vibrateOnlyStepPlaysNothingAndKeepsTheLowAlarmLock() {
        episodeStartedMinutesAgo(0);
        AlertPlayer.activeTag = LOW_GLUCOSE;

        triggerMissedReadingSound(true);

        assertWithMessage("sounds requested at minute 0 of the ramp").that(requestedSounds).isEmpty();
        assertWithMessage("audio lock after a vibrate-only ramp step").that(AlertPlayer.activeTag).isEqualTo(LOW_GLUCOSE);
    }

    /** The ramp's volume is what the player acts on: 9 minutes in, the alert sounds at full volume. */
    @Test
    public void rampAtFullVolumePlaysTheSound() throws Exception {
        episodeStartedMinutesAgo(9);

        triggerMissedReadingSound(true);

        assertWithMessage("sounds requested at minute 9 of the ramp").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used at minute 9").that(playedVolumeSteps()).isEqualTo(alarmSteps(1f));
    }

    /** D12 F2: with "Vibrate on alert" off, minute 0 is not silent; it plays at the first audible step. */
    @Test
    public void vibrationOffPlaysTheFirstAudibleStepInsteadOfSilence() throws Exception {
        episodeStartedMinutesAgo(0);

        triggerMissedReadingSound(false);

        assertWithMessage("sounds requested at minute 0 with vibration off").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used at minute 0 with vibration off").that(playedVolumeSteps()).isEqualTo(alarmSteps(1f / 3));
    }

    /**
     * D12 F1 through the real player: while a low alarm holds the speaker, a ramping falling fast replay
     * plays nothing and leaves the low alarm's audio lock in place, even 9 minutes into its ramp.
     */
    @Test
    public void fallingFastUnderALowAlarmPlaysNothingAndKeepsTheLock() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        episodeStartedMinutesAgo(FALLING, 9);
        AlertPlayer.activeTag = LOW_GLUCOSE;

        AlertPlayer.getPlayer().triggerSoundAndVibration(context(), true, "default", true,
                Constants.MIN_ALERT_VOLUME, FALLING, true, Notifications.vibratePattern);

        assertWithMessage("sounds requested for falling fast under a low alarm").that(requestedSounds).isEmpty();
        assertWithMessage("audio lock after the falling fast replay").that(AlertPlayer.activeTag).isEqualTo(LOW_GLUCOSE);
    }

    // ---- Epic 5 (D19): "Delay only 1 minute" through the real player ----

    /** E05-REQ-07: one minute in, the short ramp's first step is what the player plays (stock: 0.6; 3-minute delay: nothing). */
    @Test
    public void oneMinuteDelayPlaysAThirdAtMinuteOne() throws Exception {
        shortDelayOn();
        episodeStartedMinutesAgo(1);

        triggerMissedReadingSound(true);

        assertWithMessage("sounds requested at minute 1 with the 1-minute delay").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used at minute 1 with the 1-minute delay").that(playedVolumeSteps()).isEqualTo(alarmSteps(1f / 3));
    }

    /** E05-REQ-07: minute 0 is still vibrate only, and still leaves a low alarm's audio lock in place. */
    @Test
    public void oneMinuteDelayStillOnlyVibratesAtMinuteZero() {
        shortDelayOn();
        episodeStartedMinutesAgo(0);
        AlertPlayer.activeTag = LOW_GLUCOSE;

        triggerMissedReadingSound(true);

        assertWithMessage("sounds requested at minute 0 with the 1-minute delay").that(requestedSounds).isEmpty();
        assertWithMessage("audio lock after a vibrate-only step").that(AlertPlayer.activeTag).isEqualTo(LOW_GLUCOSE);
    }

    /** E05-REQ-08: with "Vibrate on alert" off, minute 0 plays the first audible step: 33%, not silence and not full volume. */
    @Test
    public void oneMinuteDelayWithVibrationOffPlaysAThirdAtMinuteZero() throws Exception {
        shortDelayOn();
        episodeStartedMinutesAgo(0);

        triggerMissedReadingSound(false);

        assertWithMessage("sounds requested at minute 0, 1-minute delay, vibration off").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used at minute 0, 1-minute delay, vibration off").that(playedVolumeSteps()).isEqualTo(alarmSteps(1f / 3));
    }

    /**
     * D19: a quiet ramp step never replaces another alert's sound. Missed reading outranks the low
     * alarm, so upstream stops the low alarm's sound for it: that sounding plays at stock volume
     * (the 0.6 minimum here), not at the ramp's 1/3.
     */
    @Test
    public void quietStepThatReplacesTheLowAlarmSoundPlaysAtStockVolume() throws Exception {
        shortDelayOn();
        episodeStartedMinutesAgo(1);
        AlertPlayer.activeTag = LOW_GLUCOSE;

        triggerMissedReadingSound(true);

        assertWithMessage("sounds requested at minute 1 under a low alarm's lock").that(requestedSounds).hasSize(1);
        assertWithMessage("alarm stream volume used at minute 1 under a low alarm's lock")
                .that(playedVolumeSteps()).isEqualTo(alarmSteps(Constants.MIN_ALARM_VOLUME));
        assertWithMessage("audio lock after the missed reading sounding").that(AlertPlayer.activeTag).isEqualTo(MISSED);
    }

    private void shortDelayOn() {
        Pref.setBoolean(AscendingShortDelay.PREF, true);
        Pref.setBoolean("delay_ascending_3min", true);
    }

    private void episodeStartedMinutesAgo(int minutes) {
        episodeStartedMinutesAgo(MISSED, minutes);
    }

    private void episodeStartedMinutesAgo(String type, int minutes) {
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + type, JoH.tsl() - minutes * Constants.MINUTE_IN_MS - 1000);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + type, JoH.tsl());
    }

    /** The volume step the player set for the alert, once the media player has been prepared. */
    private int playedVolumeSteps() {
        shadowOf(Looper.getMainLooper()).idle(); // runs the media player's prepared callback
        return AlertPlayer.getPlayer().volumeForThisAlert;
    }

    /** The alarm stream step the player computes for a requested volume, from the player's own AudioManager. */
    private int alarmSteps(float volumeFrac) throws Exception {
        final int max = playerAudioManager().getStreamMaxVolume(AudioManager.STREAM_ALARM);
        assertWithMessage("alarm stream max volume").that(max).isGreaterThan(3); // 1/3, 0.6 and 1 must differ
        return (int) (max * volumeFrac);
    }

    /** The AudioManager the player took when it was constructed, possibly by another test class. */
    private AudioManager playerAudioManager() throws Exception {
        final Field field = AlertPlayer.class.getDeclaredField("manager");
        field.setAccessible(true);
        return (AudioManager) field.get(AlertPlayer.getPlayer());
    }

    /** As {@code Notifications.OtherAlert} plays the missed reading alert, set to override silent mode. */
    private void triggerMissedReadingSound(boolean vibrate) {
        AlertPlayer.getPlayer().volumeForThisAlert = -1;
        AlertPlayer.getPlayer().triggerSoundAndVibration(context(), true, "default", true,
                Constants.MIN_ALARM_VOLUME, MISSED, vibrate, Notifications.vibratePattern);
    }

    private Context context() {
        return xdrip.getAppContext();
    }
}
