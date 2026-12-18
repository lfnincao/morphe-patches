/**
 * Copyright 2026 Hoo-dles
 * https://github.com/hoo-dles/morphe-patches
 */

package app.morphe.patches.primevideo.speed

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.primevideo.misc.extension.sharedExtensionPatch
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import app.morphe.patches.primevideo.shared.Constants

private const val SPEED_OPTIONS = "Lapp/morphe/extension/primevideo/speed/PlaybackSpeeds;"

@Suppress("unused")
val playbackSpeedPatch = bytecodePatch(
    name = "Enable speed control",
    description = "Enables the in-player speed menu and adds speeds from 1× to 2× in 0.05× steps.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(sharedExtensionPatch)

    execute {
        IsPlaybackSpeedFeatureEnabledFingerprint.method.returnEarly(true)

        IsPlaybackSettingsV2EnabledFingerprint.apply {
            val enableInstr = instructionMatches.last()
            val enableReg = enableInstr.getInstruction<OneRegisterInstruction>().registerA
            method.replaceInstruction(enableInstr.index, "const/4 v$enableReg, 0x1")
        }

        // The menu intersects its choices with the active engine's audio capabilities.
        // Give both engines the menu's candidates without bypassing their capability checks.
        listOf(
            playbackSpeedChoicesFingerprint,
            playbackSpeedProbeCandidatesFingerprint,
            playbackSpeedAudioRendererCandidatesFingerprint,
        ).forEach { fingerprint ->
            with(fingerprint) {
                val result = instructionMatches[1]
                val listRegister = result.getInstruction<OneRegisterInstruction>().registerA
                method.addInstructions(
                    result.index + 1,
                    """
                        invoke-static {}, $SPEED_OPTIONS->choices()Ljava/util/List;
                        move-result-object v$listRegister
                    """,
                )
            }
        }

        PlaybackSpeedLabelFingerprint.apply {
            val resourceId = instructionMatches[1].getInstruction<OneRegisterInstruction>().registerA
            val result = instructionMatches.last()
            val label = result.getInstruction<OneRegisterInstruction>().registerA
            if (resourceId == label || resourceId > 15 || label > 15) {
                throw PatchException("Unsupported Prime Video playback speed label registers")
            }
            // The resource ID is dead after stringResource. Use it to pass the
            // original Float parameter alongside the already localized label.
            method.addInstructions(
                result.index + 1,
                """
                    move/from16 v$resourceId, p0
                    invoke-static {v$resourceId, v$label}, $SPEED_OPTIONS->label(FLjava/lang/String;)Ljava/lang/String;
                    move-result-object v$label
                """,
            )
        }
    }
}
