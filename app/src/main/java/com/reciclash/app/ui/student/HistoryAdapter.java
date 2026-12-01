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
import com.reciclash.app.model.Scan;
import com.reciclash.app.util.DateFormatter;

/** Lista de "Actividad Reciente": escaneos reales del usuario guardados en Supabase. */
public class HistoryAdapter extends ListAdapter<Scan, HistoryAdapter.ViewHolder> {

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

        void bind(@NonNull Scan scan) {
            Context c = binding.getRoot().getContext();
            binding.itemName.setText(scan.getTitle());
            binding.itemMeta.setText(c.getString(R.string.history_meta,
                    scan.getMaterialLabel(), DateFormatter.format(scan.getCreatedAt())));
            binding.itemExp.setText(c.getString(R.string.history_exp, scan.getPoints()));
            binding.itemQuantity.setText(c.getResources().getQuantityString(
                    R.plurals.history_quantity, scan.getQuantity(), scan.getQuantity()));
        }
    }

    private static final DiffUtil.ItemCallback<Scan> DIFF = new DiffUtil.ItemCallback<Scan>() {
        @Override
        public boolean areItemsTheSame(@NonNull Scan a, @NonNull Scan b) {
            return a.getId().equals(b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Scan a, @NonNull Scan b) {
            return a.equals(b);
        }
    };
}
