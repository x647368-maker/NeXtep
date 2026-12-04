package io.atomicworkbench.original.lab;

import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;

/** Apply real system-bar and cutout insets, including Android 15 edge-to-edge. */
final class SafeContent {
    private SafeContent() {}
    static void install(View content, int padding) {
        content.setPadding(padding, padding, padding, padding);
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout());
            view.setPadding(padding + safe.left, padding + safe.top,
                    padding + safe.right, padding + safe.bottom);
            return insets;
        });
        content.requestApplyInsets();
    }
}
