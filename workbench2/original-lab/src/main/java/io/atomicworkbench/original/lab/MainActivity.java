package io.atomicworkbench.original.lab;

import android.app.Activity;
import android.app.ActivityManager;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Independent own-task controller; does not own system window geometry. */
public final class MainActivity extends Activity {
    private TextView info;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(20 * getResources().getDisplayMetrics().density);
        info = new TextView(this);
        info.setTextSize(16);
        root.addView(info);
        Button open = new Button(this);
        open.setText("打开独立测试任务");
        open.setOnClickListener(v -> openFixture(null));
        root.addView(open);
        Button bounds = new Button(this);
        bounds.setText("请求系统按指定尺寸新建任务");
        bounds.setOnClickListener(v -> openFixture(OwnTaskBackend.requestedBounds(this)));
        root.addView(bounds);
        Button resume = new Button(this);
        resume.setText("恢复已有测试任务");
        resume.setOnClickListener(v -> {
            if (!OwnTaskBackend.moveOwnToFront(this, FixtureActivity.class, -1))
                Toast.makeText(this,"没有可恢复的自有测试任务",Toast.LENGTH_SHORT).show();
        });
        root.addView(resume);
        Button check = new Button(this);
        check.setText("检查测试任务是否仍存在");
        check.setOnClickListener(v -> refresh());
        root.addView(check);
        setContentView(root);
        SafeContent.install(root, pad);
    }
    private void openFixture(Rect requested) {
        try {
            if (OwnTaskBackend.find(this, FixtureActivity.class, -1) != null) {
                Toast.makeText(this,"请先结束已有测试任务，或直接恢复它",Toast.LENGTH_SHORT).show();
                return;
            }
            Log.i(OwnTaskBackend.TAG, "OWN_LAUNCH_REQUEST origin="+getTaskId()
                    +" bounds="+requested);
            startActivity(OwnTaskBackend.fixtureIntent(this, requested),
                    OwnTaskBackend.launchOptions(requested).toBundle());
        } catch (RuntimeException e) {
            Log.i(OwnTaskBackend.TAG, "OWN_LAUNCH_REFUSED "+e.getClass().getSimpleName());
            Toast.makeText(this,"系统拒绝请求："+e.getClass().getSimpleName(),Toast.LENGTH_SHORT).show();
        }
    }
    @Override protected void onResume() {
        super.onResume(); refresh();
        Log.i(OwnTaskBackend.TAG,"HOST_RESUME task="+getTaskId());
    }
    private void refresh() {
        try {
            ActivityManager.AppTask task = OwnTaskBackend.find(this,FixtureActivity.class,-1);
            info.setText("原创实验 0.2｜自有任务控制\n宿主任务: "+getTaskId()
                    +"\n测试任务: "+(task==null?"不存在":task.getTaskInfo().taskId)
                    +"\n请求尺寸不代表系统接受。仅控制本实验的任务。");
        } catch (RuntimeException e) {
            info.setText("任务状态未知："+e.getClass().getSimpleName());
        }
    }
}
