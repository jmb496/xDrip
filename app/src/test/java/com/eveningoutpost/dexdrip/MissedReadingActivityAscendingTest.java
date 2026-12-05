package com.eveningoutpost.dexdrip;

import static com.google.common.truth.Truth.assertWithMessage;

import android.widget.CheckBox;

import androidx.preference.PreferenceManager;

import com.eveningoutpost.dexdrip.utilitymodels.AscendingOtherAlerts;
import com.eveningoutpost.dexdrip.utilitymodels.Pref;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

/**
 * FORK FEATURE (BMAD review F9, F16): the "Ascending volume" checkbox on the Missed Reading Alert
 * screen loads the stored switch, writes it back on close, and greys out with the other settings
 * when the alert is off. Same harness as {@code MissedReadingActivityTest}.
 * <p>
 * The screen reads the fork switch through {@code Pref} (bound to the first preference store it saw)
 * and writes it, like the stock settings, through the current app's preferences; each is set and
 * checked on the side it is used.
 */
public class MissedReadingActivityAscendingTest extends RobolectricTestWithConfig {

    private static final String FORK_KEY = AscendingOtherAlerts.prefKey(AscendingOtherAlerts.MISSED);
    private static final String ENABLED_KEY = "bg_missed_alerts";

    @Before
    @Override
    public void setUp() {
        super.setUp();
        xdrip.setContextAlways(RuntimeEnvironment.application); // force re-bind to current Robolectric app
        PreferenceManager.getDefaultSharedPreferences(xdrip.getAppContext()).edit().clear().commit();
        Pref.removeItem(FORK_KEY);
    }

    @After
    public void cleanUp() {
        Pref.removeItem(FORK_KEY);
    }

    @Test
    public void storedSwitchTicksTheCheckbox() {
        Pref.setBoolean(FORK_KEY, true);
        assertWithMessage("ascending volume checkbox with the switch stored on")
                .that(forkCheckBox(openActivity().get()).isChecked()).isTrue();
    }

    @Test
    public void closingStoresTheTickedCheckbox() {
        final ActivityController<MissedReadingActivity> controller = openActivity();
        forkCheckBox(controller.get()).setChecked(true);
        controller.destroy();
        assertWithMessage("stored switch after ticking and closing").that(storedBoolean(FORK_KEY)).isTrue();
    }

    @Test
    public void closingStoresTheUntickedCheckbox() {
        Pref.setBoolean(FORK_KEY, true);
        final ActivityController<MissedReadingActivity> controller = openActivity();
        forkCheckBox(controller.get()).setChecked(false);
        controller.destroy();
        assertWithMessage("stored switch after unticking and closing").that(storedBoolean(FORK_KEY)).isFalse();
    }

    @Test
    public void checkboxGreysOutWithTheMissedReadingAlert() {
        storeBoolean(ENABLED_KEY, false);
        final MissedReadingActivity activity = openActivity().get();
        assertWithMessage("ascending volume checkbox with the alert off")
                .that(forkCheckBox(activity).isEnabled()).isFalse();

        ((CheckBox) activity.findViewById(R.id.missed_reading_enable_alert)).setChecked(true);
        assertWithMessage("ascending volume checkbox after switching the alert on")
                .that(forkCheckBox(activity).isEnabled()).isTrue();
    }

    private ActivityController<MissedReadingActivity> openActivity() {
        return Robolectric.buildActivity(MissedReadingActivity.class).create();
    }

    private CheckBox forkCheckBox(MissedReadingActivity activity) {
        final CheckBox checkBox = activity.findViewById(R.id.fork_ascending_bg_missed_alerts);
        assertWithMessage("ascending volume checkbox").that(checkBox).isNotNull();
        return checkBox;
    }

    private void storeBoolean(String key, boolean value) {
        PreferenceManager.getDefaultSharedPreferences(xdrip.getAppContext()).edit().putBoolean(key, value).commit();
    }

    private boolean storedBoolean(String key) {
        return PreferenceManager.getDefaultSharedPreferences(xdrip.getAppContext()).getBoolean(key, false);
    }
}
