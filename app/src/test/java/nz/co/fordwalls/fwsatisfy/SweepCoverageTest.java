package nz.co.fordwalls.fwsatisfy;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;

public class SweepCoverageTest {
    @Test public void lastDustPixelDoesNotAutoComplete(){
        SweepCoverage coverage=new SweepCoverage(100,100);
        int[] pixels=new int[10000];
        pixels[9999]=0xff86756a;
        coverage.update(0,0,100,100,pixels);
        assertEquals(1,coverage.remaining());
        assertEquals(99,coverage.percent());
        assertFalse(coverage.isComplete());
        coverage.update(99,99,1,1,new int[]{0});
        assertEquals(0,coverage.remaining());
        assertEquals(100,coverage.percent());
        assertTrue(coverage.isComplete());
    }

    @Test public void partiallyTransparentEdgeStillCountsAsDust(){
        SweepCoverage coverage=new SweepCoverage(2,2);
        coverage.update(0,0,2,2,new int[]{0,0,0,0x01000000});
        assertEquals(1,coverage.remaining());
        assertEquals(75,coverage.percent());
        assertFalse(coverage.isComplete());
        coverage.update(1,1,1,1,new int[]{0x00000000});
        assertTrue(coverage.isComplete());
    }

    @Test public void overlappingBrushRectanglesCountEachPixelOnlyOnce(){
        SweepCoverage coverage=new SweepCoverage(5,4);
        coverage.update(0,0,3,2,new int[6]);
        coverage.update(1,1,3,2,new int[6]);
        assertEquals(10,coverage.remaining());
        assertEquals(50,coverage.percent());
        coverage.update(1,1,3,2,new int[6]);
        assertEquals(10,coverage.remaining());
    }

    @Test public void dirtyRectangleUsesPackedRowsAndBoardOffsets(){
        SweepCoverage coverage=new SweepCoverage(5,3);
        int[] pixels={0xff000000,0,0,0xff000000};
        coverage.update(3,1,2,2,pixels);
        assertEquals(13,coverage.remaining());
        coverage.update(4,1,1,1,new int[]{0});
        assertEquals(13,coverage.remaining());
        coverage.update(3,2,1,1,new int[]{0});
        assertEquals(13,coverage.remaining());
        coverage.update(4,2,1,1,new int[]{0});
        assertEquals(12,coverage.remaining());
    }

    @Test public void freshBoardStartsFullyDustyAndTransparentColorDoesNotMatter(){
        SweepCoverage coverage=new SweepCoverage(4,4);
        assertEquals(0,coverage.percent());
        int[] pixels=new int[16];
        Arrays.fill(pixels,0x00abcdef);
        coverage.update(0,0,4,4,pixels);
        assertTrue(coverage.isComplete());
        assertEquals(0,new SweepCoverage(4,4).percent());
    }
}
