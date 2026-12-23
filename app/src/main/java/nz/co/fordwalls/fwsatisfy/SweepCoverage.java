package nz.co.fordwalls.fwsatisfy;

/** Original 64 x 48 coverage metric, independent of the dust bitmap and brush availability. */
final class SweepCoverage {
    static final int ROWS=64,COLS=48,TOTAL=ROWS*COLS;
    private final boolean[][] cleared=new boolean[ROWS][COLS];
    private int count;

    /** Only records sampled progress; the caller always performs the actual brush stroke. */
    void recordStroke(float ax,float ay,float bx,float by,float radius,int width,int height){
        if(count==TOTAL||width<=0||height<=0)return;
        float dx=bx-ax,dy=by-ay,len=dx*dx+dy*dy;
        for(int y=0;y<ROWS;y++)for(int x=0;x<COLS;x++)if(!cleared[y][x]){
            float px=(x+.5f)*width/48f,py=(y+.5f)*height/64f;
            float t=len==0?0:Math.max(0,Math.min(1,((px-ax)*dx+(py-ay)*dy)/len));
            float ex=px-ax-t*dx,ey=py-ay-t*dy;
            if(ex*ex+ey*ey<=radius*radius){cleared[y][x]=true;count++;}
        }
    }

    int percent(){return count*100/TOTAL;}
    int sampledCount(){return count;}
}
