package com.budimas.wms;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.math.BigDecimal;

/** Explicit physical QC split; never derives a destination from free capacity. */
public final class QcPalletAllocation {
    public int palletId;
    public String code = "";
    public String quantity;
    public String weightKg = "";
    public QcPalletAllocation(String quantity) { this.quantity = quantity; }
    public static int pcs(String value) {
        if (value == null || !value.trim().matches("[0-9]+")) return -1;
        try { return Integer.parseInt(value.trim()); } catch (NumberFormatException e) { return -1; }
    }
    public static String validate(List<QcPalletAllocation> rows, int good) {
        if (good == 0) return null;
        if (good < 0 || rows == null || rows.isEmpty() || rows.size() > 100) return "Isi pembagian GOOD per pallet tujuan fisik.";
        Set<Integer> ids = new HashSet<>();
        long total = 0;
        for (QcPalletAllocation row : rows) {
            if (row.palletId <= 0) return "Pilih pallet tujuan fisik untuk setiap pembagian GOOD.";
            if (!ids.add(row.palletId)) return "Pallet tujuan tidak boleh duplikat.";
            int qty = pcs(row.quantity);
            if (qty <= 0) return "Jumlah GOOD setiap pallet harus PCS bulat lebih dari 0.";
            if (row.weightKg != null && !row.weightKg.trim().isEmpty()) {
                String weight = row.weightKg.trim();
                if (!weight.matches("[0-9]+(\\.[0-9]{1,3})?")) return "Berat GOOD harus kg positif, maksimal 3 angka desimal.";
                BigDecimal kg = new BigDecimal(weight);
                if (kg.signum() <= 0 || kg.compareTo(new BigDecimal("1000000000")) > 0) return "Berat GOOD tidak valid.";
            }
            total += qty;
        }
        return total == good ? null : "Total pembagian pallet harus sama dengan GOOD QC " + good + " PCS.";
    }
}
