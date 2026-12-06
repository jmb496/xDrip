package com.eveningoutpost.dexdrip.utilitymodels;

import static com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer.MAX_ASCENDING_MINUTES;
import static com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer.MAX_VIBRATING_MINUTES;

import com.eveningoutpost.dexdrip.models.UserError;

/**
 * FORK FEATURE (jmb496/xDrip) - "Delay only 1 minute" for the Ascending volume profile (D19).
 * <p>
 * With "Delay Ascending Volume" on, upstream vibrates for 3 minutes before an Ascending alert makes
 * any sound: 0, 0, 0, 1/3, 2/3, 1 at minutes 0 to 5. With this switch also on, the same three steps
 * come two minutes earlier: 0, 1/3, 2/3, 1 at minutes 0 to 3.
 * <p>
 * The switch can only raise a volume: the result is the larger of upstream's volume and the short
 * ramp, so the low/high alert it adjusts is never quieter than upstream would play that alert. Other
 * alerts that sound in the same moment follow upstream's priority rule from minute 1 (D19). It is
 * off by default, and it does nothing while "Delay Ascending Volume" is off. Upstream's own limits
 * (0 to 1, "Ascend to medium", the Medium profile) are applied after the hook and still hold.
 * <p>
 * Called from one line in {@code AlertPlayer.VibrateNotifyMakeNoise} marked {@code FORK:} (glucose
 * alerts) and from {@link AscendingOtherAlerts#adjustVolume} (the fork's ramp for missed reading and
 * falling fast). See docs/fork/FORK-CHANGES.md before editing or merging.
 */
public class AscendingShortDelay {

    private static final String TAG = "AscendingShortDelay";

    /** Preference key of the switch; off by default. */
    public static final String PREF = "fork_delay_ascending_1min";

    /** Upstream's "Delay Ascending Volume" switch; on by default. */
    static final String DELAY_PREF = "delay_ascending_3min";

    /** With the short delay only minute 0 is vibrate-only; upstream's delay has MAX_VIBRATING_MINUTES = 2. */
    static final int SHORT_VIBRATING_MINUTES = 0;

    /** True when the short delay is in force: its own switch and "Delay Ascending Volume" are both on. */
    public static boolean enabled() {
        return enabled(Pref.getBoolean(DELAY_PREF, true));
    }

    /** As {@link #enabled()}, for a caller that has already read "Delay Ascending Volume". */
    static boolean enabled(final boolean delayAscending) {
        return delayAscending && Pref.getBooleanDefaultFalse(PREF);
    }

    /**
     * Hook: the volume for a sounding {@code minutesFromStart} minutes into an Ascending alert.
     * Returns {@code stockVolumeFrac} untouched when the short delay is not in force, and never less
     * than it otherwise. The result is not limited to 0..1: the caller's own limits follow.
     */
    public static float adjustVolume(final float stockVolumeFrac, final int minutesFromStart) {
        final float volume = adjustVolume(stockVolumeFrac, minutesFromStart, enabled());
        if (limited(volume) > limited(stockVolumeFrac)) {
            // Only when the switch raised the ramp value; both values as limited to 0..1. This is the
            // value asked for here: upstream's "Ascend to medium", silent mode and phone call rules follow.
            UserError.Log.d(TAG, "Delay only 1 minute: minute " + minutesFromStart + " ramp value " + limited(stockVolumeFrac) + " raised to " + limited(volume) + " (before Ascend to medium, silent mode and phone call rules)");
        }
        return volume;
    }

    /**
     * The rule itself, reading no settings: {@code shortDelay} says whether the short delay is in
     * force. A caller that needs it more than once per sounding reads {@link #enabled()} once.
     */
    static float adjustVolume(final float stockVolumeFrac, final int minutesFromStart, final boolean shortDelay) {
        if (!shortDelay) return stockVolumeFrac;
        return Math.max(stockVolumeFrac, shortFrac(minutesFromStart));
    }

    private static float limited(final float volumeFrac) {
        return Math.min(Math.max(volumeFrac, 0), 1);
    }

    /**
     * Upstream's delay formula, moved two minutes earlier. Built from upstream's own constants, so
     * the step size stays upstream's; AscendingShortDelayTest pins them.
     */
    static float shortFrac(final int minutesFromStart) {
        return (float) (minutesFromStart - SHORT_VIBRATING_MINUTES) / (MAX_ASCENDING_MINUTES - MAX_VIBRATING_MINUTES);
    }

    /** The first minute of the delayed ramp that makes a sound: 1 with the short delay, 3 as upstream. */
    static int firstAudibleMinute(final boolean shortDelay) {
        return (shortDelay ? SHORT_VIBRATING_MINUTES : MAX_VIBRATING_MINUTES) + 1;
    }
}
