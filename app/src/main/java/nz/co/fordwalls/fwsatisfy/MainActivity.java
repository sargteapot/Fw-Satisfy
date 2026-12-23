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
    private ZenMachineView zenMachine;
    private WaterView waterView;
    private DiceTableView diceTable;
    private Runnable exitZenWatch;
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
    @Override public void onBackPressed(){if(exitZenWatch!=null){exitZenWatch.run();return;}if(!screen.equals("home"))home();else super.onBackPressed();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color,float radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView label(String s,float size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private TextView button(String s,int color,int foreground,Runnable action){
        TextView t=label(s,17,foreground);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackground(bg(color,18));t.setClickable(true);t.setFocusable(true);t.setOnClickListener(v->action.run());return t;
    }
    private void pulse(View v){pulse(v,1f);}
    private void pulse(View v,float pitch){if(haptics)v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);if(sound&&soundReady&&sounds!=null)sounds.play(chimeId,.35f,.35f,1,0,pitch);}
    private GradientDrawable bubbleSurface(int color,boolean popped){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,popped?new int[]{0xff172839,0xff20374b}:new int[]{Color.WHITE,color,Color.rgb(Color.red(color)*2/3,Color.green(color)*2/3,Color.blue(color)*2/3)});
        g.setShape(GradientDrawable.OVAL);g.setStroke(dp(1),popped?0xff35516a:color);return g;
    }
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
    @Override protected void onPause(){if(zenMachine!=null)zenMachine.setHostActive(false);if(waterView!=null)waterView.setHostActive(false);if(diceTable!=null)diceTable.setHostActive(false);if(sounds!=null)sounds.autoPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(zenMachine!=null)zenMachine.setHostActive(true);if(waterView!=null)waterView.setHostActive(true);if(diceTable!=null)diceTable.setHostActive(true);if(sounds!=null)sounds.autoResume();}
    @Override protected void onDestroy(){if(sounds!=null){sounds.release();sounds=null;}super.onDestroy();}
    private void base(String title,String subtitle){
        if(zenMachine!=null){zenMachine.setHostActive(false);zenMachine.setKeepScreenOn(false);zenMachine=null;}exitZenWatch=null;if(waterView!=null){waterView.setHostActive(false);waterView=null;}if(diceTable!=null){diceTable.setHostActive(false);diceTable=null;}
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(20)+i.getSystemWindowInsetLeft(),dp(16)+i.getSystemWindowInsetTop(),dp(20)+i.getSystemWindowInsetRight(),dp(16)+i.getSystemWindowInsetBottom());return i;
        });
        setContentView(root);root.requestApplyInsets();
        if(!screen.equals("home")) root.addView(button("‹  All activities",PANEL,TEXT,this::home),new LinearLayout.LayoutParams(-1,dp(48)));
        boolean compact=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        TextView heading=label(title,compact?23:30,TEXT);heading.setTypeface(null,Typeface.BOLD);heading.setPadding(0,dp(compact?4:18),0,dp(5));root.addView(heading);
        TextView sub=label(subtitle,14,MUTED);sub.setPadding(0,0,0,dp(compact?5:14));root.addView(sub);
    }
    private void footer(String s,Runnable action){TextView b=button(s,PANEL,TEXT,action);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(52));p.topMargin=dp(12);root.addView(b,p);}
    private LinearLayout scrolling(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));return content;
    }
    private void open(String s){switch(s){case "bubble":bubble();break;case "sort":sort();break;case "clean":clean();break;case "water":water();break;case "sand":sand();break;case "zen":zen();break;case "dice":dice();break;default:home();}}
    private void home(){
        screen="home";base("FW Satisfy","A little space to unwind. Play at your own pace.");
        LinearLayout list=scrolling();
        String[][] items={{"Bubble Pop","Soft colours, little pops","bubble"},{"Colour Sort","Find a home for every shape","sort"},{"Clean Sweep","Brush away the dust","clean"},{"Zen Ripples","Make gentle waves on still water","water"},{"Sand Garden","Rake patterns in soft sand","sand"},{"Zen Machine","Watch a rotating rake create and clear patterns","zen"},{"Dice Table","Roll a handful of colourful dice","dice"}};
        for(String[] item:items){
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(18),dp(16),dp(18),dp(16));card.setBackground(bg(PANEL,22));
            LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);card.addView(line);
            int index=Arrays.asList("bubble","sort","clean","water","sand","zen","dice").indexOf(item[2]);int tone=COLORS[Math.max(0,index)%COLORS.length];
            TextView art=label(new String[]{"◉","◆","✦","◎","≋","⊙","⚄"}[index],30,tone);art.setGravity(Gravity.CENTER);art.setBackground(bg(0xff14283a,18));line.addView(art,new LinearLayout.LayoutParams(dp(56),dp(56)));
            LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);copy.setPadding(dp(14),0,0,0);line.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
            TextView name=label(item[0],20,TEXT);name.setTypeface(null,Typeface.BOLD);copy.addView(name);copy.addView(label(item[1],14,MUTED));
            card.setClickable(true);card.setFocusable(true);card.setContentDescription(item[0]+". "+item[1]);card.setOnClickListener(v->open(item[2]));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);list.addView(card,p);
        }
        footer("Haptics: "+(haptics?"On":"Off"),()->{haptics=!haptics;getPreferences(MODE_PRIVATE).edit().putBoolean("haptics",haptics).apply();home();});
        footer("Sound: "+(sound?"On":"Off"),()->{sound=!sound;getPreferences(MODE_PRIVATE).edit().putBoolean("sound",sound).apply();if(sound){prepareSound();pulse(root);}else if(sounds!=null){sounds.release();sounds=null;soundReady=false;}home();});
    }
    private void dice(){
        screen="dice";base("Dice Table","Roll, tap a die to hold it, then roll the rest.");
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        DiceTableView table=new DiceTableView(this,prefs.getInt("dice_count",2),prefs.getInt("dice_sides",6),prefs.getInt("dice_theme",0));diceTable=table;
        TextView result=label("",17,MINT);result.setGravity(Gravity.CENTER);result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(result);
        LinearLayout area=new LinearLayout(this);boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;area.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);root.addView(area,new LinearLayout.LayoutParams(-1,0,1));
        area.addView(table,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=new LinearLayout(this);controls.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row=new LinearLayout(this);
        TextView count=label("",14,TEXT);count.setGravity(Gravity.CENTER);
        TextView minus=button("−",PANEL,TEXT,()->{table.setCount(table.count()-1);prefs.edit().putInt("dice_count",table.count()).apply();});
        TextView plus=button("+",PANEL,TEXT,()->{table.setCount(table.count()+1);prefs.edit().putInt("dice_count",table.count()).apply();});
        zenControl(row,minus);zenControl(row,count);zenControl(row,plus);controls.addView(row);
        LinearLayout options=new LinearLayout(this);
        TextView sides=button("",PANEL,TEXT,()->{table.nextSides();prefs.edit().putInt("dice_sides",table.sides()).apply();});
        TextView theme=button("Style: "+DiceTableView.THEMES[table.theme()],PANEL,TEXT,()->{});
        theme.setOnClickListener(v->{table.nextTheme();prefs.edit().putInt("dice_theme",table.theme()).apply();theme.setText("Style: "+DiceTableView.THEMES[table.theme()]);});
        zenControl(options,sides);zenControl(options,theme);controls.addView(options);
        TextView roll=button("Roll dice",MINT,BG,table::roll);controls.addView(roll,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout extras=new LinearLayout(this);
        TextView release=button("Release holds",PANEL,TEXT,table::clearHolds);
        TextView history=button("History",PANEL,TEXT,()->{String[] entries=table.history();android.app.AlertDialog.Builder dialog=new android.app.AlertDialog.Builder(this).setTitle("Recent rolls").setPositiveButton("Done",null);if(entries.length==0)dialog.setMessage("No rolls yet.");else dialog.setItems(entries,null);dialog.show();});
        zenControl(extras,release);zenControl(extras,history);controls.addView(extras);
        final boolean[] wasRolling={false};
        table.setChanged(()->{
            boolean moving=table.rolling();count.setText(table.count()+" dice");sides.setText("D"+table.sides());minus.setEnabled(!moving&&table.count()>1);plus.setEnabled(!moving&&table.count()<6);sides.setEnabled(!moving);roll.setEnabled(!moving&&table.heldCount()<table.count());release.setEnabled(!moving&&table.heldCount()>0);history.setEnabled(!moving);
            result.setText(moving?"Rolling…":!table.hasRolled()?"Ready to roll":"Total "+table.total()+"  ·  "+table.results()+(table.heldCount()>0?"  ·  "+table.heldCount()+" held":""));
            if(wasRolling[0]&&!moving&&table.isShown()&&hasWindowFocus()&&screen.equals("dice"))pulse(table,.8f);wasRolling[0]=moving;
        });
        if(landscape){ScrollView side=new ScrollView(this);side.addView(controls);area.addView(side,new LinearLayout.LayoutParams(dp(250),-1));}else area.addView(controls);
    }
    private void bubble(){
        screen="bubble";base("Bubble Pop","Tap or sweep your fingers across the bubbles.");
        TextView message=label("Fresh bubbles",16,MINT);root.addView(message);
        BubbleSheet sheet=new BubbleSheet();root.addView(sheet,new LinearLayout.LayoutParams(-1,0,1));
        boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        int columns=landscape?7:4,rows=landscape?3:6,total=rows*columns;final int[] popped={0};
        for(int r=0;r<rows;r++){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);
            for(int col=0;col<columns;col++){
                int k=random.nextInt(COLORS.length),color=COLORS[k];
                FrameLayout cell=new FrameLayout(this){
                    @Override protected void onMeasure(int w,int h){
                        super.onMeasure(w,h);
                        int size=Math.max(0,Math.min(getMeasuredWidth(),getMeasuredHeight())-dp(6));
                        if(getChildCount()>0)getChildAt(0).measure(View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY));
                    }
                };
                TextView b=label("",24,color);b.setGravity(Gravity.CENTER);b.setBackground(bubbleSurface(color,false));b.setContentDescription("Unpopped "+NAMES[k]+" bubble");b.setClickable(true);b.setFocusable(true);b.setSoundEffectsEnabled(false);
                cell.addView(b,new FrameLayout.LayoutParams(dp(56),dp(56),Gravity.CENTER));sheet.bubbles.add(b);
                b.setOnClickListener(v->{if(!v.isEnabled())return;v.setEnabled(false);pulse(v,.85f+random.nextFloat()*.35f);b.animate().scaleX(.66f).scaleY(.66f).setDuration(90).withEndAction(()->{b.setBackground(bubbleSurface(color,true));b.animate().scaleX(1f).scaleY(1f).setDuration(160).start();}).start();b.setContentDescription("Popped bubble");popped[0]++;message.setText(popped[0]==total?"All popped. Lovely!":popped[0]+" of "+total+" popped");});
                row.addView(cell,new LinearLayout.LayoutParams(0,-1,1));
            }sheet.addView(row,new LinearLayout.LayoutParams(-1,0,1));
        }footer("Fresh bubbles",this::bubble);
    }
    private final class BubbleSheet extends LinearLayout {
        final ArrayList<TextView> bubbles=new ArrayList<>();
        final android.util.SparseArray<PointF> fingers=new android.util.SparseArray<>();
        final int[] origin=new int[2],position=new int[2];
        BubbleSheet(){super(MainActivity.this);setOrientation(VERTICAL);setMotionEventSplittingEnabled(false);}
        @Override public boolean onInterceptTouchEvent(MotionEvent event){return true;}
        private void popAt(float x,float y){
            for(TextView b:bubbles){if(!b.isEnabled())continue;b.getLocationInWindow(position);
                float dx=x+origin[0]-position[0]-b.getWidth()/2f,dy=y+origin[1]-position[1]-b.getHeight()/2f;
                float radius=Math.min(b.getWidth(),b.getHeight())/2f;
                if(radius>0&&dx*dx+dy*dy<=radius*radius)b.performClick();
            }
        }
        private void track(int id,float x,float y){
            PointF prev=fingers.get(id);
            if(prev==null){fingers.put(id,new PointF(x,y));popAt(x,y);return;}
            float dx=x-prev.x,dy=y-prev.y;int n=Math.max(1,Math.min(100,(int)Math.ceil(Math.hypot(dx,dy)/Math.max(1,dp(6)))));
            for(int i=1;i<=n;i++)popAt(prev.x+dx*i/n,prev.y+dy*i/n);
            prev.set(x,y);
        }
        @Override public boolean onTouchEvent(MotionEvent event){
            getLocationInWindow(origin);int action=event.getActionMasked(),index=event.getActionIndex();
            if(action==MotionEvent.ACTION_DOWN)fingers.clear();
            switch(action){
                case MotionEvent.ACTION_DOWN:case MotionEvent.ACTION_POINTER_DOWN:track(event.getPointerId(index),event.getX(index),event.getY(index));return true;
                case MotionEvent.ACTION_MOVE:for(int j=0;j<event.getPointerCount();j++){int id=event.getPointerId(j);for(int h=0;h<event.getHistorySize();h++)track(id,event.getHistoricalX(j,h),event.getHistoricalY(j,h));track(id,event.getX(j),event.getY(j));}return true;
                case MotionEvent.ACTION_POINTER_UP:case MotionEvent.ACTION_UP:track(event.getPointerId(index),event.getX(index),event.getY(index));fingers.remove(event.getPointerId(index));if(action==MotionEvent.ACTION_UP)performClick();return true;
                case MotionEvent.ACTION_CANCEL:fingers.clear();return true;
                default:return true;
            }
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
    private void sort(){
        screen="sort";base("Colour Sort","Drag each piece home, or tap a piece and its matching tray.");
        TextView message=label("Pick any piece",15,MINT);root.addView(message);
        boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout area=new LinearLayout(this);area.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        root.addView(area,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout pieces=new LinearLayout(this);pieces.setOrientation(LinearLayout.VERTICAL);
        LinearLayout trays=new LinearLayout(this);trays.setOrientation(LinearLayout.VERTICAL);
        area.addView(pieces,landscape?new LinearLayout.LayoutParams(0,-1,1.3f):new LinearLayout.LayoutParams(-1,0,2f));
        area.addView(trays,landscape?new LinearLayout.LayoutParams(0,-1,1f):new LinearLayout.LayoutParams(-1,0,1.15f));
        final TextView[] selected={null};final int[] placed={0};int[] counts=new int[4];
        ArrayList<Integer> pool=new ArrayList<>();for(int c=0;c<4;c++)for(int i=0;i<4;i++)pool.add(c);Collections.shuffle(pool,random);
        int columns=landscape&&getResources().getConfiguration().screenWidthDp>=700?8:4,rows=16/columns;
        for(int r=0;r<rows;r++){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);
            pieces.addView(row,new LinearLayout.LayoutParams(-1,0,1));
            for(int col=0;col<columns;col++){
                final int k=pool.get(r*columns+col);
                TextView tile=label(SYMBOLS[k],landscape?22:29,COLORS[k]);tile.setGravity(Gravity.CENTER);tile.setBackground(sortPiece(k,false));tile.setTag(k);tile.setContentDescription(NAMES[k]+" piece");tile.setClickable(true);tile.setFocusable(true);
                tile.setOnClickListener(v->{if(!tile.isEnabled())return;if(selected[0]!=null&&selected[0].isEnabled())selected[0].setBackground(sortPiece((Integer)selected[0].getTag(),false));selected[0]=tile;tile.setBackground(sortPiece(k,true));message.setText("Selected: "+NAMES[k]);pulse(v);});
                tile.setOnTouchListener(new View.OnTouchListener(){
                    float downX,downY;boolean dragging;
                    @Override public boolean onTouch(View v,MotionEvent e){
                        if(!tile.isEnabled())return false;
                        switch(e.getActionMasked()){
                            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();dragging=false;return false;
                            case MotionEvent.ACTION_MOVE:
                                if(!dragging&&Math.hypot(e.getX()-downX,e.getY()-downY)>ViewConfiguration.get(MainActivity.this).getScaledTouchSlop()){
                                    dragging=tile.startDragAndDrop(android.content.ClipData.newPlainText("shape","local"),new View.DragShadowBuilder(tile),tile,0);
                                    if(dragging){tile.setPressed(false);tile.cancelPendingInputEvents();tile.setAlpha(.4f);return true;}
                                }return dragging;
                            case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:return dragging;
                            default:return dragging;
                        }
                    }
                });
                tile.setOnDragListener((v,event)->{if(event.getAction()==DragEvent.ACTION_DRAG_STARTED)return event.getLocalState()==tile;if(event.getAction()==DragEvent.ACTION_DRAG_ENDED){tile.setAlpha(1f);return true;}return true;});
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(tile,p);
            }
        }
        for(int r=0;r<2;r++){
            LinearLayout row=new LinearLayout(this);trays.addView(row,new LinearLayout.LayoutParams(-1,0,1));
            for(int c=0;c<2;c++){
                final int k=r*2+c;
                TextView bin=label(SYMBOLS[k]+" "+NAMES[k]+"  0/4",14,COLORS[k]);bin.setGravity(Gravity.CENTER);bin.setBackground(sortPiece(k,false));bin.setClickable(true);bin.setFocusable(true);
                java.util.function.Consumer<TextView> drop=t->{
                    if(t==null||!t.isEnabled()){message.setText("Choose a piece first.");return;}
                    if((Integer)t.getTag()!=k){message.setText("Try the "+NAMES[(Integer)t.getTag()]+" tray.");return;}
                    if(selected[0]!=null&&selected[0]!=t&&selected[0].isEnabled())selected[0].setBackground(sortPiece((Integer)selected[0].getTag(),false));
                    selected[0]=null;t.setEnabled(false);t.setAlpha(1f);t.setText("·");t.setTextColor(MUTED);t.setContentDescription("Sorted");t.setBackground(bg(BG,12));
                    counts[k]++;placed[0]++;bin.setText(SYMBOLS[k]+" "+NAMES[k]+"  "+counts[k]+"/4");pulse(bin,.85f+k*.11f);
                    bin.animate().scaleX(.93f).scaleY(.93f).setDuration(90).withEndAction(()->bin.animate().scaleX(1).scaleY(1).setDuration(150).start()).start();
                    message.setText(placed[0]==16?"Everything in its place.":placed[0]+" of 16 sorted");
                };
                bin.setOnClickListener(v->drop.accept(selected[0]));
                bin.setOnDragListener((v,event)->{
                    Object local=event.getLocalState();
                    if(!(local instanceof TextView))return false;
                    TextView t=(TextView)local;
                    if(!(t.getTag() instanceof Integer)||!pieces.isAttachedToWindow())return false;
                    switch(event.getAction()){
                        case DragEvent.ACTION_DRAG_STARTED:return true;
                        case DragEvent.ACTION_DRAG_ENTERED:bin.setBackground(sortPiece(k,(Integer)t.getTag()==k));return true;
                        case DragEvent.ACTION_DRAG_EXITED:bin.setBackground(sortPiece(k,false));return true;
                        case DragEvent.ACTION_DROP:drop.accept(t);return true;
                        case DragEvent.ACTION_DRAG_ENDED:bin.setBackground(sortPiece(k,false));return true;
                        default:return true;
                    }
                });
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(bin,p);
            }
        }footer("Shuffle again",this::sort);
    }
    private GradientDrawable sortPiece(int k,boolean highlighted){
        int color=COLORS[k];GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{highlighted?0xff405d70:0xff2c4359,0xff17293b});d.setCornerRadius(dp(15));d.setStroke(dp(highlighted?3:1),highlighted?color:0xff486071);return d;
    }
    private void clean(){
        screen="clean";base("Clean Sweep","Wipe away the dust to reveal a peaceful landscape.");
        TextView status=label("A fresh surface awaits.",16,MINT);root.addView(status);
        SweepView board=new SweepView(status);root.addView(board,new LinearLayout.LayoutParams(-1,0,1));footer("Make it dusty again",this::clean);
    }
    private class SweepView extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);final TextView status;
        int pointer=-1;float lastX,lastY;Bitmap dust;Canvas dustCanvas;
        SweepCoverage coverage;int[] sweepPixels;
        SweepView(TextView s){super(MainActivity.this);status=s;setContentDescription("Dusty landscape. Swipe to reveal it.");setFocusable(true);}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){
            super.onSizeChanged(w,h,ow,oh);if(w<=0||h<=0)return;
            float ratio=Math.min(1f,1024f/Math.max(w,h));dust=Bitmap.createBitmap(Math.max(1,(int)(w*ratio)),Math.max(1,(int)(h*ratio)),Bitmap.Config.ARGB_8888);dustCanvas=new Canvas(dust);
            dust.eraseColor(0xff86756a);Random grain=new Random(42);paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<6500;i++){paint.setColor(i%3==0?0xffa09181:0xff79695f);dustCanvas.drawCircle(grain.nextFloat()*dust.getWidth(),grain.nextFloat()*dust.getHeight(),.5f+grain.nextFloat()*2.5f,paint);}
            coverage=new SweepCoverage(dust.getWidth(),dust.getHeight());sweepPixels=new int[dust.getWidth()*dust.getHeight()];status.setText("Reveal the hidden landscape.");
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            paint.setShader(new LinearGradient(0,0,0,h,0xffb5e5dc,0xffebc6a7,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,paint);paint.setShader(null);
            paint.setColor(0xffffefc9);c.drawCircle(w*.72f,h*.23f,w*.105f,paint);
            landscape(c,w,h,0xff728f9a,new float[]{0,.55f,.17f,.23f,.38f,.52f,.59f,.19f,.86f,.47f,1,.29f});
            landscape(c,w,h,0xff426b79,new float[]{0,.62f,.18f,.45f,.34f,.66f,.60f,.38f,.8f,.61f,1,.46f});
            landscape(c,w,h,0xff315b63,new float[]{0,.75f,.23f,.57f,.44f,.75f,.7f,.54f,1,.74f});
            paint.setColor(0xff5fa9ae);c.drawRect(0,h*.77f,w,h,paint);
            paint.setColor(0xffacd8cc);paint.setStrokeWidth(dp(1));for(int i=0;i<8;i++){float y=h*(.79f+i*.025f),x=w*(.08f+(i%3)*.18f);c.drawLine(x,y,Math.min(w,x+w*.38f),y,paint);}
            if(dust!=null)c.drawBitmap(dust,null,new RectF(0,0,w,h),paint);
        }
        void landscape(Canvas c,float w,float h,int color,float[] xy){Path p=new Path();p.moveTo(0,h);for(int i=0;i<xy.length;i+=2)p.lineTo(xy[i]*w,xy[i+1]*h);p.lineTo(w,h);p.close();paint.setColor(color);c.drawPath(p,paint);}
        void brush(float ax,float ay,float bx,float by){
            if(dustCanvas==null||coverage==null||sweepPixels==null||getWidth()==0||getHeight()==0||coverage.isComplete())return;
            float radius=Math.min(dp(30),Math.min(getWidth(),getHeight())*.22f),sx=dust.getWidth()/(float)getWidth(),sy=dust.getHeight()/(float)getHeight();
            dustCanvas.save();dustCanvas.scale(sx,sy);paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(radius*2);dustCanvas.drawLine(ax,ay,bx,by,paint);dustCanvas.drawCircle(bx,by,radius,paint);paint.setXfermode(null);dustCanvas.restore();
            // Count the actual alpha-zero pixels changed by this brush stroke, not a coarse
            // sample grid. Include extra pixels around the scaled bounds for antialiasing.
            int left=Math.max(0,(int)Math.floor((Math.min(ax,bx)-radius)*sx)-2);
            int top=Math.max(0,(int)Math.floor((Math.min(ay,by)-radius)*sy)-2);
            int right=Math.min(dust.getWidth(),(int)Math.ceil((Math.max(ax,bx)+radius)*sx)+2);
            int bottom=Math.min(dust.getHeight(),(int)Math.ceil((Math.max(ay,by)+radius)*sy)+2);
            if(right>left&&bottom>top){
                int width=right-left,height=bottom-top;
                dust.getPixels(sweepPixels,0,width,left,top,width,height);
                coverage.update(left,top,width,height,sweepPixels);
            }
            // Never erase the entire bitmap to finish the sweep: only touch strokes remove dust.
            if(coverage.isComplete())status.setText("100% revealed. Spotless!");
            else status.setText(coverage.percent()+"% revealed");
            invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent e){switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:pointer=e.getPointerId(0);lastX=e.getX();lastY=e.getY();brush(lastX,lastY,lastX,lastY);pulse(this);return true;
            case MotionEvent.ACTION_MOVE:int p=e.findPointerIndex(pointer);if(p>=0){float x=e.getX(p),y=e.getY(p);brush(lastX,lastY,x,y);lastX=x;lastY=y;}return true;
            case MotionEvent.ACTION_POINTER_UP:if(e.getPointerId(e.getActionIndex())==pointer)pointer=-1;return true;
            case MotionEvent.ACTION_UP:performClick();pointer=-1;return true;
            case MotionEvent.ACTION_CANCEL:pointer=-1;return true;
            default:return true;}}
        @Override public boolean performClick(){super.performClick();return true;}
    }
    private void sand(){
        screen="sand";base("Sand Garden","Draw slowly to rake soft patterns. Start again whenever you like.");
        SandView garden=new SandView();root.addView(garden,new LinearLayout.LayoutParams(-1,0,1));footer("Smooth the sand",garden::reset);
        footer("Open Zen Machine",this::zen);
    }
    private void zen(){
        screen="zen";base("Zen Machine","One side draws, the other smooths. Make marks or simply watch.");
        final android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        final ZenMachineView machine=new ZenMachineView(this,prefs.getInt("zen_pattern",0),prefs.getInt("zen_speed",1),prefs.getBoolean("zen_arm",true),prefs.getInt("zen_palette",0),prefs.getInt("zen_rake",1));
        zenMachine=machine;
        ArrayList<View> headings=new ArrayList<>();for(int i=0;i<root.getChildCount();i++)headings.add(root.getChildAt(i));
        root.addView(machine,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=new LinearLayout(this);controls.setOrientation(LinearLayout.VERTICAL);
        LinearLayout first=new LinearLayout(this);first.setGravity(Gravity.CENTER_VERTICAL);
        TextView pattern=button("Pattern: "+ZenMachineView.PATTERNS[machine.pattern()],PANEL,TEXT,()->{});
        pattern.setOnClickListener(v->{machine.nextPattern();pattern.setText("Pattern: "+ZenMachineView.PATTERNS[machine.pattern()]);prefs.edit().putInt("zen_pattern",machine.pattern()).apply();});
        TextView speed=button("Speed: "+ZenMachineView.SPEEDS[machine.speed()],PANEL,TEXT,()->{});
        speed.setOnClickListener(v->{machine.nextSpeed();speed.setText("Speed: "+ZenMachineView.SPEEDS[machine.speed()]);prefs.edit().putInt("zen_speed",machine.speed()).apply();});
        zenControl(first,pattern);zenControl(first,speed);controls.addView(first);
        LinearLayout second=new LinearLayout(this);
        TextView pause=button("Pause",PANEL,TEXT,()->{});
        pause.setOnClickListener(v->{machine.togglePause();pause.setText(machine.isPaused()?"Resume":"Pause");});
        TextView arm=button(machine.showsArm()?"Hide arm":"Show arm",PANEL,TEXT,()->{});
        arm.setOnClickListener(v->{machine.toggleArm();arm.setText(machine.showsArm()?"Hide arm":"Show arm");prefs.edit().putBoolean("zen_arm",machine.showsArm()).apply();});
        zenControl(second,pause);zenControl(second,arm);zenControl(second,button("Clear",PANEL,TEXT,machine::reset));controls.addView(second);
        LinearLayout third=new LinearLayout(this);
        zenControl(third,button("Table settings",PANEL,TEXT,()->{
            LinearLayout options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);options.setPadding(dp(20),dp(10),dp(20),dp(10));
            options.addView(label("Sand colour",16,TEXT));
            RadioGroup sandChoices=new RadioGroup(this);
            for(int i=0;i<ZenMachineView.PALETTES.length;i++){RadioButton option=new RadioButton(this);option.setId(View.generateViewId());option.setText(ZenMachineView.PALETTES[i]);option.setTag(i);sandChoices.addView(option);if(i==machine.palette())sandChoices.check(option.getId());}
            sandChoices.setOnCheckedChangeListener((group,id)->{View choice=group.findViewById(id);if(choice!=null){int value=(Integer)choice.getTag();machine.setPalette(value);prefs.edit().putInt("zen_palette",value).apply();}});
            options.addView(sandChoices);options.addView(label("Rake spacing",16,TEXT));
            RadioGroup rakeChoices=new RadioGroup(this);
            for(int i=0;i<ZenMachineView.RAKES.length;i++){RadioButton option=new RadioButton(this);option.setId(View.generateViewId());option.setText(ZenMachineView.RAKES[i]);option.setTag(i);rakeChoices.addView(option);if(i==machine.rake())rakeChoices.check(option.getId());}
            rakeChoices.setOnCheckedChangeListener((group,id)->{View choice=group.findViewById(id);if(choice!=null){int value=(Integer)choice.getTag();machine.setRake(value);prefs.edit().putInt("zen_rake",value).apply();}});
            options.addView(rakeChoices);ScrollView scroller=new ScrollView(this);scroller.addView(options);
            new android.app.AlertDialog.Builder(this).setTitle("Make it yours").setView(scroller).setPositiveButton("Done",null).show();
        }));
        TextView watch=button("Watch",PANEL,TEXT,()->{});zenControl(third,watch);controls.addView(third);
        final View controlsContainer;
        // In landscape put controls beside the table so the circular play area keeps its height.
        if(getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE){
            root.removeView(machine);LinearLayout horizontal=new LinearLayout(this);
            horizontal.setGravity(Gravity.CENTER_VERTICAL);horizontal.addView(machine,new LinearLayout.LayoutParams(0,-1,1));
            ScrollView sideScroll=new ScrollView(this);sideScroll.addView(controls);sideScroll.setFillViewport(false);
            LinearLayout.LayoutParams side=new LinearLayout.LayoutParams(dp(270),-1);side.leftMargin=dp(8);horizontal.addView(sideScroll,side);root.addView(horizontal,new LinearLayout.LayoutParams(-1,0,1));controlsContainer=sideScroll;
        }else {root.addView(controls);controlsContainer=controls;}
        TextView leave=button("Show controls",PANEL,TEXT,()->{});leave.setTextSize(13);leave.setVisibility(View.GONE);
        LinearLayout.LayoutParams leaveParams=new LinearLayout.LayoutParams(dp(150),dp(48));leaveParams.gravity=Gravity.CENTER;root.addView(leave,leaveParams);
        final Runnable restore=()->{for(View view:headings)view.setVisibility(View.VISIBLE);controlsContainer.setVisibility(View.VISIBLE);leave.setVisibility(View.GONE);machine.setKeepScreenOn(false);exitZenWatch=null;};
        leave.setOnClickListener(v->restore.run());
        watch.setOnClickListener(v->{for(View view:headings)view.setVisibility(View.GONE);controlsContainer.setVisibility(View.GONE);leave.setVisibility(View.VISIBLE);machine.setKeepScreenOn(true);exitZenWatch=restore;});
    }
    private void zenControl(LinearLayout row,TextView control){
        control.setTextSize(13);control.setPadding(dp(6),dp(5),dp(6),dp(5));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);p.setMargins(dp(3),dp(4),dp(3),0);row.addView(control,p);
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
        screen="water";base("Zen Ripples","Tap or trail your fingers across the water. Let the waves fade.");
        WaterView view=new WaterView();waterView=view;root.addView(view,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=new LinearLayout(this);
        TextView scene=button("Pond: "+WaterView.SCENES[view.scene],PANEL,TEXT,()->{});
        scene.setOnClickListener(v->{view.scene=(view.scene+1)%WaterView.SCENES.length;view.rebuild();getPreferences(MODE_PRIVATE).edit().putInt("water_scene",view.scene).apply();scene.setText("Pond: "+WaterView.SCENES[view.scene]);});
        TextView rain=button("Rain: Off",PANEL,TEXT,()->{});rain.setOnClickListener(v->{view.rain=!view.rain;view.nextRain=0;rain.setText(view.rain?"Rain: On":"Rain: Off");view.invalidate();});
        zenControl(controls,scene);zenControl(controls,rain);zenControl(controls,button("Still water",PANEL,TEXT,()->{view.rings.clear();view.invalidate();}));root.addView(controls);
    }
    private static class Ring {final float x,y,strength;final long born;Ring(float x,float y,long born,float strength){this.x=x;this.y=y;this.born=born;this.strength=strength;}}
    private class WaterView extends View {
        static final String[] SCENES={"Lagoon","Twilight","Jade"};
        final int[][] colors={{0xff4b939c,0xff224a65,0xff102e45},{0xff78779c,0xff403b6a,0xff24263e},{0xff619e83,0xff285f5c,0xff123f49}};
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        final ArrayList<Ring> rings=new ArrayList<>();final Path edge=new Path();final Random rainRandom=new Random();
        Bitmap background;int scene;boolean rain=false,active=true;long nextRain=0;final android.util.SparseLongArray lastTouch=new android.util.SparseLongArray();
        WaterView(){super(MainActivity.this);scene=Math.max(0,Math.min(SCENES.length-1,getPreferences(MODE_PRIVATE).getInt("water_scene",0)));setContentDescription("Water pond. Touch or drag to create ripples.");setFocusable(true);}
        void setHostActive(boolean value){active=value;nextRain=0;if(value)invalidate();}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);edge.reset();edge.addRoundRect(0,0,w,h,dp(20),dp(20),Path.Direction.CW);rebuild();}
        void rebuild(){
            int w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            float ratio=Math.min(1f,1000f/Math.max(w,h));int bw=Math.max(1,(int)(w*ratio)),bh=Math.max(1,(int)(h*ratio));
            if(background==null||background.getWidth()!=bw||background.getHeight()!=bh)background=Bitmap.createBitmap(bw,bh,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(background);paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
            paint.setShader(new LinearGradient(0,0,bw,bh,colors[scene],null,Shader.TileMode.CLAMP));c.drawRect(0,0,bw,bh,paint);paint.setShader(null);
            paint.setShader(new RadialGradient(bw*.23f,bh*.16f,Math.max(bw,bh)*.65f,new int[]{0x32f2e6c8,0x00f2e6c8},null,Shader.TileMode.CLAMP));c.drawRect(0,0,bw,bh,paint);paint.setShader(null);
            Random grain=new Random(82);
            for(int n=0;n<1100;n++){float x=grain.nextFloat()*bw,y=grain.nextFloat()*bh;paint.setColor(n%2==0?0x0effffff:0x10000000);c.drawOval(x,y,x+1+grain.nextFloat()*5,y+1+grain.nextFloat()*1.5f,paint);}
            paint.setColor(Color.WHITE);invalidate();
        }
        void add(float x,float y,long now,float strength){if(rings.size()>=48)rings.remove(0);rings.add(new Ring(x,y,now,strength));}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);if(getWidth()<=0||getHeight()<=0)return;
            long now=android.os.SystemClock.uptimeMillis();
            if(active&&rain&&(nextRain==0||now>=nextRain)){add(getWidth()*(.08f+rainRandom.nextFloat()*.84f),getHeight()*(.08f+rainRandom.nextFloat()*.84f),now,.52f+rainRandom.nextFloat()*.25f);nextRain=now+450+rainRandom.nextInt(850);}
            c.save();c.clipPath(edge);paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
            if(background!=null)c.drawBitmap(background,null,new RectF(0,0,getWidth(),getHeight()),paint);else c.drawColor(colors[scene][1]);
            float extent=Math.min(getWidth(),getHeight())*.72f;
            for(Iterator<Ring> it=rings.iterator();it.hasNext();){
                Ring ring=it.next();float age=(now-ring.born)/3200f;if(age>=1.3f){it.remove();continue;}
                for(int i=0;i<4;i++){float t=age-i*.09f;if(t<0||t>=1)continue;
                    float fade=(1-t)*(1-t)*ring.strength;float radius=dp(4)+extent*(.8f*t+.2f*(float)Math.sqrt(t))*ring.strength;
                    paint.setStyle(Paint.Style.STROKE);paint.setColor(Color.argb((int)(92*fade),10,34,55));paint.setStrokeWidth(dp(3));c.drawCircle(ring.x,ring.y+dp(1),radius,paint);
                    paint.setColor(Color.argb((int)(195*fade),208,247,241));paint.setStrokeWidth(Math.max(.7f,dp(1.7f)*(1-t*.6f)));c.drawCircle(ring.x,ring.y,radius,paint);
                    paint.setColor(Color.argb((int)(40*fade),183,231,225));paint.setStrokeWidth(dp(5));c.drawCircle(ring.x,ring.y,radius+dp(2),paint);
                }
            }
            c.restore();paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
            if(active&&isShown()&&getWindowVisibility()==VISIBLE&&(rain||!rings.isEmpty()))postInvalidateOnAnimation();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            long now=android.os.SystemClock.uptimeMillis();int a=e.getActionMasked(),index=e.getActionIndex();
            switch(a){
                case MotionEvent.ACTION_DOWN:case MotionEvent.ACTION_POINTER_DOWN:
                    int id=e.getPointerId(index);lastTouch.put(id,now);add(e.getX(index),e.getY(index),now,1f);pulse(this,.85f+random.nextFloat()*.3f);invalidate();return true;
                case MotionEvent.ACTION_MOVE:
                    for(int j=0;j<e.getPointerCount();j++){int pid=e.getPointerId(j);if(now-lastTouch.get(pid,0)>=110){lastTouch.put(pid,now);add(e.getX(j),e.getY(j),now,.7f);}}invalidate();return true;
                case MotionEvent.ACTION_POINTER_UP:lastTouch.delete(e.getPointerId(index));return true;
                case MotionEvent.ACTION_UP:lastTouch.clear();performClick();return true;
                case MotionEvent.ACTION_CANCEL:lastTouch.clear();return true;
                default:return true;
            }
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
