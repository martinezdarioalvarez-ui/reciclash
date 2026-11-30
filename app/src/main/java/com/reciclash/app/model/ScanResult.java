package com.reciclash.app.model;

import androidx.annotation.NonNull;

/** Resultado de un escaneo simulado con "Gemini IA". */
public final class ScanResult {

    private final String itemName;
    private final int expEarned;
    private final int bonusEarned;

    public ScanResult(@NonNull String itemName, int expEarned, int bonusEarned) {
        this.itemName = itemName;
        this.expEarned = expEarned;
        this.bonusEarned = bonusEarned;
    }

    @NonNull public String getItemName() { return itemName; }
    public int getExpEarned() { return expEarned; }
    public int getBonusEarned() { return bonusEarned; }
}
