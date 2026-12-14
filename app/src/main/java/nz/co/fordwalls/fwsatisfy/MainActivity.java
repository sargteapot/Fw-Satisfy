package nz.co.fordwalls.fwsatisfy;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG=0xff101d2d, PANEL=0xff20354b, TEXT=0xfff0f4f7, MUTED=0xffb4c7d7, MINT=0xff8dd9ce;
    private static final int[] COLORS={0xffefacaa,0xff8dd9ce,0xffaec8f3,0xffd4b4e8};
    private static final String[] SYMBOLS={"●","◆","▲","■"}, NAMES={"Rose","Mint","Blue","Lilac"};
    private LinearLayout root;
    private String screen="home";
    private boolean haptics, sound;
    private SoundPool sounds;
    private int chimeId;
    private boolean soundReady;
    private final Random random=new Random();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        haptics=getPreferences(MODE_PRIVATE).getBoolean("haptics",true);
        sound=getPreferences(MODE_PRIVATE).getBoolean("sound",false);
        if(sound) prepareSound();
        String selected=state==null?"home":state.getString("screen","home");
        open(selected);
    }
    @Override public void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("screen",screen);}
    @Override public void onBackPressed(){if(!screen.equals("home"))home();else super.onBackPressed();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color,float radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView label(String s,float size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private TextView button(String s,int color,int foreground,Runnable action){
        TextView t=label(s,17,foreground);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackground(bg(color,18));t.setClickable(true);t.setFocusable(true);t.setOnClickListener(v->action.run());return t;
    }
    private void pulse(View v){if(haptics)v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);if(sound&&soundReady&&sounds!=null)sounds.play(chimeId,.35f,.35f,1,0,1f);}
    private void prepareSound(){
        if(sounds!=null)return;
        try {
            int rate=22050, n=rate/5;
            ByteBuffer data=ByteBuffer.allocate(44+n*2).order(ByteOrder.LITTLE_ENDIAN);
            data.put(new byte[]{82,73,70,70}).putInt(36+n*2).put(new byte[]{87,65,86,69,102,109,116,32}).putInt(16).putShort((short)1).putShort((short)1).putInt(rate).putInt(rate*2).putShort((short)2).putShort((short)16).put(new byte[]{100,97,116,97}).putInt(n*2);
            for(int i=0;i<n;i++){double t=i/(double)rate;double env=Math.min(1,i/180.0)*Math.pow(1-i/(double)n,3);double wave=.8*Math.sin(2*Math.PI*523.25*t)+.2*Math.sin(2*Math.PI*783.99*t);data.putShort((short)(wave*env*9000));}
            File clip=new File(getCacheDir(),"gentle-chime.wav");
            try(FileOutputStream out=new FileOutputStream(clip)){out.write(data.array());}
            sounds=new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).build();
            sounds.setOnLoadCompleteListener((pool,id,status)->{if(pool==sounds&&status==0&&id==chimeId)soundReady=true;});
            chimeId=sounds.load(clip.getAbsolutePath(),1);
        }catch(java.io.IOException|RuntimeException e){if(sounds!=null)sounds.release();sounds=null;soundReady=false;}
    }
    @Override protected void onPause(){if(sounds!=null)sounds.autoPause();super.onPause();}
    @Override protected void onDestroy(){if(sounds!=null){sounds.release();sounds=null;}super.onDestroy();}
    private void base(String title,String subtitle){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(20)+i.getSystemWindowInsetLeft(),dp(16)+i.getSystemWindowInsetTop(),dp(20)+i.getSystemWindowInsetRight(),dp(16)+i.getSystemWindowInsetBottom());return i;
        });
        setContentView(root);root.requestApplyInsets();
        if(!screen.equals("home")) root.addView(button("‹  All activities",PANEL,TEXT,this::home),new LinearLayout.LayoutParams(-1,dp(48)));
        TextView heading=label(title,30,TEXT);heading.setTypeface(null,Typeface.BOLD);heading.setPadding(0,dp(18),0,dp(5));root.addView(heading);
        TextView sub=label(subtitle,15,MUTED);sub.setPadding(0,0,0,dp(18));root.addView(sub);
    }
    private void footer(String s,Runnable action){TextView b=button(s,PANEL,TEXT,action);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(52));p.topMargin=dp(12);root.addView(b,p);}
    private LinearLayout scrolling(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));return content;
    }
    private void open(String s){switch(s){case "bubble":bubble();break;case "sort":sort();break;case "clean":clean();break;case "water":water();break;case "sand":sand();break;default:home();}}
    private void home(){
        screen="home";base("FW Satisfy","A little space to unwind. Play at your own pace.");
        LinearLayout list=scrolling();
        String[][] items={{"Bubble Pop","Soft colours, little pops","bubble"},{"Colour Sort","Find a home for every shape","sort"},{"Clean Sweep","Brush away the dust","clean"},{"Zen Ripples","Make gentle waves on still water","water"},{"Sand Garden","Rake patterns in soft sand","sand"}};
        for(String[] item:items){
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(18),dp(16),dp(18),dp(16));card.setBackground(bg(PANEL,22));
            TextView name=label(item[0],22,MINT);name.setTypeface(null,Typeface.BOLD);card.addView(name);card.addView(label(item[1],15,MUTED));
            card.setClickable(true);card.setFocusable(true);card.setContentDescription(item[0]+". "+item[1]);card.setOnClickListener(v->open(item[2]));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);list.addView(card,p);
        }
        footer("Haptics: "+(haptics?"On":"Off"),()->{haptics=!haptics;getPreferences(MODE_PRIVATE).edit().putBoolean("haptics",haptics).apply();home();});
        footer("Sound: "+(sound?"On":"Off"),()->{sound=!sound;getPreferences(MODE_PRIVATE).edit().putBoolean("sound",sound).apply();if(sound){prepareSound();pulse(root);}else if(sounds!=null){sounds.release();sounds=null;soundReady=false;}home();});
    }
    private void bubble(){
        screen="bubble";base("Bubble Pop","Tap any bubble. There's no wrong order.");
        LinearLayout content=scrolling();TextView message=label("Fresh bubbles",16,MINT);content.addView(message);
        final int[] popped={0};
        for(int r=0;r<5;r++){
            LinearLayout row=new LinearLayout(this);
            for(int c=0;c<4;c++){
                int color=COLORS[(r+c)%4];
                TextView b=label("●",32,color);b.setGravity(Gravity.CENTER);b.setBackground(bg(PANEL,30));b.setContentDescription("Unpopped "+NAMES[(r+c)%4]+" bubble");
                b.setClickable(true);b.setFocusable(true);
                b.setOnClickListener(v->{if(!v.isEnabled())return;v.setEnabled(false);pulse(v);b.animate().scaleX(.75f).scaleY(.75f).setDuration(100).withEndAction(()->{b.setText("·");b.setTextColor(MUTED);b.animate().scaleX(1).scaleY(1).setDuration(130).start();}).start();b.setContentDescription("Popped bubble");popped[0]++;message.setText(popped[0]==20?"All popped. Lovely!":"Take your time.");});
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(60),1);p.setMargins(dp(4),dp(5),dp(4),dp(5));row.addView(b,p);
            }content.addView(row);
        }footer("Fresh bubbles",this::bubble);
    }
    private void sort(){
        screen="sort";base("Colour Sort","Choose a shape, then tap its matching home.");
        LinearLayout content=scrolling();TextView message=label("Pick any shape",16,MINT);content.addView(message);
        final TextView[] selected={null};final int[] placed={0};int[] counts=new int[4];
        ArrayList<Integer> pool=new ArrayList<>();for(int c=0;c<4;c++)for(int i=0;i<4;i++)pool.add(c);Collections.shuffle(pool,random);
        for(int r=0;r<4;r++){
            LinearLayout row=new LinearLayout(this);
            for(int col=0;col<4;col++){
                final int k=pool.get(r*4+col);
                TextView tile=label(SYMBOLS[k],29,COLORS[k]);tile.setGravity(Gravity.CENTER);tile.setBackground(bg(PANEL,18));tile.setTag(k);tile.setContentDescription(NAMES[k]+" "+SYMBOLS[k]);tile.setClickable(true);tile.setFocusable(true);
                tile.setOnClickListener(v->{if(!tile.isEnabled())return;if(selected[0]!=null)selected[0].setBackground(bg(PANEL,18));selected[0]=tile;tile.setBackground(bg(0xff40576a,18));message.setText("Selected: "+NAMES[k]);pulse(v);});
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(54),1);p.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(tile,p);
            }content.addView(row);
        }
        for(int r=0;r<2;r++){
            LinearLayout row=new LinearLayout(this);
            for(int c=0;c<2;c++){
                final int k=r*2+c;
                TextView bin=label(SYMBOLS[k]+"  "+NAMES[k]+"  0/4",15,COLORS[k]);bin.setGravity(Gravity.CENTER);bin.setBackground(bg(PANEL,18));bin.setMinHeight(dp(48));bin.setClickable(true);bin.setFocusable(true);
                bin.setOnClickListener(v->{TextView t=selected[0];if(t==null){message.setText("Choose a shape first.");return;}if((Integer)t.getTag()!=k){message.setText("Try the "+NAMES[(Integer)t.getTag()]+" home.");return;}t.setEnabled(false);t.setText("·");t.setTextColor(MUTED);t.setContentDescription("Sorted");t.setBackground(bg(PANEL,18));selected[0]=null;counts[k]++;placed[0]++;bin.setText(SYMBOLS[k]+"  "+NAMES[k]+"  "+counts[k]+"/4");pulse(v);message.setText(placed[0]==16?"Everything in its place.":"Pick another shape.");});
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(58),1);p.setMargins(dp(4),dp(5),dp(4),dp(5));row.addView(bin,p);
            }content.addView(row);
        }footer("Shuffle again",this::sort);
    }
    private void clean(){
        screen="clean";base("Clean Sweep","Sweep your finger across the dusty tiles.");
        TextView status=label("A fresh surface awaits.",16,MINT);root.addView(status);
        SweepView board=new SweepView(status);root.addView(board,new LinearLayout.LayoutParams(-1,0,1));footer("Make it dusty again",this::clean);
    }
    private class SweepView extends View {
        final Paint paint=new Paint(3);final boolean[][] cleared=new boolean[18][14];final TextView status;int count=0;float lastX,lastY;
        SweepView(TextView s){super(MainActivity.this);status=s;setContentDescription("Dusty surface. Swipe to clean.");setFocusable(true);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth()/14f,h=getHeight()/18f;
            for(int y=0;y<18;y++)for(int x=0;x<14;x++){
                paint.setColor(cleared[y][x]?(((x+y)%2==0)?0xff8dd9ce:0xff79c4be):(((x+y)%2==0)?0xff655d59:0xff75665e));
                c.drawRoundRect(x*w+1,y*h+1,(x+1)*w-1,(y+1)*h-1,dp(5),dp(5),paint);
                if(!cleared[y][x]){paint.setColor(0xffa59887);c.drawCircle((x+.45f)*w,(y+.4f)*h,Math.min(w,h)*.12f,paint);}
            }
        }
        void brush(float x,float y){
            if(getWidth()==0||getHeight()==0)return;
            int cx=(int)(x/getWidth()*14),cy=(int)(y/getHeight()*18);
            for(int j=Math.max(0,cy-1);j<=Math.min(17,cy+1);j++)for(int i=Math.max(0,cx-1);i<=Math.min(13,cx+1);i++)if(!cleared[j][i]){cleared[j][i]=true;count++;}
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();brush(lastX,lastY);pulse(this);}
            else if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
                float x=e.getX(),y=e.getY();int n=Math.max(1,(int)(Math.hypot(x-lastX,y-lastY)/Math.max(1,Math.min(getWidth()/14f,getHeight()/18f)/2)));
                for(int i=1;i<=n;i++)brush(lastX+(x-lastX)*i/n,lastY+(y-lastY)*i/n);lastX=x;lastY=y;
            }else if(e.getActionMasked()==MotionEvent.ACTION_UP){performClick();return true;}else return true;
            status.setText(count==252?"Spotless. Enjoy the moment.":(count*100/252)+"% clean");invalidate();return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
    private void sand(){
        screen="sand";base("Sand Garden","Draw slowly to rake soft patterns. Start again whenever you like.");
        SandView garden=new SandView();root.addView(garden,new LinearLayout.LayoutParams(-1,0,1));footer("Smooth the sand",garden::reset);
    }
    private class SandView extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private Bitmap marks;private Canvas surface;private float lastX,lastY;private int pointer=-1;
        SandView(){super(MainActivity.this);setContentDescription("Sand garden. Drag to rake patterns.");setFocusable(true);}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);if(w<=0||h<=0)return;marks=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);surface=new Canvas(marks);reset();}
        void reset(){if(marks!=null){marks.eraseColor(0xffd8c3a5);paint.setStyle(Paint.Style.FILL);paint.setColor(0xffc7af90);Random grain=new Random(19);for(int i=0;i<Math.min(6000,getWidth()*getHeight()/180);i++){surface.drawCircle(grain.nextFloat()*getWidth(),grain.nextFloat()*getHeight(),Math.max(.5f,dp(1)*.45f),paint);}}invalidate();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(marks!=null)c.drawBitmap(marks,0,0,null);}
        void rake(float x,float y){if(surface==null)return;float dx=x-lastX,dy=y-lastY;float len=(float)Math.hypot(dx,dy);if(len<1)return;float nx=-dy/len,ny=dx/len;paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(dp(2));for(int i=-2;i<=2;i++){float ox=nx*i*dp(5),oy=ny*i*dp(5);paint.setColor(0xffad9475);surface.drawLine(lastX+ox,lastY+oy,x+ox,y+oy,paint);paint.setColor(0xfff1dfbd);surface.drawLine(lastX+ox+nx*dp(2),lastY+oy+ny*dp(2),x+ox+nx*dp(2),y+oy+ny*dp(2),paint);}lastX=x;lastY=y;invalidate();}
        @Override public boolean onTouchEvent(MotionEvent e){switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:pointer=e.getPointerId(0);lastX=e.getX();lastY=e.getY();pulse(this);return true;case MotionEvent.ACTION_MOVE:int p=e.findPointerIndex(pointer);if(p>=0){for(int i=0;i<e.getHistorySize();i++)rake(e.getHistoricalX(p,i),e.getHistoricalY(p,i));rake(e.getX(p),e.getY(p));}return true;case MotionEvent.ACTION_POINTER_UP:if(e.getPointerId(e.getActionIndex())==pointer)pointer=-1;return true;case MotionEvent.ACTION_UP:performClick();pointer=-1;return true;case MotionEvent.ACTION_CANCEL:pointer=-1;return true;default:return true;}}
        @Override public boolean performClick(){super.performClick();return true;}
    }
    private void water(){
        screen="water";base("Zen Ripples","Touch the water and watch the rings drift away.");
        WaterView view=new WaterView();root.addView(view,new LinearLayout.LayoutParams(-1,0,1));footer("Still water",()->{view.rings.clear();view.invalidate();});
    }
    private static class Ring {float x,y;long born;Ring(float x,float y,long born){this.x=x;this.y=y;this.born=born;}}
    private class WaterView extends View {
        final Paint paint=new Paint(3);final ArrayList<Ring> rings=new ArrayList<>();long last=0;
        WaterView(){super(MainActivity.this);setContentDescription("Still water. Touch to create ripples.");setFocusable(true);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0,0,Math.max(1,getWidth()),Math.max(1,getHeight()),0xff214b64,0xff112e47,Shader.TileMode.CLAMP));
            c.drawRoundRect(0,0,getWidth(),getHeight(),dp(20),dp(20),paint);paint.setShader(null);
            long now=android.os.SystemClock.uptimeMillis();paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));
            for(Iterator<Ring> it=rings.iterator();it.hasNext();){
                Ring r=it.next();float elapsed=(now-r.born)/1800f;if(elapsed>=1){it.remove();continue;}
                for(int i=0;i<3;i++){float t=elapsed-i*.10f;if(t<0)continue;paint.setColor(MINT);paint.setAlpha((int)(150*(1-t)));c.drawCircle(r.x,r.y,dp(8)+Math.max(getWidth(),getHeight())*.44f*t,paint);}
            }
            paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);if(!rings.isEmpty())postInvalidateOnAnimation();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            long now=android.os.SystemClock.uptimeMillis();int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN||(a==MotionEvent.ACTION_MOVE&&now-last>85)){
                if(rings.size()>=35)rings.remove(0);rings.add(new Ring(e.getX(),e.getY(),now));last=now;if(a==MotionEvent.ACTION_DOWN)pulse(this);invalidate();
            }else if(a==MotionEvent.ACTION_UP)performClick();return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
