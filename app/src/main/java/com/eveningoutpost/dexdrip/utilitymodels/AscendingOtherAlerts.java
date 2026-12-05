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
 * ramp, using the same formula and the same "delay 3 minutes" and "ascend to medium" settings, to
 * two "other" alerts. Each alert has its own switch, off by default; when it is off, or when the
 * alert does not repeat often enough to ramp, this class changes nothing and the stock behaviour is
 * used unchanged.
 * <p>
 * Everything the fork needs lives here; the upstream files only call into it from one-line hooks
 * marked {@code FORK:}. See docs/fork/FORK-CHANGES.md before editing or merging.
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

    /** An episode with no sounding for this long is over even if no end was seen. */
    static final long EPISODE_IDLE_RESET_MS = 30 * Constants.MINUTE_IN_MS;

    /** How long a dismissed falling fast alert stays quiet; the stock one-shot value. */
    static final long FALLING_DISMISSED_SEC = Integer.MAX_VALUE / 100000;

    static final String STORE_START = "fork-ascending-start-";
    static final String STORE_LAST = "fork-ascending-last-";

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
        final long last = PersistentStore.getLong(STORE_LAST + type);
        if (last == 0 || now - last > EPISODE_IDLE_RESET_MS || PersistentStore.getLong(STORE_START + type) == 0) {
            PersistentStore.setLong(STORE_START + type, now);
            UserError.Log.d(TAG, "New ascending episode for " + type);
        }
        PersistentStore.setLong(STORE_LAST + type, now);
    }

    /**
     * Hook: the volume to play this alert at. Returns {@code stockVolumeFrac} unchanged unless the
     * alert is ramping. A result of 0 means vibrate only, as in the first minutes of a glucose alert.
     */
    public static float adjustVolume(final Context context, final String type, final float stockVolumeFrac) {
        if (!applies(context, type)) return stockVolumeFrac;
        if (stockVolumeFrac <= 0) return stockVolumeFrac; // stream muted: stock stays silent, so do we
        if (FALLING.equals(type) && glucoseAlarmIsSounding()) {
            // Never let the falling fast replay cut off a glucose alarm: vibrate only this minute.
            UserError.Log.d(TAG, "Falling fast sound skipped while a glucose alarm is active");
            return 0;
        }
        final long start = PersistentStore.getLong(STORE_START + type);
        if (start == 0) return stockVolumeFrac;
        // Rounded so that a replay due exactly one minute after the start counts as minute 1.
        final int minutes = (int) Math.max(0, (JoH.tsl() - start + 30 * Constants.SECOND_IN_MS) / Constants.MINUTE_IN_MS);
        final float volume = volumeFrac(minutes,
                Pref.getBoolean("delay_ascending_3min", true),
                Pref.getBooleanDefaultFalse("ascending_volume_to_medium"));
        UserError.Log.d(TAG, type + " ascending minute " + minutes + " volume " + volume);
        return volume;
    }

    private static boolean glucoseAlarmIsSounding() {
        if (AlertPlayer.getPriority(AlertPlayer.activeTag) > AlertPlayer.getPriority(FALLING)) return true;
        try {
            return com.eveningoutpost.dexdrip.models.ActiveBgAlert.currentlyAlerting();
        } catch (Exception e) {
            UserError.Log.e(TAG, "Could not check glucose alert state: " + e);
            return false;
        }
    }

    /**
     * The glucose alerts' ascending formula from {@code AlertPlayer.VibrateNotifyMakeNoise}, kept
     * identical. AscendingOtherAlertsTest pins its values and fails if upstream changes the original,
     * so the two cannot drift apart unnoticed.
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
     * Hook: the alert's condition is over. When readings resume, the next missed reading alert starts
     * quiet. A falling fast episode is deliberately kept (until dismissed or 30 idle minutes): drops are
     * often detected on single readings, and restarting quiet each time would keep it from ever
     * getting loud.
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
            // was skipped). Check again in a minute rather than spinning every second.
            return now + FALLING_REPEAT_SEC * Constants.SECOND_IN_MS;
        }
        return Math.max(due, now + Constants.SECOND_IN_MS);
    }
}
