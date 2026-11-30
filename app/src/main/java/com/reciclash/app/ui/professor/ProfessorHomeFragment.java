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

import com.reciclash.app.databinding.FragmentProfessorHomeBinding;
import com.reciclash.app.ui.SessionViewModel;
import com.reciclash.app.ui.common.UiUtils;

/**
 * Pantalla 5: panel docente. Muestra el departamento, los canjes registrados con buscador
 * y permite simular la lectura del QR de un alumno.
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
        viewModel = new ViewModelProvider(this).get(ProfessorViewModel.class);

        // Nota: igual que en la simulación HTML, el encabezado muestra el nombre guardado en el
        // usuario de la sesión (por defecto "Carlos Mendoza"), no el nombre del profesor.
        session.getUser().observe(getViewLifecycleOwner(), user -> {
            binding.avatar.setText(user.getInitial());
            binding.userName.setText(user.getName());
        });

        binding.department.setText(viewModel.getDepartment());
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

        // Tras un escaneo simulado el HTML volvía a pintar la pantalla, lo que vaciaba el buscador
        getChildFragmentManager().setFragmentResultListener(ProfessorScanDialogFragment.RESULT_KEY,
                getViewLifecycleOwner(), (key, result) -> binding.searchInput.setText(""));

        viewModel.getAllRedeemed().observe(getViewLifecycleOwner(), list ->
                binding.redeemedCount.setText(String.valueOf(list.size())));
        viewModel.getFilteredRedeemed().observe(getViewLifecycleOwner(), adapter::submitList);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
