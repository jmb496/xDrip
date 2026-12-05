package com.eveningoutpost.dexdrip.services;

import static com.google.common.truth.Truth.assertWithMessage;

import android.content.Intent;

import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserNotification;
import com.eveningoutpost.dexdrip.utilitymodels.AscendingOtherAlerts;
import com.eveningoutpost.dexdrip.utilitymodels.Notifications;
import com.eveningoutpost.dexdrip.utilitymodels.Pref;

import org.junit.After;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;

/**
 * FORK FEATURE: swiping away a ramping falling fast alert, through the real dismiss service,
 * stops its replays until the drop ends; with the switch off the stock path is unchanged.
 */
public class SnoozeOnDismissAscendingTest extends RobolectricTestWithConfig {

    private static final String FALLING = AscendingOtherAlerts.FALLING;

    @After
    public void cleanUp() {
        Pref.removeItem(AscendingOtherAlerts.prefKey(FALLING));
        Pref.removeItem("falling_alert");
        UserNotification.DeleteNotificationByType(FALLING);
        AscendingOtherAlerts.endEpisode(FALLING);
    }

    private void swipe(long shownForMs) {
        final Intent intent = new Intent();
        intent.putExtra("alertType", FALLING);
        intent.putExtra("raisedTimeStamp", JoH.tsl() - shownForMs);
        final SnoozeOnNotificationDismissService service = Robolectric.setupService(SnoozeOnNotificationDismissService.class);
        service.onHandleIntent(intent);
    }

    private long dueInSeconds() {
        final UserNotification n = UserNotification.GetNotificationByType(FALLING);
        assertWithMessage("falling fast alert record").that(n).isNotNull();
        return ((long) n.timestamp - JoH.tsl()) / 1000;
    }

    @Test
    public void swipeStopsReplaysAndRestartsTheRamp() {
        Pref.setBoolean("falling_alert", true);
        Pref.setBoolean(AscendingOtherAlerts.prefKey(FALLING), true);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        assertWithMessage("replay due before the swipe").that(dueInSeconds()).isAtMost(61L);

        swipe(10_000);

        assertWithMessage("replay due after the swipe").that(dueInSeconds()).isGreaterThan(3600L);

        // The drop ends and a new one starts: the alert sounds again.
        Notifications.DropAlert(RuntimeEnvironment.application, false);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        assertWithMessage("replay due during a new drop").that(dueInSeconds()).isAtMost(61L);
    }

    @Test
    public void swipeWithSwitchOffKeepsStockBehaviour() {
        Pref.setBoolean("falling_alert", true);
        Notifications.DropAlert(RuntimeEnvironment.application, true);
        final long before = dueInSeconds();
        swipe(10_000);
        assertWithMessage("stock alert record untouched by the swipe").that(Math.abs(dueInSeconds() - before)).isAtMost(1L);
    }
}
