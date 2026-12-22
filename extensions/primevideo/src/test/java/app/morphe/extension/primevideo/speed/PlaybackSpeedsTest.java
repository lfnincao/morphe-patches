package app.morphe.extension.primevideo.speed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Locale;

import org.junit.Test;

public class PlaybackSpeedsTest {
    @Test
    public void coversEveryStepAndKeepsSlowPlayback() {
        final List<Float> speeds = PlaybackSpeeds.choices();
        assertEquals(22, speeds.size());
        assertEquals(0.75f, speeds.get(0), 0);
        for (int i = 0; i <= 20; i++) {
            assertEquals((100 + i * 5) / 100f, speeds.get(i + 1), 0);
        }
        assertTrue(speeds.containsAll(List.of(1.30f, 1.35f, 2f)));
    }

    @Test
    public void replacesTheTopBarStockFallbackForCustomRates() {
        final Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            assertEquals("1.05×", PlaybackSpeeds.label(1.05f, "1×"));
            assertEquals("1.30×", PlaybackSpeeds.label(1.30f, "1×"));
            assertEquals("1.35×", PlaybackSpeeds.label(1.35f, "1×"));
            assertEquals("1.95×", PlaybackSpeeds.label(1.95f, "1×"));
            assertEquals("1.25×", PlaybackSpeeds.label(1.25f, "1.25×"));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    public void preservesStockLabelsAndUsesTheLocaleForNewSpeeds() {
        final Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            assertEquals("1.30×", PlaybackSpeeds.label(1.30f, "Normal"));
            assertEquals("1.35×", PlaybackSpeeds.label(1.35f, "Normal"));
            assertEquals("Normal", PlaybackSpeeds.label(1f, "Normal"));
            Locale.setDefault(Locale.FRANCE);
            assertEquals("1,35×", PlaybackSpeeds.label(1.35f, "Normal"));
        } finally {
            Locale.setDefault(previous);
        }
    }
}
