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
import com.reciclash.app.model.Profile;
import com.reciclash.app.model.Progress;
import com.reciclash.app.model.Scan;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.ErrorMessages;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.ui.common.UiUtils;

import java.util.Collections;
import java.util.List;

/** Panel principal del alumno: perfil, nivel, EXP, bonus y actividad reciente desde Supabase. */
public class StudentHomeFragment extends Fragment {

    private FragmentStudentHomeBinding binding;
    private SessionViewModel session;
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
        session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);
        if (!UiUtils.ensureSession(this)) return; // ruta protegida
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

        session.getProfile().observe(getViewLifecycleOwner(), this::renderProfile);
        session.getProgress().observe(getViewLifecycleOwner(), this::renderProgress);
        session.getRecentScans().observe(getViewLifecycleOwner(), this::renderHistory);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Cada vez que se vuelve a esta pantalla (p. ej. después de escanear) se actualiza
        if (session.hasSession()) session.refreshDashboard();
    }

    private void renderProfile(@Nullable UiState<Profile> state) {
        Profile profile = state == null ? null : state.getData();
        binding.avatar.setText(profile == null ? "" : profile.getInitial());
        binding.userName.setText(profile == null ? "" : profile.getFullName());
    }

    private void renderProgress(@Nullable UiState<Progress> state) {
        Progress progress = state == null ? null : state.getData();
        if (progress == null) {
            String none = getString(R.string.no_value);
            binding.expValue.setText(none);
            binding.levelBadge.setText(none);
            binding.nextLevelText.setText(state != null && state.isError()
                    ? ErrorMessages.from(requireContext(), state.getError())
                    : getString(R.string.loading));
            binding.bonusValue.setText(none);
            binding.bonusProgress.setProgress(0);
            binding.bonusHint.setText(R.string.home_bonus_hint);
            hideQrButton();
            return;
        }

        binding.expValue.setText(getString(R.string.home_exp_value, progress.getTotalPoints()));
        binding.levelBadge.setText(getString(R.string.home_level_badge, progress.getLevel()));
        Integer next = progress.getNextLevel();
        binding.nextLevelText.setText(next == null
                ? getString(R.string.home_max_level)
                : getString(R.string.home_next_level, progress.getPointsToNextLevel(), next));

        binding.bonusValue.setText(getString(R.string.home_bonus_value,
                progress.getBonusPoints(), progress.getBonusGoal()));
        binding.bonusProgress.setMax(progress.getBonusGoal());
        binding.bonusProgress.setProgress(Math.min(progress.getBonusPoints(), progress.getBonusGoal()));

        boolean goalReached = progress.isBonusGoalReached();
        binding.bonusHint.setText(goalReached ? R.string.home_bonus_goal_reached : R.string.home_bonus_hint);
        if (goalReached) {
            if (binding.generateQrButton.getVisibility() != View.VISIBLE) {
                binding.generateQrButton.setVisibility(View.VISIBLE);
                UiUtils.startBounce(binding.generateQrButton);
            }
        } else {
            hideQrButton();
        }
    }

    private void hideQrButton() {
        binding.generateQrButton.clearAnimation();
        binding.generateQrButton.setVisibility(View.GONE);
    }

    private void renderHistory(@Nullable UiState<List<Scan>> state) {
        List<Scan> scans = state == null || state.getData() == null ? Collections.emptyList() : state.getData();
        boolean hasData = UiUtils.bindState(binding.historyState, state, scans.isEmpty(),
                R.string.home_empty_scans, () -> session.refreshDashboard());
        // Si ya había datos y está actualizando, se siguen mostrando
        binding.historyList.setVisibility(hasData ? View.VISIBLE : View.GONE);
        historyAdapter.submitList(scans);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
