package app.morphe.patches.youtube.layout.buttons.watchnav

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.literal
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patcher.util.getReference
import app.morphe.patches.shared.misc.settings.preference.SwitchPreference
import app.morphe.patches.youtube.layout.buttons.navigation.navigationBarPatch
import app.morphe.patches.youtube.misc.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.misc.settings.PreferenceScreen
import app.morphe.patches.youtube.misc.settings.settingsPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val EXTENSION = "Lapp/morphe/extension/youtube/patches/NavigationBarPatch;"
private const val PIVOT = "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;"
private const val SLIM = "Lcom/google/android/libraries/youtube/slimstatusbar/SlimStatusBar;"

/**
 * The new bottom bar controller renders visibility, translation, layout height and bottom UI
 * reservation together from three fields. Only override their reads in this rendering method.
 */
private object BottomBarRenderFingerprint : Fingerprint(
    returnType = "V",
    parameters = emptyList(),
    filters = listOf(
        literal(45724388L),
        literal(45794752L),
        methodCall(smali = "$SLIM->setTranslationY(F)V"),
        literal(45656796L),
        methodCall(smali = "Ljava/lang/Math;->max(FF)F")
    )
)

private object LegacyBarHideFingerprint : Fingerprint(
    returnType = "V",
    parameters = emptyList(),
    filters = listOf(
        methodCall(smali = "$PIVOT->setVisibility(I)V"),
        literal(45649805L)
    )
)

private object LegacyBarMoveFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("F", "Z"),
    filters = listOf(
        literal(45649805L),
        methodCall(smali = "$PIVOT->getHeight()I"),
        methodCall(smali = "$PIVOT->setTranslationY(F)V")
    )
)

@Suppress("unused")
val watchPageNavigationBarPatch = bytecodePatch(
    name = "Keep navigation bar on watch page (experimental)",
    description = "Keeps the bottom navigation bar visible on the portrait video watch page. " +
            "Fullscreen, Shorts and the separate feed auto-hide setting are unchanged. " +
            "Experimental; verified patch target: YouTube 21.35.448.",
    default = false
) {
    dependsOn(navigationBarPatch, settingsPatch, playerTypeHookPatch)
    compatibleWith(Compatibility(
        name = "YouTube",
        packageName = "com.google.android.youtube",
        apkFileType = ApkFileType.APK_REQUIRED,
        appIconColor = 0xFF0033,
        signatures = setOf(
            "5aad2bee6db95d17e05a08d7d1e64c10a1511879154483916b6ae6c7fd9cb0c6",
            "3d7a1223019aa39d9ea0e3436ab7c0896bfb4fb679f4de5fe7c23f326c8f994a"
        ),
        targets = listOf(AppTarget(version = "21.35.448", minSdk = 29))
    ))

    execute {
        PreferenceScreen.NAVIGATION.addPreferences(
            SwitchPreference("morphe_keep_navigation_bar_on_watch_page", summary = true)
        )

        BottomBarRenderFingerprint.method.apply {
            val original = instructions.toList()
            fun callIndex(name: String, excludedClass: String? = null): Int =
                original.indices.singleOrNull { index ->
                    original[index].getReference<MethodReference>()?.let {
                        it.name == name && it.definingClass != excludedClass
                    } == true
                } ?: throw PatchException("Unexpected watch navigation render call: $name")

            fun fieldAt(index: Int, type: String): FieldReference {
                val instruction = original.getOrNull(index)
                val field = instruction?.getReference<FieldReference>()
                if (instruction?.opcode != Opcode.IGET || field == null ||
                    field.definingClass != definingClass || field.type != type
                ) throw PatchException("Unexpected watch navigation render field: $type")
                return field
            }

            val visibility = fieldAt(callIndex("setVisibility") - 1, "I")
            val translation = fieldAt(callIndex("setTranslationY", SLIM) - 1, "F")
            val collapseIndex = original.indices.singleOrNull { index ->
                original[index].opcode == Opcode.IGET &&
                    original[index].getReference<FieldReference>()?.type == "F" &&
                    original.getOrNull(index + 1)?.opcode == Opcode.CONST_HIGH16 &&
                    original.getOrNull(index + 2)?.opcode == Opcode.SUB_FLOAT
            } ?: throw PatchException("Could not locate watch navigation collapse fraction")
            val collapse = fieldAt(collapseIndex, "F")
            if (collapse == translation) throw PatchException("Watch navigation fields overlap")

            val fields = mapOf(
                visibility to "watchNavigationVisibility(I)I",
                translation to "watchNavigationOffset(F)F",
                collapse to "watchNavigationOffset(F)F"
            )
            val reads = original.indices.filter { index ->
                original[index].opcode == Opcode.IGET &&
                    original[index].getReference<FieldReference>()?.let(fields::containsKey) == true
            }
            // Three reads of each field: drawing plus each version of the bottom UI height controller.
            if (fields.keys.any { field ->
                    reads.count { original[it].getReference<FieldReference>() == field } != 3
                }) throw PatchException("Unexpected watch navigation render field usage")

            reads.asReversed().forEach { index ->
                val register = (original[index] as TwoRegisterInstruction).registerA
                val hook = fields.getValue(original[index].getReference<FieldReference>()!!)
                addInstructions(index + 1, """
                    invoke-static/range { v$register .. v$register }, $EXTENSION->$hook
                    move-result v$register
                """)
            }
        }

        // The older controller is still in the same APK and can be selected by an account flag.
        // Its hide path updates both the view and the native height, so keep both consistent.
        LegacyBarHideFingerprint.method.apply {
            val original = instructions.toList()
            val visibilityIndex = original.indices.singleOrNull {
                original[it].getReference<MethodReference>()?.toString() == "$PIVOT->setVisibility(I)V"
            } ?: throw PatchException("Could not locate legacy navigation visibility")
            val heightIndex = original.indices.singleOrNull {
                original[it].getReference<MethodReference>()?.let { ref ->
                    ref.definingClass == definingClass && ref.returnType == "V" &&
                        ref.parameterTypes.map { type -> type.toString() } == listOf("I")
                } == true
            } ?: throw PatchException("Could not locate legacy navigation height")
            val visibilityRegister = (original[visibilityIndex] as FiveRegisterInstruction).registerD
            val heightRegister = (original[heightIndex] as FiveRegisterInstruction).registerD
            addInstructionsAtControlFlowLabel(heightIndex, """
                invoke-static/range { v$heightRegister .. v$heightRegister }, $EXTENSION->watchNavigationLegacyHeight(I)I
                move-result v$heightRegister
            """)
            addInstructions(visibilityIndex, """
                invoke-static/range { v$visibilityRegister .. v$visibilityRegister }, $EXTENSION->watchNavigationVisibility(I)I
                move-result v$visibilityRegister
            """)
        }
        LegacyBarMoveFingerprint.method.addInstructions(0, """
            invoke-static/range { p1 .. p1 }, $EXTENSION->watchNavigationOffset(F)F
            move-result p1
        """)
    }
}
