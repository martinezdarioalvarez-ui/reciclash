package com.reciclash.app;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.reciclash.app.data.service.AuthService;
import com.reciclash.app.databinding.ActivityMainBinding;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.MessageHost;

/**
 * Única Activity de la app. Aloja el NavHostFragment con todas las pantallas, el aviso
 * flotante superior y la vigilancia de la sesión (si vence, regresa al login).
 */
public class MainActivity extends AppCompatActivity implements MessageHost {

    /** Tiempo que permanece visible el aviso (igual que en el HTML). */
    private static final long MESSAGE_DURATION_MS = 2500L;

    private ActivityMainBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideMessage = this::hideMessageNow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Respeta barras del sistema y teclado (la app se dibuja de borde a borde)
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });

        // Ruta protegida: si la sesión vence y no se puede renovar, se vuelve al login
        AuthService auth = AuthService.get();
        auth.sessionExpiredEvents().observe(this, expired -> {
            if (!Boolean.TRUE.equals(expired)) return;
            auth.acknowledgeSessionExpired();
            NavController nav = ((NavHostFragment) binding.navHost.getFragment()).getNavController();
            NavDestination current = nav.getCurrentDestination();
            if (current != null && current.getId() != R.id.loginFragment
                    && current.getId() != R.id.registerFragment) {
                new ViewModelProvider(this).get(SessionViewModel.class).signOut();
                showMessage(getString(R.string.error_session_expired));
                nav.navigate(R.id.action_global_login);
            }
        });
    }

    @Override
    public void showMessage(@NonNull String message) {
        handler.removeCallbacks(hideMessage);
        binding.messageView.setText(message);
        binding.messageView.animate().cancel();
        if (binding.messageView.getVisibility() != View.VISIBLE) {
            binding.messageView.setAlpha(0f);
            binding.messageView.setTranslationY(-16f);
            binding.messageView.setVisibility(View.VISIBLE);
        }
        binding.messageView.animate().alpha(1f).translationY(0f).setDuration(200).start();
        handler.postDelayed(hideMessage, MESSAGE_DURATION_MS);
    }

    private void hideMessageNow() {
        binding.messageView.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction(() -> binding.messageView.setVisibility(View.GONE))
                .start();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(hideMessage);
        super.onDestroy();
    }
}
