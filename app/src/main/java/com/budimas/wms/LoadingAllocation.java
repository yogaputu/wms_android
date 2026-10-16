package com.budimas.wms;

/** Exact carton/loose-piece arithmetic; invalid input must not become zero. */
public final class LoadingAllocation {
    private LoadingAllocation() {}
    public static int whole(String value) {
        if (value == null || !value.matches("[0-9]+")) return -1;
        try { return Integer.parseInt(value); } catch (NumberFormatException error) { return -1; }
    }
    public static int pieces(int cartons, int loose, int factor) {
        if (cartons < 0 || loose < 0 || factor < 1 || loose >= factor) return -1;
        long total = (long) cartons * factor + loose;
        return total > Integer.MAX_VALUE ? -1 : (int) total;
    }
}
