package com.reciclash.app.ui.student;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.reciclash.app.R;
import com.reciclash.app.databinding.ItemHistoryBinding;
import com.reciclash.app.model.HistoryItem;

/** Lista de "Actividad Reciente" del alumno. */
public class HistoryAdapter extends ListAdapter<HistoryItem, HistoryAdapter.ViewHolder> {

    public HistoryAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemHistoryBinding binding;

        ViewHolder(@NonNull ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull HistoryItem item) {
            Context c = binding.getRoot().getContext();
            binding.itemName.setText(item.getItem());
            binding.itemMeta.setText(c.getString(R.string.history_meta, item.getType(), item.getDate()));
            binding.itemExp.setText(c.getString(R.string.history_exp, item.getExp()));
            binding.itemBonus.setText(c.getString(R.string.history_bonus, item.getBonus()));
        }
    }

    // El historial no tiene id propio: dos registros son "el mismo" si todos sus campos coinciden
    private static final DiffUtil.ItemCallback<HistoryItem> DIFF = new DiffUtil.ItemCallback<HistoryItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull HistoryItem a, @NonNull HistoryItem b) {
            return a == b;
        }

        @Override
        public boolean areContentsTheSame(@NonNull HistoryItem a, @NonNull HistoryItem b) {
            return a.equals(b);
        }
    };
}
