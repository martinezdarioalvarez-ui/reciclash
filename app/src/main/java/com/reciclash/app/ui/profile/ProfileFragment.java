package com.reciclash.app.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentProfileBinding;
import com.reciclash.app.model.Profile;
import com.reciclash.app.model.Progress;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.UiState;
import com.reciclash.app.ui.common.UiUtils;

import java.util.List;

/** Perfil del alumno: sus datos de registro y estadísticas calculadas de sus escaneos reales. */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private SessionViewModel session;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);
        if (!UiUtils.ensureSession(this)) return; // ruta protegida

        binding.header.headerTitle.setText(R.string.profile_title);
        binding.header.headerBack.setOnClickListener(v -> UiUtils.goToStudentHome(this));
        binding.header.headerAction.setVisibility(View.VISIBLE);
        binding.header.headerAction.setOnClickListener(v -> UiUtils.logout(this));
        binding.backHomeButton.setOnClickListener(v -> UiUtils.goToStudentHome(this));

        session.getProfile().observe(getViewLifecycleOwner(), this::renderProfile);
        session.getProgress().observe(getViewLifecycleOwner(), this::renderProgress);
        session.refreshDashboard();
    }

    private void renderProfile(@Nullable UiState<Profile> state) {
        Profile profile = state == null ? null : state.getData();
        String none = getString(R.string.no_value);
        if (profile == null) {
            binding.avatar.setText("");
            binding.name.setText(none);
            binding.subtitle.setText("");
            binding.gradeValue.setText(none);
            return;
        }
        binding.avatar.setText(profile.getInitial());
        binding.name.setText(profile.getFullName());
        binding.subtitle.setText(getString(R.string.profile_subtitle, profile.getUsername(), orNone(profile.getCareer())));
        binding.gradeValue.setText(orNone(profile.getGradeGroup()));
    }

    private void renderProgress(@Nullable UiState<Progress> state) {
        Progress progress = state == null ? null : state.getData();
        String none = getString(R.string.no_value);
        binding.levelValue.setText(progress == null ? none : getString(R.string.profile_level_value, progress.getLevel()));
        binding.expValue.setText(progress == null ? none : getString(R.string.home_exp_value, progress.getTotalPoints()));
        binding.scansValue.setText(progress == null ? none : String.valueOf(progress.getTotalScans()));
        binding.bonusValue.setText(progress == null ? none
                : getString(R.string.home_bonus_value, progress.getBonusPoints(), progress.getBonusGoal()));

        List<Progress.MaterialStat> stats = progress == null ? null : progress.getScansByMaterial();
        boolean hasData = UiUtils.bindState(binding.statsState, state, stats == null || stats.isEmpty(),
                R.string.home_empty_scans, () -> session.refreshDashboard());
        binding.materialStats.setVisibility(hasData ? View.VISIBLE : View.GONE);
        if (hasData) renderStats(stats);
    }

    /** Una fila por material: "Plástico ........ 3 • 30 EXP". */
    private void renderStats(@NonNull List<Progress.MaterialStat> stats) {
        LinearLayout container = binding.materialStats;
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < stats.size(); i++) {
            Progress.MaterialStat stat = stats.get(i);
            View row = inflater.inflate(R.layout.item_material_stat, container, false);
            ((TextView) row.findViewById(R.id.statLabel)).setText(stat.getLabel());
            ((TextView) row.findViewById(R.id.statValue)).setText(
                    getString(R.string.profile_material_value, stat.getCount(), stat.getPoints()));
            row.findViewById(R.id.statDivider).setVisibility(i == stats.size() - 1 ? View.GONE : View.VISIBLE);
            container.addView(row);
        }
    }

    @NonNull
    private String orNone(@Nullable String value) {
        return value == null || value.trim().isEmpty() ? getString(R.string.no_value) : value;
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
