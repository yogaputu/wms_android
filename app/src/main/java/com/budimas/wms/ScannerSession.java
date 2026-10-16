package com.budimas.wms;

/** One scan at a time; never apply a late result to a different warehouse form. */
final class ScannerSession {
    private int sequence;
    private int active;
    private String screen = "";

    int begin(String currentScreen) {
        if (active != 0) return 0;
        screen = currentScreen;
        active = ++sequence;
        return active;
    }

    boolean matches(int ticket, String currentScreen) {
        return ticket != 0 && active == ticket && screen.equals(currentScreen);
    }

    void finish(int ticket) {
        if (ticket == active) active = 0;
    }
}
