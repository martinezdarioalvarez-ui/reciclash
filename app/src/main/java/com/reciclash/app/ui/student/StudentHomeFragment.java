package com.reciclash.app.ui.student;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentStudentHomeBinding;
import com.reciclash.app.domain.BonusCalculator;
import com.reciclash.app.model.User;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.UiUtils;

/** Pantalla 2: panel principal del alumno (EXP, barra de bonus, accesos y actividad reciente). */
public class StudentHomeFragment extends Fragment {

    private FragmentStudentHomeBinding binding;
    private final HistoryAdapter historyAdapter = new HistoryAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStudentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SessionViewModel session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);
        NavController nav = NavHostFragment.findNavController(this);

        binding.historyList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.historyList.setAdapter(historyAdapter);

        binding.profileButton.setOnClickListener(v -> nav.navigate(R.id.action_home_to_profile));
        binding.scanAction.setOnClickListener(v -> nav.navigate(R.id.action_home_to_scanner));
        binding.mapAction.setOnClickListener(v -> nav.navigate(R.id.action_home_to_map));
        binding.generateQrButton.setOnClickListener(v ->
                new StudentQrDialogFragment().show(getChildFragmentManager(), StudentQrDialogFragment.TAG));

        // Navegación inferior: "Home" siempre queda marcado porque solo existe en esta pantalla
        binding.bottomNav.setSelectedItemId(R.id.nav_home);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_scanner) {
                nav.navigate(R.id.action_home_to_scanner);
            } else if (id == R.id.nav_map) {
                nav.navigate(R.id.action_home_to_map);
            } else if (id == R.id.nav_profile) {
                nav.navigate(R.id.action_home_to_profile);
            }
            return id == R.id.nav_home;
        });

        session.getUser().observe(getViewLifecycleOwner(), this::render);
    }

    /** Pinta la pantalla con el estado actual (equivale a renderStudentHomeScreen). */
    private void render(@NonNull User user) {
        binding.avatar.setText(user.getInitial());
        binding.userName.setText(user.getName());
        binding.expValue.setText(getString(R.string.home_exp_value, user.getExpPoints()));

        int progress = BonusCalculator.progress(user.getBonusPoints());
        boolean canGenerateQr = BonusCalculator.canGenerateQr(user.getBonusPoints());
        binding.bonusValue.setText(getString(R.string.home_bonus_value, progress));
        binding.bonusProgress.setProgress(progress);
        binding.bonusHint.setText(canGenerateQr ? R.string.home_bonus_goal_reached : R.string.home_bonus_hint);

        if (canGenerateQr) {
            if (binding.generateQrButton.getVisibility() != View.VISIBLE) {
                binding.generateQrButton.setVisibility(View.VISIBLE);
                UiUtils.startBounce(binding.generateQrButton);
            }
        } else {
            binding.generateQrButton.clearAnimation();
            binding.generateQrButton.setVisibility(View.GONE);
        }

        historyAdapter.submitList(user.getHistory());
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
