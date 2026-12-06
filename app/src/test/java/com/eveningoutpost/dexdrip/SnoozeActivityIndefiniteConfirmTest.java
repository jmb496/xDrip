package com.eveningoutpost.dexdrip;

import static com.google.common.truth.Truth.assertWithMessage;
import static org.robolectric.Shadows.shadowOf;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Looper;
import android.widget.Button;
import android.widget.NumberPicker;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceManager;

import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.utilitymodels.Constants;

import org.junit.Before;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowDialog;

/**
 * FORK GUARD (story 3.1, BMAD review of fork-2026.12.05): upstream #4875 makes "Disable alerts" with
 * "Until you re-enable" ask for confirmation. Checks through the real snooze screen that nothing is
 * disabled until the user confirms, that "No" leaves alerts on, that "Yes" disables them, and that a
 * finite time still applies at once without asking.
 */
public class SnoozeActivityIndefiniteConfirmTest extends RobolectricTestWithConfig {

    private static final SnoozeActivity.SnoozeType TYPE = SnoozeActivity.SnoozeType.LOW_ALERTS;

    private SnoozeActivity activity;

    @Before
    @Override
    public void setUp() {
        super.setUp();
        xdrip.setContextAlways(RuntimeEnvironment.application); // force re-bind to current Robolectric app
        prefs().edit().clear().commit();
        activity = Robolectric.buildActivity(SnoozeActivity.class).create().start().resume().visible().get();
    }

    @Test
    public void untilReenable_asksBeforeDisabling() {
        final Dialog picker = openPicker();
        chooseAndSet(picker, true);

        assertWithMessage("confirmation shown").that(ShadowDialog.getLatestDialog()).isInstanceOf(AlertDialog.class);
        assertWithMessage("low alerts disabled before confirming").that(disabledUntil()).isEqualTo(0L);
    }

    @Test
    public void untilReenable_no_leavesAlertsOn() {
        final Dialog picker = openPicker();
        chooseAndSet(picker, true);
        answer(DialogInterface.BUTTON_NEGATIVE);

        assertWithMessage("low alerts disabled after answering No").that(disabledUntil()).isEqualTo(0L);
    }

    @Test
    public void untilReenable_yes_disablesIndefinitely() {
        final Dialog picker = openPicker();
        chooseAndSet(picker, true);
        answer(DialogInterface.BUTTON_POSITIVE);

        assertWithMessage("low alerts disabled for years after answering Yes")
                .that(disabledUntil()).isGreaterThan(JoH.tsl() + 365 * Constants.DAY_IN_MS);
        assertWithMessage("picker closed").that(picker.isShowing()).isFalse();
    }

    @Test
    public void finiteTime_appliesWithoutAsking() {
        final Dialog picker = openPicker();
        chooseAndSet(picker, false);

        assertWithMessage("no confirmation for a finite time")
                .that(ShadowDialog.getLatestDialog()).isSameInstanceAs(picker);
        assertWithMessage("low alerts disabled for a finite time")
                .that(disabledUntil()).isGreaterThan(JoH.tsl());
        assertWithMessage("finite time is less than a day")
                .that(disabledUntil()).isLessThan(JoH.tsl() + Constants.DAY_IN_MS);
    }

    // ===== Helpers ===============================================================================

    private Dialog openPicker() {
        activity.findViewById(R.id.button_disable_low_alerts).performClick();
        idle();
        final Dialog picker = ShadowDialog.getLatestDialog();
        assertWithMessage("snooze picker").that(picker).isNotNull();
        return picker;
    }

    private void chooseAndSet(Dialog picker, boolean untilReenable) {
        final NumberPicker values = picker.findViewById(R.id.numberPicker1);
        if (untilReenable) values.setValue(values.getMaxValue());
        ((Button) picker.findViewById(R.id.button1)).performClick();
        idle();
    }

    private void answer(int which) {
        final AlertDialog confirm = (AlertDialog) ShadowDialog.getLatestDialog();
        confirm.getButton(which).performClick();
        idle();
    }

    private long disabledUntil() {
        return prefs().getLong(TYPE.getPrefKey(), 0);
    }

    private static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static SharedPreferences prefs() {
        return PreferenceManager.getDefaultSharedPreferences(xdrip.getAppContext());
    }
}
