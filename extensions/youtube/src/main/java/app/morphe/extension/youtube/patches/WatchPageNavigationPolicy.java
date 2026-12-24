package app.morphe.extension.youtube.patches;

import app.morphe.extension.youtube.shared.PlayerType;

final class WatchPageNavigationPolicy {
    private WatchPageNavigationPolicy() {}

    // A maximized portrait watch page and its transition to/from the miniplayer.
    // Never force navigation during fullscreen, Shorts, PiP or keyboard input.
    static boolean keepVisible(boolean portrait, PlayerType player, boolean shorts, boolean keyboard) {
        return portrait && !shorts && !keyboard && (
                player == PlayerType.WATCH_WHILE_MAXIMIZED
                || player == PlayerType.WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED
        );
    }
}
