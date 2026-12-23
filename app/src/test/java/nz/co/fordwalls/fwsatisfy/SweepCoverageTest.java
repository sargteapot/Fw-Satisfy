package nz.co.fordwalls.fwsatisfy;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class SweepCoverageTest {
    @Test public void reachesOriginalCompletionEvenIfThereAreGapsBetweenSampleRows(){
        SweepCoverage c=new SweepCoverage();
        // Centres are ten pixels apart; one-pixel strokes leave unswept gaps.
        for(int row=0;row<64;row++){
            float y=row*10+5;
            c.recordStroke(0,y,480,y,1,480,640);
        }
        assertEquals(100,c.percent());
        assertEquals(64*48,c.sampledCount());
        // Further touch strokes do not reset or lower the displayed completion.
        c.recordStroke(0,0,480,0,1,480,640);
        assertEquals(100,c.percent());
    }

    @Test public void lastOriginalSampleChangesNinetyNineToOneHundred(){
        SweepCoverage c=new SweepCoverage();
        for(int row=0;row<63;row++)c.recordStroke(0,row+.5f,48,row+.5f,.2f,48,64);
        c.recordStroke(0,63.5f,46.5f,63.5f,.2f,48,64);
        assertEquals(64*48-1,c.sampledCount());
        assertEquals(99,c.percent());
        c.recordStroke(47.5f,63.5f,47.5f,63.5f,.2f,48,64);
        assertEquals(100,c.percent());
    }

    @Test public void repeatedStrokesDoNotIncreaseCoverageTwice(){
        SweepCoverage c=new SweepCoverage();
        c.recordStroke(0,.5f,48,.5f,.2f,48,64);
        assertEquals(48,c.sampledCount());
        c.recordStroke(0,.5f,48,.5f,.2f,48,64);
        assertEquals(48,c.sampledCount());
        assertEquals(1,c.percent());
    }

    @Test public void resetCreatesFreshProgress(){
        SweepCoverage c=new SweepCoverage();
        c.recordStroke(0,0,48,64,100,48,64);
        assertEquals(100,c.percent());
        assertEquals(0,new SweepCoverage().percent());
    }

    @Test public void matchesLegacySampleGridAfterEveryStroke(){
        Random random=new Random(88);
        for(int[] size:new int[][]{{320,640},{720,240},{1032,1368}}){
            int w=size[0],h=size[1],count=0;
            boolean[][] legacy=new boolean[64][48];
            SweepCoverage c=new SweepCoverage();
            for(int n=0;n<80;n++){
                float ax=random.nextFloat()*w,ay=random.nextFloat()*h;
                float bx=random.nextFloat()*w,by=random.nextFloat()*h,radius=Math.min(30,Math.min(w,h)*.22f);
                c.recordStroke(ax,ay,bx,by,radius,w,h);
                float dx=bx-ax,dy=by-ay,len=dx*dx+dy*dy;
                for(int y=0;y<64;y++)for(int x=0;x<48;x++)if(!legacy[y][x]){
                    float px=(x+.5f)*w/48f,py=(y+.5f)*h/64f,t=len==0?0:Math.max(0,Math.min(1,((px-ax)*dx+(py-ay)*dy)/len));
                    float ex=px-ax-t*dx,ey=py-ay-t*dy;
                    if(ex*ex+ey*ey<=radius*radius){legacy[y][x]=true;count++;}
                }
                assertEquals(count,c.sampledCount());
                assertEquals(count*100/(64*48),c.percent());
            }
        }
    }
}
