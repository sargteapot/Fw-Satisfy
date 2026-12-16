package nz.co.fordwalls.fwsatisfy;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class DiceRollTest {
    @Test public void allSizesAndSidesStayInRange(){
        Random random=new Random(413);
        for(int sides:DiceRoll.SIDES)for(int count=1;count<=6;count++){
            int[] values=new int[6];
            for(int roll=0;roll<1000;roll++){
                assertTrue(DiceRoll.sample(random,values,new boolean[6],count,sides));
                int sum=0;
                for(int i=0;i<count;i++){
                    assertTrue(values[i]>=1&&values[i]<=sides);
                    sum+=values[i];
                }
                assertEquals(sum,DiceRoll.total(values,count));
            }
        }
    }
    @Test public void heldAndHiddenFacesNeverChange(){
        int[] values={4,2,3,5,1,1};
        boolean[] held={true,false,true,false,false,false};
        Random random=new Random(472),expected=new Random(472);
        for(int i=0;i<20;i++){
            assertTrue(DiceRoll.sample(random,values,held,3,6));
            assertArrayEquals(new int[]{4,1+expected.nextInt(6),3,5,1,1},values);
        }
        held[1]=true;
        assertFalse(DiceRoll.sample(random,values,held,3,6));
        assertEquals(expected.nextInt(),random.nextInt());
    }
}
