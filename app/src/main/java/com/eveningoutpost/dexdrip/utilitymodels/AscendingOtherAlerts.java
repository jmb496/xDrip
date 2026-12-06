package com.eveningoutpost.dexdrip.utilitymodels;

import static com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer.MAX_ASCENDING_MINUTES;
import static com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer.MAX_VIBRATING_MINUTES;
import static com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer.NODELAY_ASCENDING_INTERCEPT;
import static com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer.NODELAY_ASCENDING_SLOPE;

import android.content.Context;

import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserError;
import com.eveningoutpost.dexdrip.models.UserNotification;
import com.eveningoutpost.dexdrip.services.MissedReadingService;

/**
 * FORK FEATURE (jmb496/xDrip) - ascending volume for the missed reading and falling fast alerts.
 * <p>
 * The glucose alerts already have an "Ascending" volume profile: the alert replays every minute and
 * each replay is louder (see {@code AlertPlayer.VibrateNotifyMakeNoise}). This class gives the same
 * ramp, using the same formula and the same "delay 3 minutes" and "ascend to medium" settings (and
 * the fork's "Delay only 1 minute" switch, {@link AscendingShortDelay}), to two "other" alerts.
 * Where the two differ, the fork is the louder one: "ascend to medium" caps the
 * ramp only under the Ascending glucose profile (as upstream), and the Medium profile's flat 70% is
 * not applied (the fork ramp goes to full volume). Each alert has its own switch, off by default;
 * when it is off, or when the alert does not repeat often enough to ramp, this class changes nothing
 * and the stock behaviour is used unchanged.
 * <p>
 * Everything the fork needs lives here; the upstream files only call into it from one-line hooks
 * marked {@code FORK:}, plus one accepted modified upstream line (the {@code else if} in
 * {@code AlertPlayer.triggerSoundAndVibration}). See docs/fork/FORK-CHANGES.md before editing or
 * merging.
 */
public class AscendingOtherAlerts {

    private static final String TAG = "AscendingOtherAlerts";

    public static final String MISSED = "bg_missed_alerts";
    public static final String FALLING = "bg_fall_alert";

    /** Preference key of the per-alert switch, e.g. fork_ascending_bg_missed_alerts. */
    public static String prefKey(final String type) {
        return "fork_ascending_" + type;
    }

    /** How often the falling fast alert replays while it is ramping. */
    static final long FALLING_REPEAT_SEC = 60;

    /**
     * The ramp changes every minute. An alert that repeats less often skips most of the ramp and, with
     * the 3 minute delay, its first audible sounding comes later than stock would sound. Such an alert
     * keeps its stock behaviour.
     */
    static final long MAX_REPEAT_SEC_FOR_ASCENDING = 120;

    /**
     * A falling fast episode with no sounding for this long is over: the next drop is a new episode and
     * starts quiet. Missed reading has real end events (readings resume, swipe, snooze-all), so a long
     * gap there is a delayed wake-up (reboot, deep Doze) and the alert continues loud (D12 F12).
     */
    static final long EPISODE_IDLE_RESET_MS = 30 * Constants.MINUTE_IN_MS;

    /**
     * A falling fast replay overdue by more than this is not re-checked every minute any more: readings
     * are unclear, so the drop check is skipped. Each new reading and the stock 6 minute cap still run
     * the alert check (D12 F15).
     */
    static final long OVERDUE_GIVE_UP_MS = 10 * Constants.MINUTE_IN_MS;

    /** How long a dismissed falling fast alert stays quiet; the stock one-shot value. */
    static final long FALLING_DISMISSED_SEC = Integer.MAX_VALUE / 100000;

    /** PersistentStore keys of the current episode (public for the fork tests in other packages). */
    public static final String STORE_START = "fork-ascending-start-";
    public static final String STORE_LAST = "fork-ascending-last-";

    private static boolean isHandledType(final String type) {
        return MISSED.equals(type) || FALLING.equals(type);
    }

    /** True when the user switched ascending volume on for this alert. */
    public static boolean isEnabled(final String type) {
        return isHandledType(type) && Pref.getBooleanDefaultFalse(prefKey(type));
    }

    /** Seconds between soundings of this alert while it is active. */
    static long repeatIntervalSec(final Context context, final String type) {
        if (FALLING.equals(type)) return FALLING_REPEAT_SEC;
        return MissedReadingService.getOtherAlertReraiseSec(context, type);
    }

    /** True when this alert should ramp: switched on and repeating often enough to do so. */
    public static boolean applies(final Context context, final String type) {
        if (!isEnabled(type)) return false;
        // Without "re-raise" the missed reading alert repeats only after its snooze time.
        if (MISSED.equals(type) && !Pref.getBooleanDefaultFalse("bg_missed_alerts_enable_alerts_reraise")) return false;
        final long interval = repeatIntervalSec(context, type);
        return interval > 0 && interval <= MAX_REPEAT_SEC_FOR_ASCENDING;
    }

    /**
     * Re-raise time for the falling fast alert. Stock xDrip raises it once per drop; with ascending
     * switched on it replays every minute until the drop ends or the user dismisses it.
     */
    public static long fallingReraiseSec(final Context context, final long stockReraiseSec) {
        return applies(context, FALLING) ? FALLING_REPEAT_SEC : stockReraiseSec;
    }

    /** Hook: called every time one of these alerts sounds, before the sound is played. */
    public static void onAlertRaised(final Context context, final String type) {
        if (!applies(context, type)) return;
        final long now = JoH.tsl();
        long start = PersistentStore.getLong(STORE_START + type);
        final long last = PersistentStore.getLong(STORE_LAST + type);
        if (last != 0 && now < last && start != 0) {
            // The clock moved back (e.g. network time corrected it). Shift the episode back by the jump,
            // so the elapsed time as of the last sounding is kept: never quieter than that sounding.
            start -= last - now;
            PersistentStore.setLong(STORE_START + type, start);
            UserError.Log.d(TAG, "Clock moved back " + (last - now) + " ms; " + type + " episode shifted");
        }
        final boolean idle = FALLING.equals(type) && now - last > EPISODE_IDLE_RESET_MS;
        if (last == 0 || start == 0 || idle) {
            PersistentStore.setLong(STORE_START + type, now);
            UserError.Log.d(TAG, "New ascending episode for " + type);
        }
        PersistentStore.setLong(STORE_LAST + type, now);
    }

    /**
     * Hook: the volume to play this alert at. Returns {@code stockVolumeFrac} unchanged unless the
     * alert is ramping. A result of 0 means vibrate only, as in the first minutes of a glucose alert.
     * {@code vibrate} is the alert's "Vibrate on alert" setting: without vibration a vibrate-only step
     * would be silence, so the ramp starts at its first audible step instead (D12 F2). An audible step
     * below {@code stockVolumeFrac} plays at {@code stockVolumeFrac} while another alert's sound is
     * active, because playing it stops that sound (D19).
     */
    public static float adjustVolume(final Context context, final String type, final float stockVolumeFrac, final boolean vibrate) {
        if (!applies(context, type)) return stockVolumeFrac;
        if (stockVolumeFrac <= 0) return stockVolumeFrac; // stream muted: stock stays silent, so do we
        if (FALLING.equals(type) && higherPrioritySoundIsActive()) {
            // Never let the falling fast replay cut off a louder alarm that is playing or loading. No
            // sound this minute, and upstream's vibration gate (JoH.vibrateInternal) also drops the
            // falling fast vibration under that lock, so falling fast is fully quiet this minute; the
            // louder alarm is sounding, so the phone is not silent.
            UserError.Log.d(TAG, "Falling fast sound skipped while a higher-priority sound is active");
            return 0;
        }
        final long start = PersistentStore.getLong(STORE_START + type);
        if (start == 0) return stockVolumeFrac;
        // Rounded so that a replay due exactly one minute after the start counts as minute 1.
        final int minutes = (int) Math.max(0, (JoH.tsl() - start + 30 * Constants.SECOND_IN_MS) / Constants.MINUTE_IN_MS);
        final boolean delay = Pref.getBoolean("delay_ascending_3min", true);
        // Read once per sounding: the ramp and the vibration-off floor below must agree (D19).
        final boolean shortDelay = AscendingShortDelay.enabled(delay);
        // Upstream applies "Ascend to medium" only under the Ascending glucose profile (D12 F11).
        final boolean toMedium = Pref.getBooleanDefaultFalse("ascending_volume_to_medium") && AlertPlayer.isAscendingMode(context);
        float volume = rampVolume(minutes, delay, shortDelay, toMedium);
        if (volume <= 0 && !vibrate) {
            volume = rampVolume(AscendingShortDelay.firstAudibleMinute(shortDelay), delay, shortDelay, toMedium); // first audible step
        }
        final String activeTag = AlertPlayer.activeTag;
        if (volume > 0 && volume < stockVolumeFrac && !activeTag.isEmpty() && !activeTag.equals(type)) {
            // A quiet ramp step never replaces another alert's sound (D19): upstream's playFile stops
            // that sound for this one, so this sounding plays at the volume upstream would play it at.
            UserError.Log.d(TAG, type + " ascending minute " + minutes + " volume " + volume + " raised to stock " + stockVolumeFrac + ": " + activeTag + " sound is active");
            return stockVolumeFrac;
        }
        UserError.Log.d(TAG, type + " ascending minute " + minutes + " volume " + volume);
        return volume;
    }

    /**
     * The ramp at this minute: the glucose alerts' formula, then the "Delay only 1 minute" switch
     * (D19), which can only raise it, then the same limits again (at most full volume, at most 70%
     * with "Ascend to medium"). With that switch off this is exactly {@link #volumeFrac}. Reads no
     * settings: {@code shortDelay} is whether "Delay only 1 minute" is in force.
     */
    private static float rampVolume(final int minutes, final boolean delay, final boolean shortDelay, final boolean toMedium) {
        float volume = AscendingShortDelay.adjustVolume(volumeFrac(minutes, delay, toMedium), minutes, shortDelay);
        volume = Math.min(volume, 1);
        if (toMedium) {
            volume = Math.min(volume, 0.7f);
        }
        return volume;
    }

    /**
     * True while a higher-priority sound is playing or still loading (low/high glucose, persistent high,
     * predicted low, missed reading): upstream's own priority lock, set by {@code AlertPlayer.playFile}
     * before the sound is prepared. An alert that is merely active between its soundings does not count
     * (D12 F1): stock would sound there too.
     */
    private static boolean higherPrioritySoundIsActive() {
        return AlertPlayer.getPriority(AlertPlayer.activeTag) > AlertPlayer.getPriority(FALLING);
    }

    /**
     * The glucose alerts' ascending formula from {@code AlertPlayer.VibrateNotifyMakeNoise}. The
     * formula itself is a copy; when "to medium" applies is decided by the caller, under the same
     * profile condition as upstream. AscendingOtherAlertsTest pins the original's text (including that
     * condition) and fails if upstream changes it, so the two cannot drift apart unnoticed.
     */
    static float volumeFrac(final int minutesFromStart, final boolean delayAscending, final boolean toMedium) {
        float volumeFrac = (float) (minutesFromStart - MAX_VIBRATING_MINUTES) / (MAX_ASCENDING_MINUTES - MAX_VIBRATING_MINUTES);
        if (!delayAscending) {
            volumeFrac = (minutesFromStart * NODELAY_ASCENDING_SLOPE + NODELAY_ASCENDING_INTERCEPT);
        }
        volumeFrac = Math.max(volumeFrac, 0);
        volumeFrac = Math.min(volumeFrac, 1);
        if (toMedium) {
            volumeFrac = Math.min(volumeFrac, 0.7f);
        }
        return volumeFrac;
    }

    /**
     * Hook: the alert's condition is over. For missed reading this is MissedReadingService's
     * "no alert due" branch: readings resumed, all alerts snoozed, outside the alert's time window,
     * or more than 6 hours without a reading; the next missed reading alert starts quiet. A falling
     * fast episode is deliberately kept (until dismissed or 30 idle minutes): drops are often detected
     * on single readings, and restarting quiet each time would keep it from ever getting loud.
     */
    public static void onConditionCleared(final String type) {
        if (MISSED.equals(type)) endEpisode(type);
    }

    /** Forget the current episode; the next sounding starts quiet. */
    public static void endEpisode(final String type) {
        if (!isHandledType(type)) return;
        if (PersistentStore.getLong(STORE_START + type) == 0 && PersistentStore.getLong(STORE_LAST + type) == 0) return;
        UserError.Log.d(TAG, "Ascending episode ended for " + type);
        PersistentStore.setLong(STORE_START + type, 0);
        PersistentStore.setLong(STORE_LAST + type, 0);
    }

    /**
     * Hook: the user dismissed (swiped away) one of these alerts. The missed reading alert's own
     * snooze is handled by stock code; here the ramp restarts for its next sounding. A ramping falling
     * fast alert stops repeating until the drop ends, exactly as the stock one-shot alert would.
     */
    public static void onDismissed(final String type) {
        if (!isEnabled(type)) return;
        if (FALLING.equals(type)) {
            UserNotification.snoozeAlert(FALLING, FALLING_DISMISSED_SEC / 60);
        }
        endEpisode(type);
    }

    /**
     * Hook from the dismiss service for alerts stock code does not snooze on a swipe. {@code accepted}
     * is false for a swipe within the stock 2 second guard, which is ignored as stock ignores it.
     */
    public static void onSwiped(final String type, final boolean accepted) {
        if (accepted && FALLING.equals(type)) onDismissed(type);
    }

    /**
     * Hook: request code of an other alert's swipe (delete) PendingIntent. Upstream gives every other
     * alert request code 0, so all of them share one PendingIntent whose extras are those of the newest
     * post; with falling fast re-posting every minute, swiping another alert would reach the dismiss
     * service as falling fast and stop its ramp (D14). With either fork switch on, each alert type gets
     * its own non-zero code, so a swipe carries the swiped alert's own type and raise time. With both
     * switches off it returns upstream's 0. Gated on the switches, not {@link #applies}: per-type
     * intents are correct in every case; the gate exists only to keep stock behaviour byte-for-byte.
     */
    public static int deleteRequestCode(final String type) {
        if (!isEnabled(MISSED) && !isEnabled(FALLING)) return 0;
        final int code = type == null ? 1 : type.hashCode();
        return code == 0 ? 1 : code; // never the shared stock code
    }

    /**
     * Hook for the glucose alert timer: when the falling fast alert is ramping it needs a wake-up at
     * its next replay, as a glucose alert does. Returns Long.MAX_VALUE when no extra wake-up is needed.
     */
    public static long nextWakeTime(final Context context, final long now) {
        if (!applies(context, FALLING)) return Long.MAX_VALUE;
        if (!Pref.getBooleanDefaultFalse("falling_alert")) return Long.MAX_VALUE; // alert switched off
        if (Pref.getLong("alerts_disabled_until", 0) > now) return Long.MAX_VALUE; // all alerts snoozed
        final UserNotification active = UserNotification.GetNotificationByType(FALLING);
        if (active == null) return Long.MAX_VALUE;
        final long due = (long) active.timestamp;
        if (due - now > FALLING_REPEAT_SEC * Constants.SECOND_IN_MS) return Long.MAX_VALUE; // dismissed
        if (due < now - 2 * Constants.SECOND_IN_MS) {
            // Overdue: the last wake-up did not re-raise it (e.g. readings unclear, so the drop check
            // was skipped). Check again in a minute rather than spinning every second, and stop adding
            // wake-ups once it is long overdue: new readings and the stock timer take over (F15).
            if (now - due > OVERDUE_GIVE_UP_MS) return Long.MAX_VALUE;
            return now + FALLING_REPEAT_SEC * Constants.SECOND_IN_MS;
        }
        return Math.max(due, now + Constants.SECOND_IN_MS);
    }
}
