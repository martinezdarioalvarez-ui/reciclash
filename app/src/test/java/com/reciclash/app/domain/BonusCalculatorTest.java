package com.reciclash.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BonusCalculatorTest {

    @Test
    public void bonusSigueLaRegla8_4_2_0() {
        assertEquals(8, BonusCalculator.bonusForScan(0));
        assertEquals(4, BonusCalculator.bonusForScan(1));
        assertEquals(2, BonusCalculator.bonusForScan(2));
        assertEquals(0, BonusCalculator.bonusForScan(3));
        assertEquals(0, BonusCalculator.bonusForScan(10));
    }

    @Test
    public void bonusNoSuperaLaMeta() {
        assertEquals(100, BonusCalculator.addBonus(98, 8));
        assertEquals(66, BonusCalculator.addBonus(64, 2));
    }

    @Test
    public void qrSoloConMetaCompleta() {
        assertFalse(BonusCalculator.canGenerateQr(99));
        assertTrue(BonusCalculator.canGenerateQr(100));
    }
}
