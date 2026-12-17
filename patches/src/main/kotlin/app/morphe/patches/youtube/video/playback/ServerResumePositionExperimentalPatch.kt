/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.video.playback

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.patches.shared.misc.settings.preference.SwitchPreference
import app.morphe.patches.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import app.morphe.patches.shared.misc.spoof.CreateStreamingDataFingerprint
import app.morphe.patches.shared.misc.spoof.PlayerConfigBuilderFingerprint
import app.morphe.patches.youtube.misc.extension.sharedExtensionPatch
import app.morphe.patches.youtube.misc.settings.PreferenceScreen
import app.morphe.patches.youtube.misc.settings.settingsPatch
import app.morphe.patches.youtube.shared.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.video.information.onCreateHook
import app.morphe.patches.youtube.video.information.videoInformationPatch
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import java.lang.ref.WeakReference
import java.util.logging.Logger

private const val EXTENSION_CLASS =
    "Lapp/morphe/extension/youtube/patches/playback/ServerResumePositionPatch;"

private const val HOOK_METHOD_NAME = "patch_serverResumeOnPlayerResponse"

private const val INJECT_HOOK_METHOD_NAME = "patch_serverResumeSetStartPosition"

@Suppress("unused")
val serverResumePositionExperimentalPatch = bytecodePatch(
    name = "Server resume position (experimental)",
    description = "Experimental: when you skip to the next or previous video in a playlist, " +
        "it starts where you left off, from the watch history of the playlist page. " +
        "A position saved by Remember playback position takes precedence.",
) {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        videoInformationPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    lateinit var constructorRef: WeakReference<MutableMethod>
    lateinit var hookMethod: MutableMethod
    lateinit var injectHookMethod: MutableMethod
    lateinit var playerConfigFieldRef: FieldReference

    execute {
        PreferenceScreen.VIDEO.addPreferences(
            noTitleUnsortedPreferenceCategory(
                SwitchPreference("morphe_server_resume_playback_position_experimental", summary = true)
            )
        )

        // The constructor of the player response model builder receives the parsed /player response
        // proto of the app (p1). PlaybackStartPositionResolver later reads the resume position from
        // playerResponse.playerConfig.playbackStartConfig (PlayerConfig field 60102073) of that proto.
        // "Spoof video streams" replaces playerConfig in place further down in this same constructor,
        // so the app's original config must be read at the start of the method.
        CreateStreamingDataFingerprint.let {
            val playerResponseClass = it.method.parameterTypes.first().toString()
            // iget-object vX, p1, PlayerResponse->videoDetails
            val videoDetailsField = it.instructionMatches[2].fieldReference
            // iget-object vX, p1, PlayerResponse->playerConfig
            val playerConfigField = it.instructionMatches.last().fieldReference
            val videoDetailsClass = videoDetailsField.type
            val playerConfigClass = playerConfigField.type

            hookMethod = ImmutableMethod(
                it.classDef.type,
                HOOK_METHOD_NAME,
                listOf(ImmutableMethodParameter(playerResponseClass, null, null)),
                "V",
                AccessFlags.PRIVATE.value or AccessFlags.STATIC.value,
                null,
                null,
                MutableMethodImplementation(5),
            ).toMutable().apply {
                addInstructionsWithLabels(
                    0,
                    """
                        invoke-static { }, $EXTENSION_CLASS->isEnabled()Z
                        move-result v0
                        if-eqz v0, :exit
                        if-eqz p0, :exit

                        # Video id (videoDetails.videoId).
                        const/4 v2, 0x0
                        iget-object v1, p0, $videoDetailsField
                        if-eqz v1, :get_player_config
                        iget-object v2, v1, $videoDetailsClass->c:Ljava/lang/String;

                        :get_player_config
                        const/4 v3, 0x0
                        iget-object v1, p0, $playerConfigField
                        if-eqz v1, :call
                        invoke-virtual { v1 }, $playerConfigClass->toByteArray()[B
                        move-result-object v3

                        :call
                        invoke-static { v3, v2 }, $EXTENSION_CLASS->onAppPlayerConfig([BLjava/lang/String;)V

                        :exit
                        return-void
                    """
                )
            }
            it.classDef.methods.add(hookMethod)
            constructorRef = WeakReference(it.method)
            playerConfigFieldRef = playerConfigField

            // Puts the server position cached from the playlist page in
            // playerResponse.playerConfig.playbackStartConfig.startPosition, where the player reads the
            // start position of a video opened with a start time, so playlist navigation (which has no
            // start time) starts at the right position instead of seeking after the video started.
            val (createBuilderMethod, mergeFromMethod) = with(PlayerConfigBuilderFingerprint) {
                Pair(instructionMatches[2].methodReference, instructionMatches[4].methodReference)
            }
            val (castReference, buildMethod) = with(PlayerConfigBuilderFingerprint) {
                Pair(
                    (instructionMatches[5].instruction as ReferenceInstruction).reference
                        as com.android.tools.smali.dexlib2.iface.reference.TypeReference,
                    instructionMatches[6].methodReference,
                )
            }
            val castInstruction = if (castReference.type != buildMethod.definingClass) {
                "check-cast v4, $castReference"
            } else {
                "nop"
            }
            injectHookMethod = ImmutableMethod(
                it.classDef.type,
                INJECT_HOOK_METHOD_NAME,
                listOf(ImmutableMethodParameter(playerResponseClass, null, null)),
                "V",
                AccessFlags.PRIVATE.value or AccessFlags.STATIC.value,
                null,
                null,
                MutableMethodImplementation(7),
            ).toMutable().apply {
                addInstructionsWithLabels(
                    0,
                    """
                        invoke-static { }, $EXTENSION_CLASS->isEnabled()Z
                        move-result v0
                        if-eqz v0, :exit
                        if-eqz p0, :exit

                        # Video id (videoDetails.videoId).
                        iget-object v1, p0, $videoDetailsField
                        if-eqz v1, :exit
                        iget-object v1, v1, $videoDetailsClass->c:Ljava/lang/String;
                        if-eqz v1, :exit

                        iget-object v2, p0, $playerConfigField
                        if-eqz v2, :exit
                        invoke-virtual { v2 }, $playerConfigClass->toByteArray()[B
                        move-result-object v3
                        invoke-static { v1, v3 }, $EXTENSION_CLASS->getPlayerConfigWithStartPosition(Ljava/lang/String;[B)[B
                        move-result-object v3
                        if-eqz v3, :exit

                        # Parse the new player config, as "Spoof video streams" does.
                        sget-object v4, $playerConfigClass->a:$playerConfigClass
                        invoke-virtual { v4 }, $createBuilderMethod
                        move-result-object v4
                        $castInstruction
                        invoke-static { }, Lcom/google/protobuf/ExtensionRegistryLite;->getGeneratedRegistry()Lcom/google/protobuf/ExtensionRegistryLite;
                        move-result-object v5
                        invoke-virtual { v4, v3, v5 }, $mergeFromMethod
                        move-result-object v5
                        check-cast v5, $castReference
                        invoke-virtual { v5 }, $buildMethod
                        move-result-object v5
                        check-cast v5, $playerConfigClass
                        iput-object v5, p0, $playerConfigField

                        :exit
                        return-void
                    """
                )
            }
            it.classDef.methods.add(injectHookMethod)
        }

        // Debug log of the start position YouTube itself resolves (PlaybackStartPositionResolver).
        PlaybackStartPositionResolverFingerprint.method.apply {
            implementation!!.instructions.withIndex()
                .filter { (_, instruction) -> instruction.opcode == Opcode.RETURN_OBJECT }
                .map { (index, instruction) -> index to (instruction as OneRegisterInstruction).registerA }
                .asReversed()
                .forEach { (index, register) ->
                    addInstruction(
                        index,
                        "invoke-static/range { v$register .. v$register }, " +
                            "$EXTENSION_CLASS->onYouTubeStartPositionResolved(Ljava/lang/Long;)V",
                    )
                }
        }

        onCreateHook(EXTENSION_CLASS, "newVideoStarted")
    }

    // Inserted in finalize so the instruction indexes that "Spoof video streams" resolved in this
    // constructor during execute are not shifted before it uses them.
    finalize {
        constructorRef.get()!!.apply {
            val instructions = implementation!!.instructions.toList()
            // After the super constructor call, so the hook never runs on an uninitialized 'this'.
            val superInitIndex = instructions.indexOfFirst { instruction ->
                instruction.opcode == Opcode.INVOKE_DIRECT &&
                    ((instruction as ReferenceInstruction).reference as MethodReference).name == "<init>" &&
                    (instruction as Instruction35c).registerC == implementation!!.registerCount - 2
            }
            val insertIndex = if (superInitIndex >= 0) superInitIndex + 1 else 0

            // Right before the player config model is made from the player response, after
            // "Spoof video streams" replaced the player config.
            // iget-object vX, p1, PlayerResponse->playerConfig
            val playerConfigIndex = instructions.indexOfLast { instruction ->
                instruction.opcode == Opcode.IGET_OBJECT &&
                    (instruction as ReferenceInstruction).reference == playerConfigFieldRef &&
                    (instruction as com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction)
                        .registerB == implementation!!.registerCount - 1
            }
            if (playerConfigIndex > insertIndex) {
                // new-instance vX, PlayerConfigModel (before the player config is read).
                val injectIndex = if (instructions[playerConfigIndex - 1].opcode == Opcode.NEW_INSTANCE) {
                    playerConfigIndex - 1
                } else {
                    playerConfigIndex
                }
                addInstruction(
                    injectIndex,
                    "invoke-static/range { p1 .. p1 }, $injectHookMethod",
                )
            } else {
                Logger.getLogger(this::class.java.name).warning(
                    "Could not find where the player config model is made. The start position is not injected."
                )
            }

            addInstruction(
                insertIndex,
                "invoke-static/range { p1 .. p1 }, $hookMethod",
            )
        }
    }
}

/**
 * PlaybackStartPositionResolver: picks the start position of a video from the start time of its
 * navigation (watchEndpoint.startTimeSeconds), the client's saved position and the player response.
 */
internal object PlaybackStartPositionResolverFingerprint : app.morphe.patcher.Fingerprint(
    returnType = "Ljava/lang/Long;",
    parameters = listOf("L", "L", "L"),
    filters = listOf(
        app.morphe.patcher.string(
            "clientPlaybackStartPosition=",
            comparison = app.morphe.patcher.StringComparisonType.CONTAINS,
        ),
    ),
)
