package nz.co.fordwalls.fwsatisfy;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.Random;

/** Local-only circular sand table. Marks live on a bounded transparent layer. */
final class ZenMachineView extends View {
    private static final int SIZE=768;
    private static final float CENTER=384f, RADIUS=346f;
    static final String[] PALETTES={"Golden sand","Ivory","Rose","Volcanic"};
    static final String[] RAKES={"Wide","Classic","Fine"};
    private static final int[] TOOTH_COUNTS={6,11,18};
    private static final int[][] SAND_COLORS={
        {0xfff1dfbf,0xffdfc7a2,0xffc9aa83},
        {0xfffaf4e7,0xffe8dfcd,0xffc9bfad},
        {0xfff6d8cc,0xffdcb4aa,0xffb98a81},
        {0xff737982,0xff525965,0xff333b48}
    };
    private final Shader frameShader=new LinearGradient(0,0,SIZE,SIZE,0xff937454,0xff48382e,Shader.TileMode.CLAMP);
    private final Shader armShader=new LinearGradient(0,CENTER-6,0,CENTER+6,0xffd6bb94,0xff6f533b,Shader.TileMode.CLAMP);
    static final String[] PATTERNS={"Circles","Waves","Spiral"};
    static final String[] SPEEDS={"Slow","Gentle","Brisk"};
    private static final float[] SECONDS={85f,48f,24f};
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path clip=new Path(), eraseSector=new Path();
    private final RectF table=new RectF(CENTER-RADIUS,CENTER-RADIUS,CENTER+RADIUS,CENTER+RADIUS);
    private final PorterDuffXfermode clear=new PorterDuffXfermode(PorterDuff.Mode.CLEAR);
    private final Bitmap sand=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);
    private final Bitmap marks=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);
    private final Canvas trails=new Canvas(marks);
    private final Paint trail=new Paint(Paint.ANTI_ALIAS_FLAG);
    private float angle=0, revolutions=0, scale=1, left=0, top=0;
    private int pattern=0,speed=1,pointer=-1,palette=0,rake=1;
    private float lastX,lastY;
    private long lastFrame=0;
    private boolean paused=false, hostActive=true, showArm=true;

    ZenMachineView(Context context,int initialPattern,int initialSpeed,boolean arm,int initialPalette,int initialRake){
        super(context);pattern=Math.max(0,Math.min(PATTERNS.length-1,initialPattern));speed=Math.max(0,Math.min(SPEEDS.length-1,initialSpeed));showArm=arm;
        setContentDescription("Circular zen sand machine. The rotating rake draws and the opposite smoother removes patterns. Drag to make your own marks.");
        setFocusable(true);
        clip.addCircle(CENTER,CENTER,RADIUS,Path.Direction.CW);
        palette=Math.max(0,Math.min(PALETTES.length-1,initialPalette));rake=Math.max(0,Math.min(RAKES.length-1,initialRake));
        renderSand();
        trail.setStrokeCap(Paint.Cap.ROUND);
    }
    private void renderSand(){
        sand.eraseColor(Color.TRANSPARENT);
        Canvas base=new Canvas(sand);
        paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(CENTER-65,CENTER-85,RADIUS*1.4f,SAND_COLORS[palette],null,Shader.TileMode.CLAMP));
        base.drawCircle(CENTER,CENTER,RADIUS,paint);paint.setShader(null);
        base.save();base.clipPath(clip);
        Random random=new Random(126);
        for(int i=0;i<14000;i++){
            float x=random.nextFloat()*SIZE,y=random.nextFloat()*SIZE;
            paint.setColor(i%3==0?(palette==3?0x309fa8b2:0x40fff4dc):(palette==3?0x30303740:0x28917d69));
            base.drawCircle(x,y,.45f+random.nextFloat()*.85f,paint);
        }
        base.restore();paint.setColor(Color.WHITE);
    }
    void setHostActive(boolean active){hostActive=active;lastFrame=0;if(active)invalidate();}
    boolean isPaused(){return paused;}
    void togglePause(){paused=!paused;lastFrame=0;invalidate();}
    int pattern(){return pattern;}
    int speed(){return speed;}
    boolean showsArm(){return showArm;}
    int palette(){return palette;}
    int rake(){return rake;}
    private int teeth(){return TOOTH_COUNTS[rake];}
    void setPalette(int value){if(value<0||value>=PALETTES.length||value==palette)return;palette=value;renderSand();invalidate();}
    void setRake(int value){if(value<0||value>=RAKES.length)return;rake=value;invalidate();}
    void nextPattern(){pattern=(pattern+1)%PATTERNS.length;invalidate();}
    void nextSpeed(){speed=(speed+1)%SPEEDS.length;invalidate();}
    void toggleArm(){showArm=!showArm;invalidate();}
    void reset(){marks.eraseColor(Color.TRANSPARENT);angle=0;revolutions=0;lastFrame=0;invalidate();}
    private boolean running(){return !paused&&hostActive&&isShown()&&getWindowVisibility()==VISIBLE;}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();lastFrame=0;invalidate();}
    @Override protected void onDetachedFromWindow(){lastFrame=0;super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);lastFrame=0;if(visibility==VISIBLE)invalidate();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);scale=Math.max(.001f,Math.min(w,h)/(float)SIZE);left=(w-SIZE*scale)/2;top=(h-SIZE*scale)/2;}
    private float radius(int tooth,float a,float turns){
        float base=42+tooth*260f/(teeth()-1);
        if(pattern==1)return base+14f*(float)Math.sin(Math.toRadians(a*3+tooth*14));
        if(pattern==2){float phase=turns%4f;float drift=phase<=2f?phase/2f:2f-phase/2f;return base+32f*drift-16f;}
        return base;
    }
    private static float x(float r,float deg){return CENTER+r*(float)Math.cos(Math.toRadians(deg));}
    private static float y(float r,float deg){return CENTER+r*(float)Math.sin(Math.toRadians(deg));}
    private void groove(float ax,float ay,float bx,float by,float width){
        trail.setStyle(Paint.Style.STROKE);
        trail.setColor(0x9ef9ebd2);trail.setStrokeWidth(width+1.5f);trails.drawLine(ax+1.1f,ay+1.1f,bx+1.1f,by+1.1f,trail);
        trail.setColor(0xb0916e4d);trail.setStrokeWidth(width);trails.drawLine(ax,ay,bx,by,trail);
        trail.setStyle(Paint.Style.FILL);
    }
    private void step(float delta){
        if(delta<=0)return;
        float next=angle+delta,turns=revolutions+delta/360f;
        // Remove only the narrow sector traversed by the smoother, opposite the rake.
        eraseSector.reset();eraseSector.moveTo(CENTER,CENTER);
        eraseSector.arcTo(table,angle+180f-2f,delta+4f,false);eraseSector.close();
        trail.setXfermode(clear);trails.drawPath(eraseSector,trail);trail.setXfermode(null);
        trails.save();trails.clipPath(clip);
        for(int i=0;i<teeth();i++){
            float r0=radius(i,angle,revolutions),r1=radius(i,next,turns);
            groove(x(r0,angle),y(r0,angle),x(r1,next),y(r1,next),rake==0?3.2f:rake==2?1.6f:2.2f);
        }
        trails.restore();
        angle=next%360f;revolutions=turns%4f;
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        boolean moving=running();long now=SystemClock.uptimeMillis();
        if(moving&&lastFrame!=0){
            float dt=Math.min(0.05f,Math.max(0,(now-lastFrame)/1000f));
            float delta=360f*dt/SECONDS[speed];
            // Interpolate long frames so strokes remain continuous.
            int steps=Math.max(1,(int)Math.ceil(delta/.45f));
            for(int i=0;i<steps;i++)step(delta/steps);
        }
        lastFrame=moving?now:0;
        canvas.save();canvas.translate(left,top);canvas.scale(scale,scale);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xff0a1420);canvas.drawCircle(CENTER,CENTER+7,366,paint);
        paint.setShader(frameShader);canvas.drawCircle(CENTER,CENTER,364,paint);paint.setShader(null);
        paint.setColor(Color.WHITE);canvas.drawBitmap(sand,0,0,paint);
        canvas.save();canvas.clipPath(clip);canvas.drawBitmap(marks,0,0,paint);
        if(showArm)drawArm(canvas);canvas.restore();
        paint.setStyle(Paint.Style.STROKE);paint.setColor(0xffb79a74);paint.setStrokeWidth(2f);canvas.drawCircle(CENTER,CENTER,RADIUS+2,paint);paint.setStyle(Paint.Style.FILL);
        canvas.restore();
        if(moving)postInvalidateOnAnimation();
    }
    private void drawArm(Canvas c){
        c.save();c.rotate(angle,CENTER,CENTER);
        paint.setColor(0x45000000);c.drawRoundRect(CENTER-333,CENTER-2,CENTER+323,CENTER+15,8,8,paint);
        paint.setColor(Color.WHITE);paint.setShader(armShader);
        c.drawRoundRect(CENTER-333,CENTER-6,CENTER+323,CENTER+6,5,5,paint);paint.setShader(null);
        paint.setColor(0xffb08c65);c.drawRoundRect(CENTER-335,CENTER-14,CENTER-25,CENTER+14,8,8,paint);
        paint.setColor(0xffd7b78b);c.drawRoundRect(CENTER-331,CENTER-11,CENTER-29,CENTER-6,3,3,paint);
        for(int i=0;i<teeth();i++){
            float r=radius(i,angle,revolutions);
            paint.setColor(0xff5c4231);c.drawRoundRect(CENTER+r-2,CENTER-6,CENTER+r+2,CENTER+9,2,2,paint);
            paint.setColor(0xffe1c5a0);c.drawCircle(CENTER+r,CENTER-4,2,paint);
        }
        paint.setColor(0xff6a503b);c.drawCircle(CENTER,CENTER,15,paint);
        paint.setColor(0xffd1b08a);c.drawCircle(CENTER,CENTER,11,paint);
        paint.setColor(0xff927352);c.drawCircle(CENTER,CENTER,4,paint);c.restore();
    }
    private void manual(float sx,float sy){
        float px=(sx-left)/scale,py=(sy-top)/scale;
        if(Math.hypot(px-CENTER,py-CENTER)>RADIUS){lastX=Float.NaN;return;}
        if(Float.isNaN(lastX)){lastX=px;lastY=py;return;}
        float dx=px-lastX,dy=py-lastY,len=(float)Math.hypot(dx,dy);if(len<.5f)return;
        float nx=-dy/len,ny=dx/len;trails.save();trails.clipPath(clip);
        int half=rake==0?1:rake==2?4:2;float spacing=rake==0?15f:rake==2?5f:9f;for(int i=-half;i<=half;i++){float ox=nx*i*spacing,oy=ny*i*spacing;groove(lastX+ox,lastY+oy,px+ox,py+oy,rake==2?1.6f:2.5f);}
        trails.restore();lastX=px;lastY=py;invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:pointer=e.getPointerId(0);lastX=Float.NaN;manual(e.getX(),e.getY());return true;
            case MotionEvent.ACTION_MOVE:int p=e.findPointerIndex(pointer);if(p>=0){for(int i=0;i<e.getHistorySize();i++)manual(e.getHistoricalX(p,i),e.getHistoricalY(p,i));manual(e.getX(p),e.getY(p));}return true;
            case MotionEvent.ACTION_POINTER_UP:if(e.getPointerId(e.getActionIndex())==pointer){pointer=-1;lastX=Float.NaN;}return true;
            case MotionEvent.ACTION_UP:performClick();pointer=-1;lastX=Float.NaN;return true;
            case MotionEvent.ACTION_CANCEL:pointer=-1;lastX=Float.NaN;return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
