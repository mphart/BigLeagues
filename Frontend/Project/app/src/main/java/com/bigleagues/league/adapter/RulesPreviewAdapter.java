package com.bigleagues.league.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;

/**
 * Simple adapter for displaying a list of league rules represented as plain strings.
 */
public class RulesPreviewAdapter extends ListAdapter<String, RulesPreviewAdapter.VH> {

    /**
     * Click callback when a rule item is selected.
     */
    public interface OnRuleClick {
        void onClick(String rule);
    }

    private final OnRuleClick onRuleClick;

    public RulesPreviewAdapter(OnRuleClick onRuleClick) {
        super(DIFF);
        this.onRuleClick = onRuleClick;
    }

    private static final DiffUtil.ItemCallback<String> DIFF = new DiffUtil.ItemCallback<String>() {
        @Override
        public boolean areItemsTheSame(@NonNull String oldItem, @NonNull String newItem) {
            return safe(oldItem).equals(safe(newItem));
        }

        @Override
        public boolean areContentsTheSame(@NonNull String oldItem, @NonNull String newItem) {
            return safe(oldItem).equals(safe(newItem));
        }

        private String safe(String value) {
            return value == null ? "" : value;
        }
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rule_preview, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        String rule = getItem(position);
        holder.bind(rule, onRuleClick);
    }

    static class VH extends RecyclerView.ViewHolder {
        private final TextView tvRuleText;

        VH(@NonNull View itemView) {
            super(itemView);
            tvRuleText = itemView.findViewById(R.id.tvRuleText);
        }

        void bind(String rule, OnRuleClick click) {
            tvRuleText.setText(rule != null && !rule.isEmpty() ? rule : "Rule");
            itemView.setOnClickListener(v -> {
                if (click != null) {
                    click.onClick(rule);
                }
            });
        }
    }
}
