package com.budimas.wms;
import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class QcPalletAllocationTest {
    private QcPalletAllocation row(int id, String qty) { QcPalletAllocation r = new QcPalletAllocation(qty); r.palletId = id; return r; }
    @Test public void permitsSeveralPhysicalPallets() { assertNull(QcPalletAllocation.validate(Arrays.asList(row(1,"30"),row(3,"9")),39)); }
    @Test public void rejectsDuplicateDestination() { assertNotNull(QcPalletAllocation.validate(Arrays.asList(row(1,"30"),row(1,"9")),39)); }
    @Test public void rejectsMissingAndUnequalSplit() {
        assertNotNull(QcPalletAllocation.validate(Arrays.asList(row(0,"39")),39));
        assertNotNull(QcPalletAllocation.validate(Arrays.asList(row(1,"38")),39));
    }
    @Test public void rejectsInvalidQuantities() { for (String s : Arrays.asList("", "1.5", "-1", "0", "999999999999")) assertNotNull(QcPalletAllocation.validate(Arrays.asList(row(1,s)),39)); }
    @Test public void allBadRequiresNoGoodPallet() { assertNull(QcPalletAllocation.validate(null,0)); }
    @Test public void validatesOptionalMeasuredWeight() {
        QcPalletAllocation r = row(1,"39"); r.weightKg="1.250";
        assertNull(QcPalletAllocation.validate(Arrays.asList(r),39));
        for (String weight : Arrays.asList("0","-1","1.0001","NaN","1000000001")) {
            r.weightKg=weight;assertNotNull(QcPalletAllocation.validate(Arrays.asList(r),39));
        }
    }
}
