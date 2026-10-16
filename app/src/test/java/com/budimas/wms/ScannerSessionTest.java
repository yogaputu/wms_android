package com.budimas.wms;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScannerSessionTest {
    @Test public void oneScanAtATime() {
        ScannerSession session = new ScannerSession();
        int ticket = session.begin("loading");
        assertTrue(ticket > 0);
        assertEquals(0, session.begin("picking"));
        assertTrue(session.matches(ticket, "loading"));
    }
    @Test public void changedFormDoesNotReceiveScan() {
        ScannerSession session = new ScannerSession();
        int ticket = session.begin("loading");
        assertFalse(session.matches(ticket, "picking"));
    }
    @Test public void cancelAllowsNewScanAndLateResultIsIgnored() {
        ScannerSession session = new ScannerSession();
        int old = session.begin("picking"); session.finish(old);
        int next = session.begin("picking");
        assertFalse(session.matches(old, "picking"));
        session.finish(old);
        assertTrue(session.matches(next, "picking"));
    }
    @Test public void successfulResultCannotBeAppliedTwice() {
        ScannerSession session = new ScannerSession();
        int ticket = session.begin("stock_opname"); session.finish(ticket);
        assertFalse(session.matches(ticket, "stock_opname"));
    }
    @Test public void recreatedActivityDiscardsOldFormResult() {
        ScannerSession recreated = new ScannerSession();
        assertFalse(recreated.matches(1, "dashboard"));
        assertFalse(recreated.matches(0, "dashboard"));
    }
}
