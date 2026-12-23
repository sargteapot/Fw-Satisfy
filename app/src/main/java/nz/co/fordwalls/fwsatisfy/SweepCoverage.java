package nz.co.fordwalls.fwsatisfy;

import java.util.BitSet;

/** Exact progress for a dust bitmap whose opacity can only decrease during brushing. */
final class SweepCoverage {
    private final int bitmapWidth, bitmapHeight, total;
    private final BitSet cleared;
    private int remaining;

    SweepCoverage(int width,int height){
        if(width<=0||height<=0)throw new IllegalArgumentException("Invalid dust dimensions");
        bitmapWidth=width;bitmapHeight=height;total=Math.multiplyExact(width,height);
        cleared=new BitSet(total);remaining=total;
    }

    /** Read the packed ARGB pixels of a changed rectangle, counting each fully clear pixel once. */
    void update(int left,int top,int width,int height,int[] pixels){
        if(left<0||top<0||width<=0||height<=0||left>bitmapWidth-width||top>bitmapHeight-height||pixels.length<width*height)
            throw new IllegalArgumentException("Invalid dust region");
        for(int y=0;y<height;y++){
            int pixel=y*width,index=(top+y)*bitmapWidth+left;
            for(int x=0;x<width;x++,pixel++,index++){
                if((pixels[pixel]>>>24)==0&&!cleared.get(index)){
                    cleared.set(index);remaining--;
                }
            }
        }
    }

    int remaining(){return remaining;}
    int percent(){return (int)((total-remaining)*100L/total);}
    boolean isComplete(){return remaining==0;}
}
