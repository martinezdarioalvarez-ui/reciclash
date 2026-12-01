package com.reciclash.app.ui.professor;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentProfessorHomeBinding;
import com.reciclash.app.model.Profile;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Panel docente. El encabezado usa el perfil real del profesor; la lista de canjes queda
 * vacía hasta que se implemente la fase de canjes.
 */
public class ProfessorHomeFragment extends Fragment {

    private FragmentProfessorHomeBinding binding;
    private ProfessorViewModel viewModel;
    private final RedeemedAdapter adapter = new RedeemedAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfessorHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SessionViewModel session = new ViewModelProvider(requireActivity()).get(SessionViewModel.class);
        if (!UiUtils.ensureSession(this)) return; // ruta protegida
        viewModel = new ViewModelProvider(this).get(ProfessorViewModel.class);

        // Datos reales del perfil del profesor guardado en Supabase
        session.getProfile().observe(getViewLifecycleOwner(), state -> {
            Profile profile = state == null ? null : state.getData();
            binding.avatar.setText(profile == null ? "" : profile.getInitial());
            binding.userName.setText(profile == null ? "" : profile.getFullName());
            String department = profile == null ? null : profile.getCareer();
            binding.department.setText(department == null || department.isEmpty()
                    ? getString(R.string.prof_department_none) : department);
        });

        binding.logoutButton.setOnClickListener(v -> UiUtils.logout(this));
        binding.scanQrButton.setOnClickListener(v ->
                new ProfessorScanDialogFragment().show(getChildFragmentManager(), ProfessorScanDialogFragment.TAG));

        binding.redeemedList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.redeemedList.setAdapter(adapter);

        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setQuery(s.toString());
            }
        });

        viewModel.getAllRedeemed().observe(getViewLifecycleOwner(), list -> {
            binding.redeemedCount.setText(String.valueOf(list.size()));
            binding.emptyText.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getFilteredRedeemed().observe(getViewLifecycleOwner(), adapter::submitList);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
