/**
 * Copyright 2026 Hoo-dles
 * https://github.com/hoo-dles/morphe-patches
 */

package app.morphe.patches.primevideo.ads

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

object EnterServerInsertedAdBreakStateFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf("Lcom/amazon/avod/fsm/Trigger;"),
    returnType = "V",
    name = "enter",
    definingClass = "Lcom/amazon/avod/media/ads/internal/state/ServerInsertedAdBreakState;"
)

object DoTriggerFingerprint : Fingerprint(
    returnType = "V",
    name = "doTrigger",
    definingClass = "Lcom/amazon/avod/fsm/StateBase;"
)


// On 3.0.470.1047 both chrome implementations provide the same seek overlays.
private val seekbarListenerTypes = setOf(
    "Lcom/amazon/video/sdk/stores/overlays/playerchrome/features/titlemetadata/TitleInfoPlaybackFeature\$TitleInfoSeekbarListener;",
    "Lcom/amazon/video/xp/features/impl/XPTitleInfoFeature\$TitleInfoSeekbarListener;",
)

internal object OnSeekPastUnwatchedAdFingerprint : Fingerprint(
    name = "onSeekPastUnwatchedAd",
    parameters = emptyList(),
    returnType = "V",
    custom = { _, classDef -> classDef.type in seekbarListenerTypes },
)

internal object OnSeekBehindUnwatchedAdFingerprint : Fingerprint(
    name = "onSeekBehindUnwatchedAd",
    parameters = emptyList(),
    returnType = "V",
    custom = { _, classDef -> classDef.type in seekbarListenerTypes },
)
