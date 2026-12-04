package io.atomicworkbench.original.lab;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayDeque;
import java.util.UUID;

/** Actual OS activity in its own task. System controls its window; no synthetic task rendering. */
public final class FixtureActivity extends Activity {
    private static final String TAG = "AtomicOriginalLab";
    private final String instance = UUID.randomUUID().toString();
    private final ArrayDeque<String> evidence = new ArrayDeque<>();
    private String session;
    private int count, origin, creations;
    private TextView status;
    private long sampleTime = -1, sampleCpu;
    private int sampleThreads = -1;
    private boolean exiting;
    private Rect requested;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        origin = getIntent().getIntExtra("originTask", -1);
        requested = getIntent().getParcelableExtra(OwnTaskBackend.REQUEST, Rect.class);
        session = state == null ? UUID.randomUUID().toString() : state.getString("session");
        if (session == null) session = UUID.randomUUID().toString();
        if (state != null) {
            origin = state.getInt("origin", origin);
            count = state.getInt("count");
            creations = state.getInt("creations");
            String[] history = state.getStringArray("history");
            if (history != null) for (String line : history) append(line);
        }
        creations++;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(12 * getResources().getDisplayMetrics().density);
        status = new TextView(this);
        status.setTextSize(14);
        status.setTextIsSelectable(true);
        Button touch = button("点击计数", () -> { count++; record("TOUCH"); });
        Button sample = button("性能采样（两次点击）", this::sample);
        Button share = button("分享本实验记录", () -> {
            record("SHARE");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, String.join("\n", evidence));
            startActivity(Intent.createChooser(i, "分享实验记录"));
        });
        Button exit = button("结束本测试任务", () -> {
            // The OS does not guarantee that removing this task reveals its origin.
            // Explicitly request the exact own host first, while this fixture is foreground.
            if (!OwnTaskBackend.prepareOwnExit(this, origin)) {
                record("EXIT_REFUSED_IDENTITY_OR_HOST");
                return;
            }
            exiting = true;
            record("OWN_TASK_EXIT_REQUEST");
            try {
                finishAndRemoveTask();
            } catch (RuntimeException e) {
                exiting = false;
                record("EXIT_ERROR " + e.getClass().getSimpleName());
            }
        });
        Button back = button("返回宿主（保留任务）", () -> {
            if (origin < 0 || origin == getTaskId()) {
                record("OWN_RETURN_REFUSED"); return;
            }
            record("OWN_RETURN_REQUEST");
            if (!OwnTaskBackend.moveOwnToFront(this, MainActivity.class, origin))
                record("OWN_RETURN_REFUSED");
        });
        Button snapshot = button("记录实际窗口", () -> record("WINDOW_SNAPSHOT"));
        root.addView(touch); root.addView(back); root.addView(snapshot);
        root.addView(sample); root.addView(share); root.addView(exit);
        root.addView(status);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
        SafeContent.install(scroll, pad);
        record("CREATE");
    }
    private Button button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setOnClickListener(v -> action.run()); return b;
    }
    private void append(String line) {
        if (evidence.size() >= 64) evidence.removeFirst();
        evidence.addLast(line);
    }
    private void record(String event) {
        Rect b = getWindowManager().getCurrentWindowMetrics().getBounds();
        PowerManager p = getSystemService(PowerManager.class);
        int thermal = p == null ? -1 : p.getCurrentThermalStatus();
        String line = event + " t=" + SystemClock.elapsedRealtime() + " task=" + getTaskId()
            + " origin=" + origin + " display=" + getDisplay().getDisplayId()
            + " multi=" + isInMultiWindowMode() + " bounds=" + b.toShortString()
            + " requested=" + (requested == null ? "none" : requested.toShortString())
            + " count=" + count + " creations=" + creations + " session=" + session
            + " instance=" + instance + " thermalStatus=" + thermal;
        append(line); Log.i(TAG,line);
        if (status != null) status.setText("真实任务: " + getTaskId() + "\n点击: " + count
            + "\n窗口: " + b.toShortString() + "\n多窗: " + isInMultiWindowMode()
            + "\n重建次数: " + (creations-1) + "\n" + String.join("\n", evidence));
    }
    private int threads() {
        String[] ids = new File("/proc/self/task").list();
        return ids == null ? -1 : ids.length;
    }
    private void sample() {
        long now = SystemClock.elapsedRealtime(), cpu = Process.getElapsedCpuTime();
        int n = threads();
        if (sampleTime < 0) {
            sampleTime = now; sampleCpu = cpu; sampleThreads = n;
            record("SAMPLE_BEGIN threads=" + n);
        } else {
            long elapsed = now - sampleTime;
            if (elapsed < 1000) { record("SAMPLE_TOO_SHORT"); return; }
            record("SAMPLE_END elapsedMs=" + elapsed + " cpuMs=" + (cpu-sampleCpu)
                + " threadsStart=" + sampleThreads + " threadsEnd=" + n);
            sampleTime = -1;
        }
    }
    @Override protected void onResume() { super.onResume(); record("RESUME"); }
    @Override protected void onPause() { record("PAUSE"); super.onPause(); }
    @Override protected void onStop() { record("STOP"); super.onStop(); }
    @Override protected void onDestroy() {
        record(exiting ? "EXIT_DESTROY" : "DESTROY");
        super.onDestroy();
    }
    @Override public void onMultiWindowModeChanged(boolean mode, Configuration config) {
        super.onMultiWindowModeChanged(mode, config);
        record("MULTI_WINDOW_CHANGED");
    }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        if (status != null) {
            getWindow().getDecorView().requestApplyInsets();
            record("CONFIG_CHANGED");
        }
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (status != null) record(hasFocus ? "FOCUS_GAIN" : "FOCUS_LOSS");
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("session",session); out.putInt("origin",origin);
        out.putInt("count",count); out.putInt("creations",creations);
        out.putStringArray("history",evidence.toArray(new String[0]));
        super.onSaveInstanceState(out);
    }
}
