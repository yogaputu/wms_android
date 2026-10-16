package com.budimas.wms;
import org.junit.Test;
import static org.junit.Assert.*;
public class LoadingAllocationTest {
    @Test public void conversionAndLoosePieces() { assertEquals(140,LoadingAllocation.pieces(3,20,40));assertEquals(20,LoadingAllocation.pieces(0,20,40)); }
    @Test public void rejectsBadValues() { assertEquals(-1,LoadingAllocation.whole(""));assertEquals(-1,LoadingAllocation.whole("1.2"));assertEquals(-1,LoadingAllocation.pieces(1,40,40));assertEquals(-1,LoadingAllocation.pieces(-1,0,40));assertEquals(-1,LoadingAllocation.pieces(Integer.MAX_VALUE,0,40)); }
}
