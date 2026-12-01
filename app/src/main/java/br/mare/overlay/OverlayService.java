package br.mare.overlay;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.input.InputManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public final class OverlayService extends Service {
    private static final String STOP = "br.mare.overlay.STOP", CHANNEL = "overlay";
    private static final int MINT = 0xff84f5d4, INK = 0xff122934;
    private WindowManager windows;
    private SharedPreferences prefs;
    private ImageButton bubble;
    private LinearLayout panel;
    private Layer layer;
    private WindowManager.LayoutParams bubblePos, panelPos, visualPos;
    private boolean bright, night, aim;
    private int dp(float x) { return Math.round(getResources().getDisplayMetrics().density*x); }
    private GradientDrawable shape(int color,int radius) {
        GradientDrawable s=new GradientDrawable();
        s.setColor(color); s.setCornerRadius(dp(radius)); s.setStroke(dp(1),MINT);
        return s;
    }
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onCreate() {
        super.onCreate();
        windows=getSystemService(WindowManager.class);
        prefs=getSharedPreferences("overlay",MODE_PRIVATE);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel(CHANNEL,"Menu Maré",NotificationManager.IMPORTANCE_LOW));
    }
    @Override public int onStartCommand(Intent intent,int flags,int id) {
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,OverlayService.class).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification note=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.mare)
            .setContentTitle("Maré Client ativo").setContentText("Toque na bolinha para abrir o menu.")
            .addAction(new Notification.Action.Builder(null,"Encerrar",stop).build()).setOngoing(true).build();
        if(Build.VERSION.SDK_INT>=34) startForeground(1,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1,note);
        if ((intent!=null && STOP.equals(intent.getAction())) || !Settings.canDrawOverlays(this)) {
            stopSelf(); return START_NOT_STICKY;
        }
        if (bubble==null) {
            try { build(); } catch (WindowManager.BadTokenException | SecurityException e) { stopSelf(); }
        }
        return START_NOT_STICKY;
    }
    private WindowManager.LayoutParams params(int w,int h,int extraFlags) {
        return new WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|extraFlags,
            PixelFormat.TRANSLUCENT);
    }
    private void build() {
        bright=prefs.getBoolean("bright",false);
        night=prefs.getBoolean("night",false);
        aim=prefs.getBoolean("aim",false);
        layer=new Layer(this);
        visualPos=params(-1,-1,WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        if(Build.VERSION.SDK_INT>=30)
            visualPos.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        visualPos.gravity=Gravity.CENTER;
        visualPos.alpha=.65f;
        if(Build.VERSION.SDK_INT>=31) visualPos.alpha=Math.min(visualPos.alpha,
            getSystemService(InputManager.class).getMaximumObscuringOpacityForTouch()*.9f);
        windows.addView(layer,visualPos);
        bubble=new ImageButton(this);
        bubble.setBackground(shape(INK,28)); bubble.setImageResource(R.drawable.mare);
        bubble.setPadding(dp(5),dp(5),dp(5),dp(5));
        bubble.setContentDescription("Abrir ou recolher Maré Client");
        bubblePos=params(dp(52),dp(52),0);
        bubblePos.gravity=Gravity.TOP|Gravity.LEFT;
        bubblePos.x=prefs.getInt("x",dp(12)); bubblePos.y=prefs.getInt("y",dp(82));
        bubble.setOnClickListener(v->{ if(panel==null) showPanel(); else hidePanel(); });
        bubble.setOnTouchListener(new View.OnTouchListener(){
            float startX,startY; int ox,oy; boolean dragged;
            final int slop=ViewConfiguration.get(OverlayService.this).getScaledTouchSlop();
            public boolean onTouch(View v,MotionEvent e) {
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        startX=e.getRawX(); startY=e.getRawY(); ox=bubblePos.x; oy=bubblePos.y; dragged=false;return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx=e.getRawX()-startX, dy=e.getRawY()-startY;
                        if(Math.hypot(dx,dy)>slop) dragged=true;
                        if(dragged){bubblePos.x=ox+Math.round(dx);bubblePos.y=oy+Math.round(dy);move();}
                        return true;
                    case MotionEvent.ACTION_UP:
                        if(!dragged) v.performClick();
                        else prefs.edit().putInt("x",bubblePos.x).putInt("y",bubblePos.y).apply();
                        return true;
                    default: return true;
                }
            }
        });
        windows.addView(bubble,bubblePos); move(); refresh();
    }
    private Point size() {
        if(Build.VERSION.SDK_INT>=30) {
            Rect r=windows.getCurrentWindowMetrics().getBounds();
            return new Point(r.width(),r.height());
        }
        Point p=new Point(); windows.getDefaultDisplay().getRealSize(p); return p;
    }
    private int clamp(int v,int limit){return Math.max(0,Math.min(v,limit));}
    private void move(){
        Point sz=size();
        bubblePos.x=clamp(bubblePos.x,sz.x-bubblePos.width);
        bubblePos.y=clamp(bubblePos.y,sz.y-bubblePos.height);
        windows.updateViewLayout(bubble,bubblePos);
        if(panel!=null){
            panelPos.x=clamp(bubblePos.x,sz.x-panelPos.width);
            panel.measure(View.MeasureSpec.makeMeasureSpec(panelPos.width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            int h=panel.getMeasuredHeight();
            int below=bubblePos.y+bubblePos.height+dp(3);
            panelPos.y=clamp(below+h<=sz.y?below:bubblePos.y-h-dp(3),sz.y-h);
            windows.updateViewLayout(panel,panelPos);
        }
    }
    private interface Changed {void set(boolean v);}
    private void toggle(String title,boolean checked,Changed action){
        Switch s=new Switch(this); s.setText(title); s.setTextColor(0xffedf8f7);
        s.setMinHeight(dp(44)); s.setChecked(checked);
        s.setOnCheckedChangeListener((b,on)->{action.set(on);refresh();}); panel.addView(s);
    }
    private void showPanel(){
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(shape(INK,14));panel.setPadding(dp(12),dp(6),dp(12),dp(6));
        TextView header=new TextView(this);header.setText("Maré Client");header.setTextSize(19);
        header.setTextColor(MINT);panel.addView(header);
        toggle("Fullbright · tela",bright,on->bright=on);
        toggle("X-Ray · filtro verde",night,on->night=on);
        toggle("Mira central",aim,on->aim=on);
        LinearLayout row=new LinearLayout(this);
        Button minimize=new Button(this);minimize.setText("Recolher");minimize.setOnClickListener(v->hidePanel());
        Button quit=new Button(this);quit.setText("Encerrar");quit.setOnClickListener(v->stopSelf());
        row.addView(minimize);row.addView(quit);panel.addView(row);
        panelPos=params(Math.min(dp(246),size().x),-2,0);
        panelPos.gravity=Gravity.TOP|Gravity.LEFT;
        windows.addView(panel,panelPos);move();refresh();
    }
    private void hidePanel(){if(panel!=null){windows.removeViewImmediate(panel);panel=null;}}
    private void refresh(){
        float brightness=bright?1f:WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        visualPos.screenBrightness=brightness;bubblePos.screenBrightness=brightness;
        windows.updateViewLayout(layer,visualPos);windows.updateViewLayout(bubble,bubblePos);
        if(panel!=null){panelPos.screenBrightness=brightness;windows.updateViewLayout(panel,panelPos);}
        layer.invalidate();
        prefs.edit().putBoolean("bright",bright).putBoolean("night",night).putBoolean("aim",aim).apply();
    }
    private final class Layer extends View {
        private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        Layer(Context c){super(c);}
        @Override protected void onDraw(Canvas c){
            if(bright)c.drawColor(0x22ffffff);
            if(night)c.drawColor(0x4323b67d);
            if(!aim)return;
            float x=getWidth()/2f,y=getHeight()/2f;
            for(int i=0;i<2;i++){
                pen.setColor(i==0?0xff14202a:0xffa3ffdc);pen.setStrokeWidth(dp(i==0?3:1));
                c.drawLine(x-dp(10),y,x-dp(3),y,pen);c.drawLine(x+dp(3),y,x+dp(10),y,pen);
                c.drawLine(x,y-dp(10),x,y-dp(3),pen);c.drawLine(x,y+dp(3),x,y+dp(10),pen);
            }
        }
    }
    @Override public void onConfigurationChanged(Configuration cfg){super.onConfigurationChanged(cfg);if(bubble!=null)bubble.post(()->{if(bubble!=null)move();});}
    @Override public void onDestroy(){
        hidePanel();
        for(View v:new View[]{bubble,layer}) if(v!=null && v.isAttachedToWindow()) windows.removeViewImmediate(v);
        bubble=null;layer=null;stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
}
