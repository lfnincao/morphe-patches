/*
 * Copyright 2026 Morphe contributors.
 * GPL-3.0-only. See LICENSE and NOTICE.
 */

package app.morphe.extension.primevideo.speed;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@SuppressWarnings("unused")
public final class PlaybackSpeeds {
    private static final List<Float> CHOICES;

    static {
        final List<Float> choices = new ArrayList<>();
        choices.add(0.75f);
        for (int hundredths = 100; hundredths <= 200; hundredths += 5) {
            choices.add(hundredths / 100f);
        }
        CHOICES = Collections.unmodifiableList(choices);
    }

    private PlaybackSpeeds() {
    }

    public static List<Float> choices() {
        return CHOICES;
    }

    public static String label(float speed, String originalLabel) {
        if (speed == 0.75f || speed == 1f || speed == 1.25f || speed == 1.5f || speed == 2f) {
            return originalLabel;
        }
        final NumberFormat format = NumberFormat.getNumberInstance();
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(speed) + "×";
    }
}
