package nz.co.fordwalls.fwsatisfy;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** An offline dice toy. Final outcomes are sampled independently of animation. */
final class DiceTableView extends View {
    static final int[] SIDES=DiceRoll.SIDES;
    static final String[] THEMES={"Ivory","Ocean","Rose","Jade"};
    private final int[] faceColors={0xfff3e7ce,0xffa9c8ee,0xffefb3b6,0xffa9dac5};
    private final int[] edgeColors={0xffbfa984,0xff527aa6,0xffad6b78,0xff538b7e};
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random outcomes=new Random(), visuals=new Random();
    private final RectF bounds=new RectF();
    private final int[] values=new int[6],shown=new int[6];
    private final boolean[] held=new boolean[6];
    private final RectF[] targets={new RectF(),new RectF(),new RectF(),new RectF(),new RectF(),new RectF()};
    private final java.util.ArrayDeque<String> history=new java.util.ArrayDeque<>();
    private boolean hasRolled=false;
    private int count=2,sides=6,theme=0;
    private long start=0,lastTick=0;
    private boolean active=true;
    private Shader felt;
    private Runnable changed;
    DiceTableView(Context context,int count,int sides,int theme){
        super(context);this.count=Math.max(1,Math.min(6,count));
        for(int n:SIDES)if(n==sides)this.sides=n;
        this.theme=Math.max(0,Math.min(THEMES.length-1,theme));
        setFocusable(true);setContentDescription("Dice table. Tap to roll the dice.");
        setOnClickListener(v->roll());reset();
    }
    void setChanged(Runnable callback){changed=callback;notifyChanged();}
    int count(){return count;} int sides(){return sides;} int theme(){return theme;}
    boolean rolling(){return start!=0;}
    int total(){return DiceRoll.total(values,count);}
    String results(){StringBuilder s=new StringBuilder();for(int i=0;i<count;i++){if(i>0)s.append(" + ");s.append(values[i]);}return s.toString();}
    boolean hasRolled(){return hasRolled;}
    int heldCount(){int n=0;for(int i=0;i<count;i++)if(held[i])n++;return n;}
    String[] history(){return history.toArray(new String[0]);}
    void clearHolds(){if(rolling())return;java.util.Arrays.fill(held,false);notifyChanged();invalidate();}
    private void notifyChanged(){setContentDescription(rolling()?"Dice rolling":!hasRolled?"Dice table. Roll to begin.":"Dice: "+results()+". Total "+total()+". Held: "+heldCount()+". Tap a die to hold or release; tap empty felt to roll.");if(changed!=null)changed.run();}
    private void reset(){start=0;hasRolled=false;java.util.Arrays.fill(held,false);for(int i=0;i<6;i++){values[i]=1;shown[i]=1;}notifyChanged();invalidate();}
    void setCount(int n){if(rolling())return;count=Math.max(1,Math.min(6,n));reset();}
    void nextSides(){if(rolling())return;int i=0;while(SIDES[i]!=sides)i++;sides=SIDES[(i+1)%SIDES.length];reset();}
    void nextTheme(){theme=(theme+1)%THEMES.length;invalidate();}
    void roll(){if(rolling()||!active||!DiceRoll.sample(outcomes,values,held,count,sides))return;for(int i=0;i<count;i++)if(!held[i])shown[i]=1+visuals.nextInt(sides);start=SystemClock.uptimeMillis();lastTick=start;notifyChanged();invalidate();}
    private void finishRoll(){if(!rolling())return;start=0;hasRolled=true;System.arraycopy(values,0,shown,0,count);history.addFirst(count+"D"+sides+": "+results()+" = "+total()+(heldCount()>0?" ("+heldCount()+" held)":""));while(history.size()>20)history.removeLast();notifyChanged();}
    void setHostActive(boolean value){active=value;if(!value&&rolling())finishRoll();if(value)invalidate();}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();setHostActive(hasWindowFocus());}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);setHostActive(focused);}
    @Override protected void onDetachedFromWindow(){setHostActive(false);super.onDetachedFromWindow();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);felt=new RadialGradient(w*.45f,h*.42f,Math.max(1,Math.max(w,h)*.78f),new int[]{0xff32675d,0xff183e3a,0xff102b2c},null,Shader.TileMode.CLAMP);}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
        paint.setColor(Color.WHITE);paint.setShader(felt);c.drawRoundRect(0,0,w,h,22,22,paint);paint.setShader(null);
        long now=SystemClock.uptimeMillis();float t=rolling()?Math.min(1,(now-start)/950f):1f;
        if(rolling()&&t>=1)finishRoll();
        else if(rolling()&&now-lastTick>=55+100*t){for(int i=0;i<count;i++)if(!held[i])shown[i]=1+visuals.nextInt(sides);lastTick=now;}
        int columns=count==1?1:count<=4?2:3;if(w>h*1.5f)columns=Math.min(count,3);
        int rows=(count+columns-1)/columns;float cellW=w/columns,cellH=h/rows,edge=Math.min(cellW,cellH)*.70f;
        for(int i=0;i<count;i++){
            int row=i/columns,inRow=Math.min(columns,count-row*columns);
            float cx=w/2+(i%columns-(inRow-1)/2f)*cellW,cy=(row+.5f)*cellH;
            targets[i].set(cx-edge/2,cy-edge/2,cx+edge/2,cy+edge/2);
            float bounce=rolling()&&!held[i]?(1-t)*(float)Math.abs(Math.sin(t*7*Math.PI+i*.65))*edge*.14f:0;
            float tilt=rolling()&&!held[i]?(1-t)*22f*(float)Math.sin(t*10*Math.PI+i):0;
            c.save();c.translate(cx,cy-bounce);c.rotate(tilt);
            drawDie(c,edge,shown[i]);if(held[i]){paint.setStyle(Paint.Style.STROKE);paint.setColor(0xff8dd9ce);paint.setStrokeWidth(Math.max(2f,edge*.035f));c.drawRoundRect(-edge*.54f,-edge*.54f,edge*.54f,edge*.54f,edge*.16f,edge*.16f,paint);paint.setStyle(Paint.Style.FILL);}c.restore();
        }
        if(rolling()&&active&&isShown())postInvalidateOnAnimation();
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent event){
        if(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN)return true;
        if(event.getActionMasked()==android.view.MotionEvent.ACTION_UP){
            if(!rolling()&&active){
                if(hasRolled){for(int i=0;i<count;i++)if(targets[i].contains(event.getX(),event.getY())){held[i]=!held[i];notifyChanged();invalidate();return true;}}
                performClick();
            }return true;
        }return true;
    }
    @Override public boolean performClick(){return super.performClick();}
    private void drawDie(Canvas c,float edge,int value){
        float r=edge*.5f;bounds.set(-r,-r,r,r);
        paint.setColor(0x55000000);c.drawRoundRect(-r+3,-r+7,r+3,r+7,edge*.14f,edge*.14f,paint);
        paint.setColor(edgeColors[theme]);c.drawRoundRect(bounds,edge*.15f,edge*.15f,paint);
        paint.setColor(faceColors[theme]);c.drawRoundRect(-r+edge*.04f,-r+edge*.03f,r-edge*.04f,r-edge*.07f,edge*.13f,edge*.13f,paint);
        paint.setColor(0x60ffffff);c.drawRoundRect(-r+edge*.12f,-r+edge*.07f,r-edge*.12f,-r+edge*.12f,edge*.025f,edge*.025f,paint);
        paint.setColor(0xff223041);
        if(sides==6){
            float q=edge*.23f,p=edge*.065f;
            if(value%2==1)c.drawCircle(0,0,p,paint);
            if(value>=2){c.drawCircle(-q,-q,p,paint);c.drawCircle(q,q,p,paint);}
            if(value>=4){c.drawCircle(q,-q,p,paint);c.drawCircle(-q,q,p,paint);}
            if(value==6){c.drawCircle(-q,0,p,paint);c.drawCircle(q,0,p,paint);}
        }else{
            paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(edge*.37f);c.drawText(Integer.toString(value),0,-(paint.ascent()+paint.descent())/2,paint);
            paint.setTextSize(edge*.12f);c.drawText("D"+sides,0,edge*.35f,paint);
        }
    }
}
