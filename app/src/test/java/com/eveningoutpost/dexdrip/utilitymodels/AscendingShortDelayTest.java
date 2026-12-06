package com.eveningoutpost.dexdrip.utilitymodels;

import static com.google.common.truth.Truth.assertWithMessage;

import android.content.Context;
import android.content.res.XmlResourceParser;

import com.eveningoutpost.dexdrip.R;
import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowLog;
import org.xmlpull.v1.XmlPullParser;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * FORK FEATURE tests: "Delay only 1 minute" for the Ascending volume profile (D19). The rule itself,
 * the switch on the settings screen, and a canary on the place of the hook in upstream's volume
 * code. What an alert actually plays is checked through the real player in
 * {@link AscendingShortDelayPlayerTest}. See docs/fork/FORK-CHANGES.md.
 */
public class AscendingShortDelayTest extends RobolectricTestWithConfig {

    private static final String PREF = AscendingShortDelay.PREF;
    private static final String DELAY = "delay_ascending_3min";
    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";
    private static final float EPS = 0.001f;

    private static final float[] STOCK_VOLUMES = {-0.667f, -0.3334f, 0f, 0.3333f, 0.5f, 0.6667f, 0.7f, 1f, 1.5f};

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
        Pref.removeItem(PREF);
        Pref.removeItem(DELAY);
    }

    private void bothOn() {
        Pref.setBoolean(PREF, true);
        Pref.setBoolean(DELAY, true);
    }

    // ---- E05-REQ-01: the short ramp ----

    @Test
    public void shortRampIsAThirdPerMinuteFromMinuteOne() {
        final float[] expected = {0f, 1f / 3, 2f / 3, 1f};
        for (int minute = 0; minute < expected.length; minute++) {
            assertWithMessage("short ramp at minute " + minute)
                    .that(AscendingShortDelay.shortFrac(minute)).isWithin(EPS).of(expected[minute]);
        }
    }

    /** "Otherwise the same" (D19): every step is upstream's delayed step of two minutes later. */
    @Test
    public void shortRampIsUpstreamsDelayRampTwoMinutesEarlier() {
        for (int minute = 0; minute <= 10; minute++) {
            final float limited = Math.min(Math.max(AscendingShortDelay.shortFrac(minute), 0), 1);
            assertWithMessage("short ramp at minute " + minute + " against upstream's ramp at minute " + (minute + 2))
                    .that(limited).isEqualTo(AscendingOtherAlerts.volumeFrac(minute + 2, true, false));
        }
    }

    @Test
    public void bothSwitchesOnRaiseTheVolumeToTheShortRamp() {
        bothOn();
        assertWithMessage("minute 0, upstream volume 0").that(AscendingShortDelay.adjustVolume(0f, 0)).isWithin(EPS).of(0f);
        assertWithMessage("minute 1, upstream volume below 0").that(AscendingShortDelay.adjustVolume(-1f / 3, 1)).isWithin(EPS).of(1f / 3);
        assertWithMessage("minute 2, upstream volume 0").that(AscendingShortDelay.adjustVolume(0f, 2)).isWithin(EPS).of(2f / 3);
        assertWithMessage("minute 3, upstream volume a third").that(AscendingShortDelay.adjustVolume(1f / 3, 3)).isWithin(EPS).of(1f);
    }

    // ---- E05-REQ-02 / INV-1: off by default, and off means the stock volume, untouched ----

    @Test
    public void theSwitchIsOffUntilTheOwnerTurnsItOn() {
        assertWithMessage("short delay in force with nothing set").that(AscendingShortDelay.enabled()).isFalse();
        assertWithMessage("first audible minute with nothing set (upstream's)").that(AscendingShortDelay.firstAudibleMinute(AscendingShortDelay.enabled())).isEqualTo(3);
    }

    @Test
    public void switchOffReturnsTheStockVolumeUntouched() {
        for (boolean delay : new boolean[]{true, false}) {
            Pref.setBoolean(DELAY, delay);
            Pref.setBoolean(PREF, false);
            for (int minute = -1; minute <= 10; minute++) {
                for (float stock : STOCK_VOLUMES) {
                    assertWithMessage("switch off, delay " + delay + ", minute " + minute + ", stock " + stock)
                            .that(AscendingShortDelay.adjustVolume(stock, minute)).isEqualTo(stock);
                }
            }
        }
    }

    // ---- E05-REQ-03: needs "Delay Ascending Volume" ----

    @Test
    public void delayAscendingVolumeOffMakesTheSwitchDoNothing() {
        Pref.setBoolean(PREF, true);
        Pref.setBoolean(DELAY, false);
        assertWithMessage("short delay in force with Delay Ascending Volume off").that(AscendingShortDelay.enabled()).isFalse();
        assertWithMessage("first audible minute with Delay Ascending Volume off").that(AscendingShortDelay.firstAudibleMinute(AscendingShortDelay.enabled())).isEqualTo(3);
        for (int minute = -1; minute <= 10; minute++) {
            for (float stock : STOCK_VOLUMES) {
                assertWithMessage("delay off, minute " + minute + ", stock " + stock)
                        .that(AscendingShortDelay.adjustVolume(stock, minute)).isEqualTo(stock);
            }
        }
    }

    @Test
    public void bothSwitchesOnMakeMinuteOneTheFirstAudibleMinute() {
        bothOn();
        assertWithMessage("short delay in force").that(AscendingShortDelay.enabled()).isTrue();
        assertWithMessage("first audible minute").that(AscendingShortDelay.firstAudibleMinute(AscendingShortDelay.enabled())).isEqualTo(1);
        assertWithMessage("volume at the first audible minute")
                .that(AscendingShortDelay.shortFrac(AscendingShortDelay.firstAudibleMinute(AscendingShortDelay.enabled()))).isGreaterThan(0f);
    }

    /** "Delay Ascending Volume" is on until the user turns it off, as upstream reads it. */
    @Test
    public void delayAscendingVolumeCountsAsOnWhenNeverSet() {
        Pref.setBoolean(PREF, true);
        assertWithMessage("short delay in force with only the new switch stored").that(AscendingShortDelay.enabled()).isTrue();
    }

    // ---- E05-REQ-04 / INV-2: the rule can only raise a volume ----

    @Test
    public void theRuleNeverLowersAVolume() {
        bothOn();
        for (int minute = -5; minute <= 20; minute++) {
            for (float stock : STOCK_VOLUMES) {
                assertWithMessage("minute " + minute + ", stock " + stock)
                        .that(AscendingShortDelay.adjustVolume(stock, minute)).isAtLeast(stock);
            }
        }
    }

    /** A clock that moved back gives negative minutes: no sound, as upstream (its 0 limit follows the hook). */
    @Test
    public void negativeMinutesStayAtOrBelowZero() {
        bothOn();
        assertWithMessage("minute -1, upstream volume -1").that(AscendingShortDelay.adjustVolume(-1f, -1)).isAtMost(0f);
    }

    /** The flag-taking forms read no settings: the caller's one reading of the switch decides. */
    @Test
    public void theRuleWithAGivenFlagIgnoresTheStoredSettings() {
        bothOn();
        assertWithMessage("volume with the flag off, switches on").that(AscendingShortDelay.adjustVolume(0f, 2, false)).isEqualTo(0f);
        assertWithMessage("first audible minute with the flag off, switches on").that(AscendingShortDelay.firstAudibleMinute(false)).isEqualTo(3);
        reset();
        assertWithMessage("volume with the flag on, switches off").that(AscendingShortDelay.adjustVolume(0f, 2, true)).isWithin(EPS).of(2f / 3);
        assertWithMessage("first audible minute with the flag on, switches off").that(AscendingShortDelay.firstAudibleMinute(true)).isEqualTo(1);
        assertWithMessage("in force for a caller that read the delay as off").that(AscendingShortDelay.enabled(false)).isFalse();
        Pref.setBoolean(PREF, true);
        assertWithMessage("in force for a caller that read the delay as on").that(AscendingShortDelay.enabled(true)).isTrue();
        assertWithMessage("in force for a caller that read the delay as off, switch on").that(AscendingShortDelay.enabled(false)).isFalse();
    }

    /** The hook leaves one debug line when, and only when, it makes a sounding louder. */
    @Test
    public void theHookLogsOnlyWhenItRaisesTheVolume() {
        bothOn();
        ShadowLog.clear();
        AscendingShortDelay.adjustVolume(0f, 0);        // minute 0: vibrate only either way
        AscendingShortDelay.adjustVolume(1f, 5);        // another profile, or the end of the ramp: already full
        AscendingShortDelay.adjustVolume(4f / 3, 6);    // above full both ways
        assertWithMessage("log lines when nothing got louder").that(ShadowLog.getLogsForTag("AscendingShortDelay")).isEmpty();
        AscendingShortDelay.adjustVolume(-1f / 3, 1);
        assertWithMessage("log lines after minute 1 was raised").that(ShadowLog.getLogsForTag("AscendingShortDelay")).hasSize(1);
        final String line = ShadowLog.getLogsForTag("AscendingShortDelay").get(0).msg;
        assertWithMessage("log line").that(line).contains("minute 1");
        assertWithMessage("log line").that(line).contains("ramp value 0.0 raised to 0.33");
        Pref.setBoolean(PREF, false);
        ShadowLog.clear();
        AscendingShortDelay.adjustVolume(-1f / 3, 1);
        assertWithMessage("log lines with the switch off").that(ShadowLog.getLogsForTag("AscendingShortDelay")).isEmpty();
    }

    // ---- E05-REQ-09: the switch on the settings screen ----

    @Test
    public void theSwitchSitsUnderDelayAscendingVolumeOffByDefault() throws Exception {
        String tag = null;
        String screen = null;
        String before = null;
        String dependency = null;
        boolean defaultValue = true;
        int title = 0;
        int summary = 0;
        int found = 0;
        final Deque<String> open = new ArrayDeque<>();     // keys of the open elements, "" without a key
        final Deque<String> previous = new ArrayDeque<>(); // per open element: key of its last child so far
        previous.push("");
        try (XmlResourceParser parser = context().getResources().getXml(R.xml.pref_notifications)) {
            for (int event = parser.getEventType(); event != XmlPullParser.END_DOCUMENT; event = parser.next()) {
                if (event == XmlPullParser.START_TAG) {
                    final String rawKey = parser.getAttributeValue(ANDROID_NS, "key");
                    final String key = rawKey == null ? "" : rawKey;
                    if (PREF.equals(key)) {
                        found++;
                        tag = parser.getName();
                        screen = open.peek();
                        before = previous.peek();
                        dependency = parser.getAttributeValue(ANDROID_NS, "dependency");
                        defaultValue = parser.getAttributeBooleanValue(ANDROID_NS, "defaultValue", true);
                        title = parser.getAttributeResourceValue(ANDROID_NS, "title", 0);
                        summary = parser.getAttributeResourceValue(ANDROID_NS, "summary", 0);
                    }
                    previous.pop();
                    previous.push(key);
                    open.push(key);
                    previous.push("");
                } else if (event == XmlPullParser.END_TAG) {
                    open.pop();
                    previous.pop();
                }
            }
        }
        assertWithMessage("settings with key " + PREF).that(found).isEqualTo(1);
        assertWithMessage("kind of setting").that(tag).isEqualTo("CheckBoxPreference");
        assertWithMessage("screen the switch is on").that(screen).isEqualTo("ascending_volume_settings");
        assertWithMessage("setting just above the switch").that(before).isEqualTo(DELAY);
        assertWithMessage("setting the switch is greyed out without").that(dependency).isEqualTo(DELAY);
        assertWithMessage("default of the switch").that(defaultValue).isFalse();
        assertWithMessage("title").that(title).isEqualTo(R.string.fork_delay_ascending_1min_title);
        assertWithMessage("summary").that(summary).isEqualTo(R.string.fork_delay_ascending_1min_summary);
        assertWithMessage("title text").that(context().getString(R.string.fork_delay_ascending_1min_title)).isEqualTo("Delay only 1 minute");
        assertWithMessage("summary text").that(context().getString(R.string.fork_delay_ascending_1min_summary)).contains("after 1 minute instead of 3");
    }

    // ---- INV-3: the hook and the upstream lines it relies on ----

    /**
     * Canary: the one-line hook in {@code AlertPlayer.VibrateNotifyMakeNoise} sits right after
     * upstream's no-delay block and right before upstream's 0..1 limits, and the upstream lines the
     * feature relies on are unchanged. If an upstream sync moves or rewrites them, this fails so the
     * hook is put back in the right place.
     */
    @Test
    public void glucoseHookSitsBetweenUpstreamsFormulaAndItsLimits() throws Exception {
        File source = new File("src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java");
        if (!source.exists()) source = new File("app/" + source.getPath());
        final String text = new String(Files.readAllBytes(source.toPath()), StandardCharsets.UTF_8);
        final List<String> lines = new ArrayList<>();
        for (String line : text.split("\n")) {
            if (!line.trim().isEmpty()) lines.add(line.trim());
        }
        int hook = -1;
        int hooks = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains("AscendingShortDelay.")) {
                hook = i;
                hooks++;
            }
        }
        assertWithMessage("lines of AlertPlayer that mention AscendingShortDelay").that(hooks).isEqualTo(1);
        assertWithMessage("the hook line").that(lines.get(hook))
                .startsWith("volumeFrac = AscendingShortDelay.adjustVolume(volumeFrac, minsFromStartPlaying); // FORK:");
        assertWithMessage("three lines above the hook").that(lines.get(hook - 3))
                .startsWith("if (!Pref.getBoolean(\"delay_ascending_3min\", true)) {");
        assertWithMessage("two lines above the hook").that(lines.get(hook - 2))
                .isEqualTo("volumeFrac = (minsFromStartPlaying * NODELAY_ASCENDING_SLOPE + NODELAY_ASCENDING_INTERCEPT);");
        assertWithMessage("line above the hook").that(lines.get(hook - 1)).isEqualTo("}");
        assertWithMessage("line below the hook").that(lines.get(hook + 1)).startsWith("volumeFrac = Math.max(volumeFrac, 0);");
        assertWithMessage("two lines below the hook").that(lines.get(hook + 2)).startsWith("volumeFrac = Math.min(volumeFrac, 1);");
        assertWithMessage("three lines below the hook").that(lines.get(hook + 3))
                .startsWith("if (Pref.getBooleanDefaultFalse(\"ascending_volume_to_medium\") && profile == ALERT_PROFILE_ASCENDING) {");
        assertWithMessage("four lines below the hook").that(lines.get(hook + 4))
                .startsWith("volumeFrac = Math.min(volumeFrac, (float) 0.7);");
        assertWithMessage("six lines below the hook").that(lines.get(hook + 6)).isEqualTo("if (profile == ALERT_PROFILE_MEDIUM) {");
        assertWithMessage("seven lines below the hook").that(lines.get(hook + 7)).isEqualTo("volumeFrac = (float) 0.7;");
        final String[] reliedOn = {
                "float volumeFrac = (float) (minsFromStartPlaying - MAX_VIBRATING_MINUTES) / (MAX_ASCENDING_MINUTES - MAX_VIBRATING_MINUTES);",
                // Other profiles start at the end of the ramp, which is what keeps the hook from changing them.
                "minsFromStartPlaying = MAX_ASCENDING_MINUTES;",
                "final static int MAX_VIBRATING_MINUTES = 2;",
                "final static int MAX_ASCENDING_MINUTES = 5;",
        };
        for (String line : reliedOn) {
            assertWithMessage("upstream AlertPlayer still contains: " + line).that(text.contains(line)).isTrue();
        }
    }
}
