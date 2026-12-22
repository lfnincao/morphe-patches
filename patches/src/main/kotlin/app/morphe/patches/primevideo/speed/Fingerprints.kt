/**
 * Copyright 2026 Hoo-dles
 * https://github.com/hoo-dles/morphe-patches
 */

package app.morphe.patches.primevideo.speed

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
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

private fun speedListInitializer(
    owner: String,
    field: String,
    listFactory: String = "Lkotlin/collections/CollectionsKt;->listOf([Ljava/lang/Object;)Ljava/util/List;",
) = Fingerprint(
    definingClass = owner,
    name = "<clinit>",
    parameters = emptyList(),
    returnType = "V",
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            smali = listFactory,
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, InstructionLocation.MatchAfterImmediately()),
        fieldAccess(
            opcode = Opcode.SPUT_OBJECT,
            smali = "${owner}->${field}:Ljava/util/List;",
            location = InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)

internal val playbackSpeedChoicesFingerprint = speedListInitializer(
    "Lcom/amazon/video/sdk/chrome/playbackfeature/v2/context/controllers/playbackspeed/model/PlaybackSpeedModel;",
    "SELECTABLE_SPEEDS",
)

internal val playbackSpeedProbeCandidatesFingerprint = speedListInitializer(
    "Lcom/amazon/avod/mpb/api/core/PlaybackSpeedProber;",
    "CANDIDATE_SPEEDS",
)

// The legacy playback engine emits speed support from AudioRenderer, not PlaybackSpeedProber.
internal val playbackSpeedAudioRendererCandidatesFingerprint = speedListInitializer(
    "Lcom/amazon/avod/media/playback/render/AudioRenderer;",
    "ALL_POSSIBLE_SPEEDS",
    listFactory = "Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;",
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

internal const val TOP_BAR_SPEED_VALUE =
    "Lcom/amazon/video/sdk/chrome/playbackfeature/v2/context/controllers/topbar/models/SpeedState;->speedValue:F"

internal object PlaybackSpeedTopBarLabelFingerprint : Fingerprint(
    definingClass = "Lcom/amazon/video/sdk/chrome/mobile/overlays/playerchrome/panels/toppanel/topbar/TopBarKt;",
    name = "TopBarIconButtonGroup",
    returnType = "V",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET,
            smali = TOP_BAR_SPEED_VALUE,
        ),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            smali = "Lcom/amazon/video/sdk/chrome/mobile/overlays/playbackspeed/SpeedLabelUtilsKt;->speedLabelResId(F)I",
            location = InstructionLocation.MatchAfterImmediately(),
        ),
        opcode(Opcode.MOVE_RESULT, InstructionLocation.MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            name = "stringResource",
            parameters = listOf("Landroidx/compose/runtime/Composer;", "I"),
            returnType = "Ljava/lang/String;",
            location = InstructionLocation.MatchAfterImmediately(),
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, InstructionLocation.MatchAfterImmediately()),
        opcode(Opcode.NEW_INSTANCE, InstructionLocation.MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            smali = "Ljava/lang/StringBuilder;-><init>()V",
            location = InstructionLocation.MatchAfterImmediately(),
        ),
        fieldAccess(
            opcode = Opcode.SGET,
            smali = "Lcom/amazon/video/player/ui/chrome/mobile/R\$string;->AV_MOBILE_ANDROID_PLAYER_SPEED:I",
            location = InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)
