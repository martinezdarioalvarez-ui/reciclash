package com.reciclash.app.domain;

/**
 * Reglas de gamificación de RECICLASH.
 * <ul>
 *   <li>Cada residuo escaneado otorga {@link #EXP_PER_SCAN} EXP.</li>
 *   <li>El bonus de clase depende del número de escaneos del día: 1º +8, 2º +4, 3º +2 y después 0.</li>
 *   <li>El bonus nunca supera {@link #BONUS_GOAL}; al llegar a la meta se puede generar el QR.</li>
 * </ul>
 */
public final class BonusCalculator {

    public static final int EXP_PER_SCAN = 10;
    public static final int BONUS_GOAL = 100;

    private BonusCalculator() {
    }

    /**
     * Bonus que corresponde al siguiente escaneo.
     *
     * @param scansAlreadyDoneToday escaneos realizados hoy antes de este
     */
    public static int bonusForScan(int scansAlreadyDoneToday) {
        switch (scansAlreadyDoneToday) {
            case 0: return 8;
            case 1: return 4;
            case 2: return 2;
            default: return 0; // a partir del 4º escaneo solo se gana EXP
        }
    }

    /** Suma el bonus ganado respetando el tope de la meta. */
    public static int addBonus(int currentBonus, int earned) {
        return Math.min(BONUS_GOAL, currentBonus + earned);
    }

    /** Progreso mostrado en la barra (0..100). */
    public static int progress(int bonusPoints) {
        return Math.min(bonusPoints, BONUS_GOAL);
    }

    /** Indica si el alumno puede generar el QR de intercambio. */
    public static boolean canGenerateQr(int bonusPoints) {
        return progress(bonusPoints) >= BONUS_GOAL;
    }
}
