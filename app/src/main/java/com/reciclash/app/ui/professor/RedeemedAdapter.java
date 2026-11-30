package com.reciclash.app.ui.professor;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.reciclash.app.R;
import com.reciclash.app.databinding.ItemRedeemedBinding;
import com.reciclash.app.model.RedeemedStudent;

/** Lista "Registro de Puntos Otorgados" del panel docente. */
public class RedeemedAdapter extends ListAdapter<RedeemedStudent, RedeemedAdapter.ViewHolder> {

    public RedeemedAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemRedeemedBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemRedeemedBinding binding;

        ViewHolder(@NonNull ItemRedeemedBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull RedeemedStudent s) {
            Context c = binding.getRoot().getContext();
            binding.studentName.setText(s.getName());
            binding.studentMeta.setText(c.getString(R.string.prof_student_meta, s.getCareer(), s.getGrade(), s.getDate()));
            binding.studentPoints.setText(c.getString(R.string.prof_points, s.getPoints()));
            binding.studentId.setText(s.getId());
        }
    }

    private static final DiffUtil.ItemCallback<RedeemedStudent> DIFF = new DiffUtil.ItemCallback<RedeemedStudent>() {
        @Override
        public boolean areItemsTheSame(@NonNull RedeemedStudent a, @NonNull RedeemedStudent b) {
            return a.getId().equals(b.getId()) && a.getDate().equals(b.getDate());
        }

        @Override
        public boolean areContentsTheSame(@NonNull RedeemedStudent a, @NonNull RedeemedStudent b) {
            return a.equals(b);
        }
    };
}
