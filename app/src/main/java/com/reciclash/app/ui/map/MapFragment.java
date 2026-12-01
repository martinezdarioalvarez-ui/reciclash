package com.reciclash.app.ui.map;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.reciclash.app.R;
import com.reciclash.app.databinding.FragmentMapBinding;
import com.reciclash.app.databinding.ViewMapPinBinding;
import com.reciclash.app.model.ContainerPoint;
import com.reciclash.app.ui.common.UiUtils;

/** Pantalla 4: mapa simulado de contenedores del campus con la ruta al contenedor elegido. */
public class MapFragment extends Fragment {

    private FragmentMapBinding binding;
    private MapViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (!UiUtils.ensureSession(this)) return; // ruta protegida
        viewModel = new ViewModelProvider(this).get(MapViewModel.class);

        binding.header.headerTitle.setText(R.string.map_title);
        binding.header.headerBack.setOnClickListener(v -> UiUtils.goToStudentHome(this));
        binding.backHomeButton.setOnClickListener(v -> UiUtils.goToStudentHome(this));

        setupPin(binding.pinA, "A", R.drawable.bg_pin_red, R.drawable.ic_delete, R.string.map_pin_a);
        setupPin(binding.pinB, "B", R.drawable.bg_pin_teal, R.drawable.ic_recycling, R.string.map_pin_b);
        setupPin(binding.pinLibrary, "LIB", R.drawable.bg_pin_blue, R.drawable.ic_menu_book, R.string.map_pin_library);
        UiUtils.startBounce(binding.pinA.pinIcon); // el pin del Edificio A rebota, como en el HTML

        viewModel.getSelected().observe(getViewLifecycleOwner(), this::renderRoute);
    }

    private void setupPin(@NonNull ViewMapPinBinding pin, @NonNull String id, @DrawableRes int background,
                          @DrawableRes int icon, @StringRes int label) {
        pin.pinIcon.setBackgroundResource(background);
        pin.pinIcon.setImageResource(icon);
        pin.pinLabel.setText(label);
        pin.getRoot().setOnClickListener(v -> viewModel.select(id));
    }

    /** Actualiza la tarjeta de ruta; sin selección muestra el texto por defecto del Edificio A. */
    private void renderRoute(@Nullable ContainerPoint point) {
        if (point == null) {
            binding.routeTitle.setText(R.string.map_default_title);
            binding.routeInstruction.setText(R.string.map_default_instruction);
        } else {
            binding.routeTitle.setText(point.getTitle());
            binding.routeInstruction.setText(getString(R.string.map_instruction, point.getInstruction()));
        }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
