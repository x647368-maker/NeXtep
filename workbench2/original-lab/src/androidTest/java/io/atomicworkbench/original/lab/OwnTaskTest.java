package io.atomicworkbench.original.lab;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;

public class OwnTaskTest {
    private static Button find(View v, String label) {
        if (v instanceof Button && label.contentEquals(((Button)v).getText())) return (Button)v;
        if (v instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++) {
                Button b=find(g.getChildAt(i),label);
                if(b!=null)return b;
            }
        }
        return null;
    }
    @Test public void ownTasksRemainSeparateAndCanFinish() {
        Instrumentation i=InstrumentationRegistry.getInstrumentation();
        Context c=i.getTargetContext();
        MainActivity main=null;
        FixtureActivity fixture=null;
        try {
            main=(MainActivity)i.startActivitySync(new Intent(c,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            int origin=main.getTaskId();
            fixture=(FixtureActivity)i.startActivitySync(new Intent(c,FixtureActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("originTask",origin));
            assertNotEquals(origin,fixture.getTaskId());
            i.waitForIdleSync();
            FixtureActivity f=fixture;
            // A resumed Activity may still be covered by the launch transition or keyguard.
            // Never inject at an unfocused window, and never fall back to a synthetic View click.
            int[] xy = awaitTouchableButton(i, f, "点击计数");
            long t=SystemClock.uptimeMillis();
            MotionEvent down=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,xy[0],xy[1],0);
            down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            try {
                i.sendPointerSync(down);
                MotionEvent up=MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,xy[0],xy[1],0);
                up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                try { i.sendPointerSync(up); } finally { up.recycle(); }
            } finally { down.recycle(); }
            i.waitForIdleSync();
            i.runOnMainSync(()->{
                assertTrue(hasText(f.getWindow().getDecorView(),"点击: 1"));
                Button exit=find(f.getWindow().getDecorView(),"结束本测试任务");
                assertNotNull(exit); assertTrue(exit.performClick());
                assertTrue(f.isFinishing());
            });
            i.waitForIdleSync();
            assertFalse(main.isFinishing());
        } finally {
            if(fixture!=null){FixtureActivity f=fixture;i.runOnMainSync(f::finishAndRemoveTask);}
            if(main!=null){MainActivity m=main;i.runOnMainSync(m::finishAndRemoveTask);}
        }
    }
    @Test public void ownTaskBackendRoundTrip() {
        Instrumentation i=InstrumentationRegistry.getInstrumentation();
        Context c=i.getTargetContext();
        MainActivity main=null;
        FixtureActivity fixture=null;
        try {
            main=(MainActivity)i.startActivitySync(new Intent(c,MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            MainActivity host=main;
            android.graphics.Rect[] request=new android.graphics.Rect[1];
            i.runOnMainSync(()->request[0]=OwnTaskBackend.requestedBounds(host));
            fixture=(FixtureActivity)i.startActivitySync(
                    OwnTaskBackend.fixtureIntent(host,request[0]),
                    OwnTaskBackend.launchOptions(request[0]).toBundle());
            FixtureActivity f=fixture;
            int task=f.getTaskId(), origin=host.getTaskId();
            assertNotEquals(task,origin);
            i.runOnMainSync(()->{
                assertNotNull(OwnTaskBackend.find(f,FixtureActivity.class,task));
                assertNotNull(OwnTaskBackend.find(f,MainActivity.class,origin));
                assertNull(OwnTaskBackend.find(f,MainActivity.class,task));
            });
            tap(i,f,"点击计数");
            i.runOnMainSync(()->assertTrue(hasText(f.getWindow().getDecorView(),"点击: 1")));
            tap(i,f,"返回宿主（保留任务）");
            awaitTouchableButton(i,host,"恢复已有测试任务");
            tap(i,host,"恢复已有测试任务");
            awaitTouchableButton(i,f,"点击计数");
            assertEquals(task,f.getTaskId());
            assertFalse(f.isDestroyed());
            i.runOnMainSync(()->assertTrue(hasText(f.getWindow().getDecorView(),"点击: 1")));
            tap(i,f,"点击计数");
            i.runOnMainSync(()->assertTrue(hasText(f.getWindow().getDecorView(),"点击: 2")));
            tap(i,f,"结束本测试任务");
            awaitTouchableButton(i,host,"恢复已有测试任务");
            i.runOnMainSync(()->{
                assertEquals(origin,host.getTaskId());
                assertFalse(host.isFinishing());
                assertTrue(host.hasWindowFocus());
                assertNull(OwnTaskBackend.find(host,FixtureActivity.class,task));
                android.app.ActivityManager am=host.getSystemService(android.app.ActivityManager.class);
                assertNotNull(am);
                for(android.app.ActivityManager.AppTask own : am.getAppTasks()) {
                    android.app.ActivityManager.RecentTaskInfo info=own.getTaskInfo();
                    assertNotNull(info);
                    assertNotEquals("finished fixture must be absent by task ID",task,info.taskId);
                }
            });
            android.util.Log.i("AtomicOriginalLabTest","OWN_ROUND_TRIP_OK task="+task+" origin="+origin);
        } finally {
            if(fixture!=null){FixtureActivity f=fixture;i.runOnMainSync(f::finishAndRemoveTask);}
            if(main!=null){MainActivity m=main;i.runOnMainSync(m::finishAndRemoveTask);}
        }
    }
    private static void tap(Instrumentation i, android.app.Activity a, String label) {
        int[] xy=awaitTouchableButton(i,a,label);
        long t=SystemClock.uptimeMillis();
        MotionEvent down=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,xy[0],xy[1],0);
        down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
        try {
            i.sendPointerSync(down);
            MotionEvent up=MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,xy[0],xy[1],0);
            up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            try { i.sendPointerSync(up); } finally { up.recycle(); }
        } finally { down.recycle(); }
        i.waitForIdleSync();
    }
    private static int[] awaitTouchableButton(Instrumentation i, android.app.Activity f, String label) {
        long deadline=SystemClock.uptimeMillis()+10000;
        int[] xy=new int[2];
        int[] previous={Integer.MIN_VALUE,Integer.MIN_VALUE};
        int stable=0;
        while(SystemClock.uptimeMillis()<deadline) {
            boolean[] ready={false};
            i.runOnMainSync(()->{
                View decor=f.getWindow().getDecorView();
                Button b=find(decor,label);
                if(b==null || !f.hasWindowFocus() || !decor.hasWindowFocus()
                        || !b.isAttachedToWindow() || !b.isShown() || !b.isEnabled()
                        || b.getWidth()<=0 || b.getHeight()<=0) return;
                android.graphics.Rect visible=new android.graphics.Rect();
                if(!b.getLocalVisibleRect(visible) || visible.isEmpty()) return;
                b.getLocationOnScreen(xy);
                xy[0]+=visible.centerX();
                xy[1]+=visible.centerY();
                android.view.WindowInsets insets=decor.getRootWindowInsets();
                if(insets==null) return;
                android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
                android.graphics.Rect bounds=f.getWindowManager().getCurrentWindowMetrics().getBounds();
                if(xy[0]<bounds.left+bars.left || xy[0]>=bounds.right-bars.right
                        || xy[1]<bounds.top+bars.top || xy[1]>=bounds.bottom-bars.bottom) return;
                ready[0]=true;
            });
            if(ready[0] && xy[0]==previous[0] && xy[1]==previous[1]) stable++;
            else stable=0;
            if(ready[0] && stable>=2) {
                android.util.Log.i("AtomicOriginalLabTest","TOUCH_READY task="+f.getTaskId()
                        +" x="+xy[0]+" y="+xy[1]);
                return xy;
            }
            previous[0]=xy[0]; previous[1]=xy[1];
            SystemClock.sleep(250);
        }
        throw new AssertionError("Fixture never obtained a focused, stable, visible touch target");
    }
    private static boolean hasText(View v,String s) {
        if(v instanceof android.widget.TextView
            && ((android.widget.TextView)v).getText().toString().contains(s))return true;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int j=0;j<g.getChildCount();j++)if(hasText(g.getChildAt(j),s))return true;
        }
        return false;
    }
}
