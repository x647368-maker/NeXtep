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
            int[] xy=new int[2];
            i.runOnMainSync(()->{
                Button b=find(f.getWindow().getDecorView(),"点击计数");
                assertNotNull(b);
                b.getLocationOnScreen(xy);
                xy[0]+=b.getWidth()/2; xy[1]+=b.getHeight()/2;
                assertTrue(b.isShown());
            });
            long t=SystemClock.uptimeMillis();
            MotionEvent down=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,xy[0],xy[1],0);
            MotionEvent up=MotionEvent.obtain(t,t+30,MotionEvent.ACTION_UP,xy[0],xy[1],0);
            try { i.sendPointerSync(down); i.sendPointerSync(up); }
            finally { down.recycle(); up.recycle(); }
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
