package com.reciclash.app.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.reciclash.app.data.ReciclashRepository;
import com.reciclash.app.model.ProfessorData;
import com.reciclash.app.model.RedeemedStudent;
import com.reciclash.app.model.Role;
import com.reciclash.app.model.User;

import java.util.List;

/**
 * ViewModel compartido a nivel de Activity: expone el estado global de la sesión
 * (usuario y canjes) a todas las pantallas, como hacía el objeto {@code state} del HTML.
 */
public class SessionViewModel extends ViewModel {

    private final ReciclashRepository repository;

    public SessionViewModel() {
        this(ReciclashRepository.getInstance());
    }

    SessionViewModel(@NonNull ReciclashRepository repository) {
        this.repository = repository;
    }

    @NonNull
    public LiveData<User> getUser() {
        return repository.getUser();
    }

    @NonNull
    public LiveData<List<RedeemedStudent>> getRedeemedStudents() {
        return repository.getRedeemedStudents();
    }

    @NonNull
    public ProfessorData getProfessorData() {
        return repository.getProfessorData();
    }

    /** @return nombre que se usa en el mensaje de bienvenida */
    @NonNull
    public String login(@NonNull String username, @NonNull Role role) {
        return repository.login(username.trim(), role);
    }

    /** Simula que el profesor escaneó el QR del alumno. */
    public void redeemBonus() {
        repository.redeemBonus();
    }
}
