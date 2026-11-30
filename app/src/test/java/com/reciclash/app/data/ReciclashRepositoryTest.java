package com.reciclash.app.data;

import static org.junit.Assert.assertEquals;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.reciclash.app.model.RedeemedStudent;
import com.reciclash.app.model.Role;
import com.reciclash.app.model.ScanResult;
import com.reciclash.app.model.User;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Random;

/** Verifica que el repositorio reproduce exactamente el comportamiento de la simulación HTML. */
public class ReciclashRepositoryTest {

    @Rule
    public InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private ReciclashRepository repository;

    @Before
    public void setUp() {
        repository = new ReciclashRepository(new Random(1), () -> "30/11/2026");
    }

    @Test
    public void datosInicialesIgualesAlHtml() {
        User user = repository.getUser().getValue();
        assertEquals("Carlos Mendoza", user.getName());
        assertEquals(120, user.getExpPoints());
        assertEquals(64, user.getBonusPoints());
        assertEquals(2, user.getScannedCountToday());
        assertEquals(2, user.getHistory().size());
        assertEquals(2, repository.getRedeemedStudents().getValue().size());
    }

    @Test
    public void loginVacioUsaNombrePorDefecto() {
        assertEquals("Carlos M.", repository.login("", Role.ALUMNO));
        assertEquals("Dr. Roberto", repository.login("", Role.PROFESOR));
        assertEquals("ana", repository.login("ana", Role.ALUMNO));
        assertEquals(Role.ALUMNO, repository.getUser().getValue().getRole());
    }

    @Test
    public void escaneosSumanExpYBonusDecreciente() {
        ScanResult first = repository.registerScan();   // 3er escaneo del día → +2
        ScanResult second = repository.registerScan();  // 4º → +0
        assertEquals(2, first.getBonusEarned());
        assertEquals(0, second.getBonusEarned());

        User user = repository.getUser().getValue();
        assertEquals(140, user.getExpPoints());
        assertEquals(66, user.getBonusPoints());
        assertEquals(4, user.getHistory().size());
        assertEquals("Botella de Plástico PET", user.getHistory().get(0).getItem());
    }

    @Test
    public void canjeReiniciaBonusYAgregaAlProfesor() {
        RedeemedStudent redeemed = repository.redeemBonus();

        assertEquals(0, repository.getUser().getValue().getBonusPoints());
        assertEquals(3, repository.getRedeemedStudents().getValue().size());
        assertEquals(redeemed, repository.getRedeemedStudents().getValue().get(0));
        assertEquals("Carlos Mendoza", redeemed.getName());
        assertEquals("30/11/2026", redeemed.getDate());
        assertEquals(100, redeemed.getPoints());
    }
}
