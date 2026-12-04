package io.atomicworkbench.original.lab;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Rect;
import android.util.Log;

/** Public Android API only. Exact same-app component and task ID checks. */
final class OwnTaskBackend {
    static final String TAG = "AtomicOriginalLab";
    static final String REQUEST = "requestedBounds";
    private OwnTaskBackend() {}

    static ActivityManager.AppTask find(Activity a, Class<?> root, int expectedId) {
        ActivityManager am = a.getSystemService(ActivityManager.class);
        if (am == null) return null;
        ComponentName wanted = new ComponentName(a, root);
        for (ActivityManager.AppTask task : am.getAppTasks()) {
            ActivityManager.RecentTaskInfo info = task.getTaskInfo();
            if (info != null && info.taskId >= 0
                    && (expectedId < 0 || info.taskId == expectedId)
                    && wanted.equals(info.baseActivity)
                    && info.baseIntent != null && wanted.equals(info.baseIntent.getComponent())) {
                return task;
            }
        }
        return null;
    }

    static Rect requestedBounds(Activity a) {
        Rect full = a.getWindowManager().getMaximumWindowMetrics().getBounds();
        int mx = full.width()/10, my = full.height()/10;
        return new Rect(full.left+mx, full.top+my,
                full.right-mx, full.top+full.height()*6/10);
    }

    static Intent fixtureIntent(Activity a, Rect requested) {
        Intent i = new Intent(a, FixtureActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("originTask", a.getTaskId());
        if (requested != null) i.putExtra(REQUEST, new Rect(requested));
        return i;
    }

    static ActivityOptions launchOptions(Rect requested) {
        ActivityOptions o = ActivityOptions.makeBasic();
        if (requested != null) o.setLaunchBounds(new Rect(requested));
        return o;
    }

    static boolean prepareOwnExit(FixtureActivity a, int origin) {
        int fixtureId = a.getTaskId();
        if (origin < 0 || origin == fixtureId || !a.isTaskRoot()) return false;
        try {
            if (find(a, FixtureActivity.class, fixtureId) == null) return false;
            // This is a request, not evidence that the host has actually resumed.
            if (!moveOwnToFront(a, MainActivity.class, origin)) return false;
            Log.i(TAG, "OWN_EXIT_RETURN_REQUEST task=" + fixtureId + " origin=" + origin);
            return true;
        } catch (RuntimeException e) {
            Log.i(TAG, "OWN_EXIT_RETURN_REFUSED " + e.getClass().getSimpleName());
            return false;
        }
    }

    // No retry, task creation fallback or global task manipulation.
    static boolean moveOwnToFront(Activity a, Class<?> root, int expectedId) {
        try {
            ActivityManager.AppTask task = find(a, root, expectedId);
            if (task == null) {
                Log.i(TAG, "OWN_FRONT_REFUSED missing_or_mismatched");
                return false;
            }
            int id = task.getTaskInfo().taskId;
            task.moveToFront();
            Log.i(TAG, "OWN_FRONT_REQUEST task=" + id + " root=" + root.getSimpleName());
            return true; // request only; focus and actual identity must be observed separately
        } catch (RuntimeException e) {
            Log.i(TAG, "OWN_FRONT_REFUSED " + e.getClass().getSimpleName());
            return false;
        }
    }
}
