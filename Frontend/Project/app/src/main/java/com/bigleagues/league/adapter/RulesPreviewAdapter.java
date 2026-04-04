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
import com.bigleagues.league.model.LeagueRuleText;

/**
 * Adapter class for a RecyclerView that displays a preview list of league rules.
 * Extends {@link ListAdapter} for efficient list updates using {@link DiffUtil}.
 */
public class RulesPreviewAdapter extends ListAdapter<LeagueRuleText, RulesPreviewAdapter.VH> {

    /**
     * Interface for handling click events on individual rule items.
     */
    public interface OnRuleClick {
        /**
         * Called when a rule item is clicked.
         * @param rule The rule object that was clicked.
         */
        void onClick(LeagueRuleText rule);
    }

    private final OnRuleClick onRuleClick;

    /**
     * Constructs a new RulesPreviewAdapter.
     * @param onRuleClick The callback for rule click events.
     */
    public RulesPreviewAdapter(OnRuleClick onRuleClick) {
        super(DIFF);
        this.onRuleClick = onRuleClick;
    }

    /**
     * DiffUtil callback for calculating the difference between two rule lists.
     */
    private static final DiffUtil.ItemCallback<LeagueRuleText> DIFF =
            new DiffUtil.ItemCallback<LeagueRuleText>() {
                @Override
                public boolean areItemsTheSame(@NonNull LeagueRuleText oldItem, @NonNull LeagueRuleText newItem) {
                    // Use category and title as a composite key for identity
                    String o = (oldItem.category + "::" + oldItem.title);
                    String n = (newItem.category + "::" + newItem.title);
                    return o.equals(n);
                }

                @Override
                public boolean areContentsTheSame(@NonNull LeagueRuleText oldItem, @NonNull LeagueRuleText newItem) {
                    return safe(oldItem.title).equals(safe(newItem.title))
                            && safe(oldItem.description).equals(safe(newItem.description))
                            && safe(oldItem.category).equals(safe(newItem.category));
                }

                private String safe(String s) { return s == null ? "" : s; }
            };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rule_preview, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        LeagueRuleText rule = getItem(position);
        holder.bind(rule, onRuleClick);
    }

    /**
     * ViewHolder class for league rule preview items.
     */
    static class VH extends RecyclerView.ViewHolder {
        private final TextView tvRuleTitle;
        private final TextView tvRuleCategory;
        private final TextView tvRuleDesc;

        VH(@NonNull View itemView) {
            super(itemView);
            tvRuleTitle = itemView.findViewById(R.id.tvRuleTitle);
            tvRuleCategory = itemView.findViewById(R.id.tvRuleCategory);
            tvRuleDesc = itemView.findViewById(R.id.tvRuleDesc);
        }

        /**
         * Binds rule data to the UI components and sets up the click listener.
         * @param rule The rule data.
         * @param click The click listener.
         */
        void bind(LeagueRuleText rule, OnRuleClick click) {
            tvRuleTitle.setText(rule.title != null ? rule.title : "Rule");
            tvRuleCategory.setText(rule.category != null ? rule.category : "");
            tvRuleDesc.setText(rule.description != null ? rule.description : "");

            itemView.setOnClickListener(v -> {
                if (click != null) click.onClick(rule);
            });
        }
    }
}