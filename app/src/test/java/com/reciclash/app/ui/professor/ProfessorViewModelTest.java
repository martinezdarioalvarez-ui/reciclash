package com.reciclash.app.ui.professor;

import static org.junit.Assert.assertEquals;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.reciclash.app.data.ReciclashRepository;
import com.reciclash.app.model.RedeemedStudent;

import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Random;

public class ProfessorViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    @Test
    public void filtraPorNombreOCarreraSinMayusculas() {
        ReciclashRepository repo = new ReciclashRepository(new Random(1), () -> "30/11/2026");
        ProfessorViewModel vm = new ProfessorViewModel(repo);
        vm.getFilteredRedeemed().observeForever(list -> { });

        vm.setQuery("ANA");
        List<RedeemedStudent> byName = vm.getFilteredRedeemed().getValue();
        assertEquals(1, byName.size());
        assertEquals("Ana Sofía Pérez", byName.get(0).getName());

        vm.setQuery("sistemas");
        assertEquals("Luis Fernando Gómez", vm.getFilteredRedeemed().getValue().get(0).getName());

        vm.setQuery("");
        repo.redeemBonus();
        assertEquals(3, vm.getFilteredRedeemed().getValue().size());
    }
}
