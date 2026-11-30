package com.reciclash.app.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentProfileBinding;
import com.reciclash.app.model.User;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.UiUtils;

/** Pantalla de perfil del alumno: datos generales, EXP y bonus actual. */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SessionViewModel session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);

        binding.header.headerTitle.setText(R.string.profile_title);
        binding.header.headerBack.setOnClickListener(v -> UiUtils.goToStudentHome(this));
        binding.header.headerAction.setVisibility(View.VISIBLE);
        binding.header.headerAction.setOnClickListener(v -> UiUtils.logout(this));
        binding.backHomeButton.setOnClickListener(v -> UiUtils.goToStudentHome(this));

        session.getUser().observe(getViewLifecycleOwner(), this::render);
    }

    private void render(@NonNull User user) {
        binding.avatar.setText(user.getInitial());
        binding.name.setText(user.getName());
        binding.career.setText(user.getCareer());
        binding.gradeValue.setText(user.getGradeGroup());
        binding.expValue.setText(getString(R.string.home_exp_value, user.getExpPoints()));
        binding.bonusValue.setText(getString(R.string.home_bonus_value, user.getBonusPoints()));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
