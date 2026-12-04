package io.atomicworkbench.original.lab;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Original, independent experiment. Only starts its own fixture. */
public final class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(20 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        TextView info = new TextView(this);
        info.setText("原创实验 0.1\n宿主任务: " + getTaskId()
            + "\n仅测试自有任务；无 Root、Vector 或系统修改。\n打开测试任务后，可使用系统提供的小窗操作（若可用），然后点击计数、采样和退出。");
        info.setTextSize(17);
        root.addView(info);
        Button open = new Button(this);
        open.setText("打开独立测试任务");
        open.setOnClickListener(v -> startActivity(new Intent(this, FixtureActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("originTask", getTaskId())));
        root.addView(open);
        setContentView(root);
    }
}
