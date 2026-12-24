package app.morphe.extension.youtube.patches;

import app.morphe.extension.youtube.shared.PlayerType;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class WatchPageNavigationPolicyTest {
    @Test
    public void onlyPortraitWatchAndMiniplayerExpansionAreAffected() {
        for (PlayerType state : PlayerType.values()) {
            boolean expected = state == PlayerType.WATCH_WHILE_MAXIMIZED
                    || state == PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED;
            assertEquals(state.name(), expected, WatchPageNavigationPolicy.keepVisible(true, state, false, false));
        }
    }

    @Test
    public void landscapeShortsAndKeyboardKeepNativeBehavior() {
        for (PlayerType state : PlayerType.values()) {
            assertFalse(WatchPageNavigationPolicy.keepVisible(false, state, false, false));
            assertFalse(WatchPageNavigationPolicy.keepVisible(true, state, true, false));
            assertFalse(WatchPageNavigationPolicy.keepVisible(true, state, false, true));
        }
    }
}
