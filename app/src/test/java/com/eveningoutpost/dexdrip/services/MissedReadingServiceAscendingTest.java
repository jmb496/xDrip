package com.eveningoutpost.dexdrip.services;

import static com.google.common.truth.Truth.assertWithMessage;

import android.content.Intent;
import android.preference.PreferenceManager;

import com.eveningoutpost.dexdrip.Home;
import com.eveningoutpost.dexdrip.RobolectricTestWithConfig;
import com.eveningoutpost.dexdrip.models.BgReading;
import com.eveningoutpost.dexdrip.models.JoH;
import com.eveningoutpost.dexdrip.models.UserNotification;
import com.eveningoutpost.dexdrip.utilitymodels.AlertPlayer;
import com.eveningoutpost.dexdrip.utilitymodels.AscendingOtherAlerts;
import com.eveningoutpost.dexdrip.utilitymodels.Constants;
import com.eveningoutpost.dexdrip.utilitymodels.PersistentStore;
import com.eveningoutpost.dexdrip.utilitymodels.Pref;
import com.eveningoutpost.dexdrip.utils.DexCollectionType;
import com.eveningoutpost.dexdrip.xdrip;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.shadows.ShadowSystemClock;

import java.lang.reflect.Method;
import java.time.Duration;

/**
 * FORK FEATURE (BMAD review F7): MissedReadingService's hook, through the real service. A pass with
 * no alert due ends a missed reading ramp, so the next missed reading alert starts quiet
 * (E02-REQ-07); a pass that raises the alert keeps the ramp going, so the hook must stay in the
 * "no alert due" branch (if a merge moved it above the check, the ramp would never get loud).
 * <p>
 * To reach the check the missed reading alert is on, the phone is a follower (no sensor needed) and
 * it has been up for more than 15 minutes. "No alert due" uses no reading at all (time since last
 * reading is 0); "alert due" uses one reading 40 minutes old, past the 30 minute threshold.
 */
public class MissedReadingServiceAscendingTest extends RobolectricTestWithConfig {

    private static final String MISSED = AscendingOtherAlerts.MISSED;
    private static final String COLLECTION_METHOD = DexCollectionType.DEX_COLLECTION_METHOD;
    private static final String[] PREFS = {"bg_missed_alerts", "bg_missed_minutes", "missed_readings_all_day",
            "alerts_disabled_until", AscendingOtherAlerts.prefKey(MISSED), "bg_missed_alerts_enable_alerts_reraise",
            "bg_missed_alerts_reraise_sec", COLLECTION_METHOD};

    @Before
    public void followerUpForSixteenMinutes() throws Exception {
        clean();
        Pref.setBoolean("bg_missed_alerts", true);
        Pref.setString("bg_missed_minutes", "30");
        Pref.setBoolean("missed_readings_all_day", true);
        DexCollectionType.setDexCollectionType(DexCollectionType.Follower);
        // BgReading.last() asks Home, which reads the app's own preferences and caches the answer.
        PreferenceManager.getDefaultSharedPreferences(xdrip.getAppContext()).edit()
                .putString(COLLECTION_METHOD, "Follower").commit();
        resetHomeFollowerCache();
        ShadowSystemClock.advanceBy(Duration.ofMinutes(16));
        assertWithMessage("precondition: up for 15 minutes").that(JoH.upForAtLeastMins(15)).isTrue();
    }

    @After
    public void cleanUp() throws Exception {
        clean();
        PreferenceManager.getDefaultSharedPreferences(xdrip.getAppContext()).edit().remove(COLLECTION_METHOD).commit();
        resetHomeFollowerCache();
        AlertPlayer.activeTag = ""; // set by the missed reading alert's sound; no completion callback runs
    }

    private void clean() {
        for (String key : PREFS) Pref.removeItem(key);
        AscendingOtherAlerts.endEpisode(MISSED);
        UserNotification.DeleteNotificationByType(MISSED);
        BgReading.deleteALL();
    }

    @Test
    public void readingsOkPassEndsTheMissedReadingEpisode() {
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + MISSED, JoH.tsl() - 8 * Constants.MINUTE_IN_MS);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + MISSED, JoH.tsl());

        runService();

        assertWithMessage("missed reading episode after a pass with no alert due")
                .that(PersistentStore.getLong(AscendingOtherAlerts.STORE_START + MISSED)).isEqualTo(0L);
    }

    @Test
    public void passThatRaisesTheAlertKeepsTheEpisode() {
        Pref.setBoolean(AscendingOtherAlerts.prefKey(MISSED), true);
        Pref.setBoolean("bg_missed_alerts_enable_alerts_reraise", true);
        Pref.setString("bg_missed_alerts_reraise_sec", "60");
        insertReading(JoH.tsl() - 40 * Constants.MINUTE_IN_MS);
        final long start = JoH.tsl() - 8 * Constants.MINUTE_IN_MS;
        PersistentStore.setLong(AscendingOtherAlerts.STORE_START + MISSED, start);
        PersistentStore.setLong(AscendingOtherAlerts.STORE_LAST + MISSED, JoH.tsl() - Constants.MINUTE_IN_MS);
        assertWithMessage("precondition: last reading 40 minutes ago")
                .that(BgReading.getTimeSinceLastReading()).isAtLeast(30 * Constants.MINUTE_IN_MS);

        runService();

        assertWithMessage("precondition: the pass raised the missed reading alert")
                .that(UserNotification.GetNotificationByType(MISSED)).isNotNull();
        assertWithMessage("missed reading episode start after a pass that raised the alert")
                .that(PersistentStore.getLong(AscendingOtherAlerts.STORE_START + MISSED)).isEqualTo(start);
    }

    private void runService() {
        Robolectric.setupService(MissedReadingService.class).onHandleIntent(new Intent());
    }

    private static void insertReading(long timestamp) {
        final BgReading bg = new BgReading();
        bg.calculated_value = 120.0;
        bg.raw_data = 120.0;
        bg.timestamp = timestamp;
        bg.save();
    }

    /** Home caches whether this phone is a follower; the reset is package-private for upstream's own tests. */
    private static void resetHomeFollowerCache() throws Exception {
        final Method reset = Home.class.getDeclaredMethod("resetFollowerCacheForTests");
        reset.setAccessible(true);
        reset.invoke(null);
    }
}
