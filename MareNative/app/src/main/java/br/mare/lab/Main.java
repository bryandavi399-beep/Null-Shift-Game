package br.mare.lab;

import android.app.Activity;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.MotionEvent;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public final class Main extends Activity {
    static { System.loadLibrary("client"); }
    private static native void init(float density);
    private static native void draw(int width, int height);
    private static native void touch(float x, float y, int action);
    private static native void shutdown();
    private GLSurfaceView view;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        view = new GLSurfaceView(this);
        view.setEGLContextClientVersion(3);
        final float density = getResources().getDisplayMetrics().density;
        view.setRenderer(new GLSurfaceView.Renderer() {
            int width, height;
            public void onSurfaceCreated(GL10 gl, EGLConfig config) { init(density); }
            public void onSurfaceChanged(GL10 gl, int w, int h) { width = w; height = h; }
            public void onDrawFrame(GL10 gl) { draw(width, height); }
        });
        view.setOnTouchListener((v, e) -> {
            final float x = e.getX(), y = e.getY();
            final int action = e.getActionMasked();
            view.queueEvent(() -> touch(x, y, action));
            return true;
        });
        setContentView(view);
    }
    @Override protected void onPause() {
        view.queueEvent(Main::shutdown);
        view.onPause();
        super.onPause();
    }
    @Override protected void onResume() { super.onResume(); view.onResume(); }
}
