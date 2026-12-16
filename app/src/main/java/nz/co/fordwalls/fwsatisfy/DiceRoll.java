package nz.co.fordwalls.fwsatisfy;

import java.util.Random;

/** Sample final faces once. Rendering uses a separate stream and never re-rolls a held die. */
final class DiceRoll {
    static final int[] SIDES={4,6,8,10,12,20};

    static boolean sample(Random outcomes,int[] values,boolean[] held,int count,int sides) {
        boolean rolled=false;
        for(int i=0;i<count;i++){
            if(held[i])continue;
            values[i]=1+outcomes.nextInt(sides);
            rolled=true;
        }
        return rolled;
    }
    static int total(int[] values,int count){
        int sum=0;
        for(int i=0;i<count;i++)sum+=values[i];
        return sum;
    }
}
