package com.samebits.beacon.locator.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.util.TypedValue;

import androidx.appcompat.view.ContextThemeWrapper;
import androidx.core.graphics.ColorUtils;
import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.color.MaterialColors;
import com.samebits.beacon.locator.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ThemeTest {

    /** WCAG AA minimum for body text. */
    private static final double MIN_TEXT_CONTRAST = 4.5;

    private static final int[][] TEXT_ON_BACKGROUND = {
            {com.google.android.material.R.attr.colorOnPrimary, androidx.appcompat.R.attr.colorPrimary},
            {com.google.android.material.R.attr.colorOnPrimaryContainer,
                    com.google.android.material.R.attr.colorPrimaryContainer},
            {com.google.android.material.R.attr.colorOnSecondaryContainer,
                    com.google.android.material.R.attr.colorSecondaryContainer},
            {com.google.android.material.R.attr.colorOnSurface,
                    com.google.android.material.R.attr.colorSurfaceContainer},
            {com.google.android.material.R.attr.colorOnSurfaceVariant,
                    com.google.android.material.R.attr.colorSurfaceContainer},
            {com.google.android.material.R.attr.colorOnSurface,
                    com.google.android.material.R.attr.colorSurfaceBright},
            {com.google.android.material.R.attr.colorOnSurfaceVariant,
                    com.google.android.material.R.attr.colorSurfaceBright},
            {androidx.appcompat.R.attr.colorPrimary,
                    com.google.android.material.R.attr.colorSurfaceContainer},
            {androidx.appcompat.R.attr.colorPrimary,
                    com.google.android.material.R.attr.colorSurfaceBright},
            {androidx.appcompat.R.attr.colorError,
                    com.google.android.material.R.attr.colorSurfaceBright},
            {com.google.android.material.R.attr.colorOnSurfaceInverse,
                    com.google.android.material.R.attr.colorSurfaceInverse},
            {com.google.android.material.R.attr.colorPrimaryInverse,
                    com.google.android.material.R.attr.colorSurfaceInverse},
    };

    @Test
    @Config(qualifiers = "notnight")
    public void lightTheme_textIsReadableOnItsBackground() {
        assertTextIsReadable();
    }

    @Test
    @Config(qualifiers = "night")
    public void darkTheme_textIsReadableOnItsBackground() {
        assertTextIsReadable();
    }

    @Test
    @Config(qualifiers = "notnight")
    public void lightMode_usesLightSurfaces() {
        assertTrue(luminance(com.google.android.material.R.attr.colorSurfaceContainer) > 0.7);
    }

    @Test
    @Config(qualifiers = "night")
    public void darkMode_usesDarkSurfaces() {
        assertTrue(luminance(com.google.android.material.R.attr.colorSurfaceContainer) < 0.1);
    }

    @Test
    @Config(qualifiers = "notnight")
    public void lightTheme_platformTextAndIconsUseThePalette() {
        assertPlatformColorsAreOurs();
    }

    @Test
    @Config(qualifiers = "night")
    public void darkTheme_platformTextAndIconsUseThePalette() {
        assertPlatformColorsAreOurs();
    }

    /** The library gives these fixed, purple-tinted greys, whatever the palette is. */
    private static void assertPlatformColorsAreOurs() {
        Context theme = themed();
        String text = colorIn(theme, com.google.android.material.R.attr.colorOnSurface);
        String secondaryText = colorIn(theme, com.google.android.material.R.attr.colorOnSurfaceVariant);

        assertEquals(text, colorIn(theme, android.R.attr.textColorPrimary));
        assertEquals(text, colorIn(theme, android.R.attr.textColorAlertDialogListItem));
        assertEquals(secondaryText, colorIn(theme, android.R.attr.textColorSecondary));
        assertEquals("Icons", secondaryText, colorIn(theme, androidx.appcompat.R.attr.colorControlNormal));

        TypedValue titleBarTheme = new TypedValue();
        assertTrue(theme.getTheme().resolveAttribute(androidx.appcompat.R.attr.actionBarTheme, titleBarTheme, true));
        Context settingsTitleBar = new ContextThemeWrapper(theme, titleBarTheme.data);
        assertEquals("Back arrow in the settings", secondaryText,
                colorIn(settingsTitleBar, androidx.appcompat.R.attr.colorControlNormal));
    }

    private static String colorIn(Context theme, int attribute) {
        return String.format("#%08X", MaterialColors.getColor(theme, attribute, "ThemeTest"));
    }

    private static void assertTextIsReadable() {
        for (int[] pair : TEXT_ON_BACKGROUND) {
            double contrast = ColorUtils.calculateContrast(color(pair[0]), color(pair[1]));
            assertTrue(name(pair[0]) + " on " + name(pair[1]) + " is only " + contrast,
                    contrast >= MIN_TEXT_CONTRAST);
        }
    }

    private static double luminance(int attribute) {
        return ColorUtils.calculateLuminance(color(attribute));
    }

    private static int color(int attribute) {
        TypedValue value = new TypedValue();
        assertTrue("The theme does not define " + name(attribute),
                themed().getTheme().resolveAttribute(attribute, value, true));
        return value.data;
    }

    private static String name(int attribute) {
        return themed().getResources().getResourceEntryName(attribute);
    }

    private static Context themed() {
        return new ContextThemeWrapper(
                ApplicationProvider.getApplicationContext(), R.style.AppTheme_NoActionBar);
    }
}
