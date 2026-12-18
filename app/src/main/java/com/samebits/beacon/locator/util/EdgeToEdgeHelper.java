package com.samebits.beacon.locator.util;

import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class EdgeToEdgeHelper {

    private EdgeToEdgeHelper() {
    }

    public static void enableAndApply(@NonNull AppCompatActivity activity, @NonNull View targetView) {
        EdgeToEdge.enable(activity);
        applySystemBarInsets(targetView);
    }

    public static void applySystemBarInsets(@NonNull View targetView) {
        final int initialLeft = targetView.getPaddingLeft();
        final int initialTop = targetView.getPaddingTop();
        final int initialRight = targetView.getPaddingRight();
        final int initialBottom = targetView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(targetView, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            view.setPadding(
                    initialLeft + insets.left,
                    initialTop + insets.top,
                    initialRight + insets.right,
                    initialBottom + insets.bottom
            );
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(targetView);
    }

    /**
     * Pads the view by the status bar and the sides, and passes the bottom inset on to the
     * children. For screens that end in a bottom navigation bar, which pads itself.
     */
    public static void applyTopAndSideInsets(@NonNull View targetView) {
        ViewCompat.setOnApplyWindowInsetsListener(targetView, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            view.setPadding(insets.left, insets.top, insets.right, 0);
            return windowInsets.inset(insets.left, insets.top, insets.right, 0);
        });
        ViewCompat.requestApplyInsets(targetView);
    }

    /**
     * Pads the root of a page with text fields by the status bar, the sides and the keyboard.
     * While there is no keyboard, the scrolling part of the page goes on under the navigation bar.
     */
    public static void applyFormInsets(@NonNull View root, @NonNull View page) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            int keyboard = windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            view.setPadding(bars.left, bars.top, bars.right, keyboard);
            return windowInsets.inset(bars.left, bars.top, bars.right, keyboard);
        });
        final int pageBottom = page.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(page, (view, windowInsets) -> {
            int navigationBar = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            view.setPadding(view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(),
                    pageBottom + navigationBar);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }
}
