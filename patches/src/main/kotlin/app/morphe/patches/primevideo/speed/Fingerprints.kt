/**
 * Copyright 2026 Hoo-dles
 * https://github.com/hoo-dles/morphe-patches
 */

package app.morphe.patches.primevideo.speed

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation
import app.morphe.patcher.opcode
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode

object IsPlaybackSettingsV2EnabledFingerprint : Fingerprint(
    definingClass = "Lcom/amazon/video/sdk/stores/overlays/settings/PlaybackSettingsV2Config;",
    filters = listOf(
        string("playbackSettingsV2_isEnabled"),
        opcode(Opcode.CONST_4, InstructionLocation.MatchAfterImmediately())
    )
)

object IsPlaybackSpeedFeatureEnabledFingerprint : Fingerprint(
    definingClass = "Lcom/amazon/video/sdk/stores/overlays/settings/features/playbackspeed/store/PlaybackSpeedFeatureConfig;",
    name = "isPlaybackSpeedFeatureEnabled"
)

// 3.0.470.1047 initializes SELECTABLE_SPEEDS once in the class initializer.
internal object PlaybackSpeedChoicesFingerprint : Fingerprint(
    definingClass = "Lcom/amazon/video/sdk/chrome/playbackfeature/v2/context/controllers/playbackspeed/model/PlaybackSpeedModel;",
    name = "<clinit>",
    parameters = emptyList(),
    returnType = "V",
    filters = listOf(
        app.morphe.patcher.methodCall(
            opcode = Opcode.INVOKE_STATIC,
            smali = "Lkotlin/collections/CollectionsKt;->listOf([Ljava/lang/Object;)Ljava/util/List;",
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, InstructionLocation.MatchAfterImmediately()),
    ),
)

internal object PlaybackSpeedLabelFingerprint : Fingerprint(
    definingClass = "Lcom/amazon/video/sdk/chrome/mobile/overlays/playbackspeed/SpeedControlMenuKt;",
    name = "SpeedButton",
    parameters = listOf(
        "F", "Z", "Lkotlin/jvm/functions/Function0;", "Landroidx/compose/ui/Modifier;",
        "I", "I", "Landroidx/compose/runtime/Composer;", "I", "I",
    ),
    returnType = "V",
    filters = listOf(
        app.morphe.patcher.methodCall(
            opcode = Opcode.INVOKE_STATIC_RANGE,
            smali = "Lcom/amazon/video/sdk/chrome/mobile/overlays/playbackspeed/SpeedLabelUtilsKt;->speedLabelResId(F)I",
        ),
        opcode(Opcode.MOVE_RESULT, InstructionLocation.MatchAfterImmediately()),
        app.morphe.patcher.methodCall(
            opcode = Opcode.INVOKE_STATIC,
            name = "stringResource",
            parameters = listOf("Landroidx/compose/runtime/Composer;", "I"),
            returnType = "Ljava/lang/String;",
            location = InstructionLocation.MatchAfterImmediately(),
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, InstructionLocation.MatchAfterImmediately()),
    ),
)
