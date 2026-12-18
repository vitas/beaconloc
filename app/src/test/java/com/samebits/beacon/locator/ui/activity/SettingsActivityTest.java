package com.samebits.beacon.locator.ui.activity;

import static com.samebits.beacon.locator.testutil.TestApp.idle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.testutil.TestApp;
import com.samebits.beacon.locator.util.DialogBuilder;
import com.samebits.beacon.locator.util.PreferencesUtil;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SettingsActivityTest {

    private ActivityController<SettingsActivity> controller;
    private SettingsActivity activity;

    @Before
    public void setUp() {
        PreferencesUtil.clear(TestApp.get());
        controller = Robolectric.buildActivity(SettingsActivity.class).setup();
        activity = controller.get();
        idle();
    }

    @After
    public void tearDown() {
        controller.close();
    }

    @Test
    public void backgroundScan_isAMaterialSwitch() {
        View row = row("Enable background scan");
        CompoundButton button = row.findViewById(androidx.preference.R.id.switchWidget);
        assertTrue(String.valueOf(button), button instanceof MaterialSwitch);
        assertTrue(button.isChecked());

        row.performClick();
        idle();

        assertFalse(PreferencesUtil.isBackgroundScan(TestApp.get()));
        button = row("Enable background scan").findViewById(androidx.preference.R.id.switchWidget);
        assertFalse(button.isChecked());
        assertFalse("There is no interval without a background scan", row("Background scan interval").isEnabled());
    }

    @Test
    public void rows_startAtTheMargin() {
        View title = row("Sorting mode").findViewById(android.R.id.title);
        int[] place = new int[2];
        title.getLocationInWindow(place);

        assertEquals(dp(16), place[0]);
    }

    @Test
    public void titleBar_hasTheColorOfThePage() {
        Bitmap screen = draw(activity.getWindow().getDecorView());
        int page = MaterialColors.getColor(activity, android.R.attr.colorBackground, Color.TRANSPARENT);

        View titleBar = activity.findViewById(androidx.appcompat.R.id.action_bar_container);
        int[] place = new int[2];
        titleBar.getLocationInWindow(place);
        assertEquals("Title bar", hex(page),
                hex(screen.getPixel(screen.getWidth() - 2, place[1] + titleBar.getHeight() / 2)));
        assertEquals("Page", hex(page), hex(screen.getPixel(screen.getWidth() - 2, screen.getHeight() - 2)));
    }

    /** The title bars of the other screens have none either. */
    @Test
    public void titleBar_hasNoShadow() {
        assertEquals(0, activity.getSupportActionBar().getElevation(), 0);
    }

    @Test
    public void listOfChoices_looksLikeAMaterialDialog() {
        row("Sorting mode").performClick();
        idle();

        assertMaterialDialog(ShadowDialog.getLatestDialog());
    }

    @Test
    public void textField_looksLikeAMaterialDialog() {
        row("Region name").performClick();
        idle();

        assertMaterialDialog(ShadowDialog.getLatestDialog());
    }

    @Test
    public void messages_lookLikeAMaterialDialog() {
        AlertDialog dialog = (AlertDialog) DialogBuilder.createSimpleOkErrorDialog(activity, "Title", "Message");
        dialog.show();
        idle();

        assertMaterialDialog(dialog);
        assertEquals("OK is where the main button goes", "OK",
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).getText().toString());
    }

    /** Radio buttons in dialogs, text fields and group titles are all drawn in the accent color. */
    @Test
    public void accent_isThePrimaryColor() {
        int primary = MaterialColors.getColor(activity, androidx.appcompat.R.attr.colorPrimary, Color.TRANSPARENT);

        assertEquals(hex(primary), hex(MaterialColors.getColor(activity,
                androidx.appcompat.R.attr.colorAccent, Color.TRANSPARENT)));
        assertEquals(hex(primary), hex(MaterialColors.getColor(activity,
                androidx.appcompat.R.attr.colorControlActivated, Color.TRANSPARENT)));
    }

    /** A Material dialog is a raised surface with corners of 28dp. */
    private void assertMaterialDialog(Dialog dialog) {
        Bitmap picture = draw(dialog.getWindow().getDecorView());
        int middle = picture.getWidth() / 2;
        int left = firstPixel(picture, picture.getHeight() / 2, true);
        int top = firstPixel(picture, middle, false);

        int color = MaterialColors.getColor(activity, com.google.android.material.R.attr.colorSurfaceContainerHigh,
                Color.TRANSPARENT);
        assertEquals("Surface", hex(color), hex(picture.getPixel(middle, top + dp(4))));
        // The corner of a 28dp circle cuts the diagonal at 28 * (1 - 1 / sqrt 2) = 8.2dp.
        assertEquals("Outside the corner", 0, Color.alpha(picture.getPixel(left + dp(6), top + dp(6))));
        assertEquals("Inside the corner", hex(color), hex(picture.getPixel(left + dp(10), top + dp(10))));
    }

    private static int firstPixel(Bitmap picture, int line, boolean horizontal) {
        int i = 0;
        while (Color.alpha(horizontal ? picture.getPixel(i, line) : picture.getPixel(line, i)) < 255) {
            i++;
        }
        return i;
    }

    private static Bitmap draw(View view) {
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }

    private View row(String title) {
        RecyclerView list = activity.findViewById(androidx.preference.R.id.recycler_view);
        for (int i = 0; i < list.getChildCount(); i++) {
            TextView text = list.getChildAt(i).findViewById(android.R.id.title);
            if (title.contentEquals(text.getText())) {
                return list.getChildAt(i);
            }
        }
        throw new AssertionError("No row " + title);
    }

    private static String hex(int color) {
        return String.format("#%08X", color);
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                activity.getResources().getDisplayMetrics());
    }
}
