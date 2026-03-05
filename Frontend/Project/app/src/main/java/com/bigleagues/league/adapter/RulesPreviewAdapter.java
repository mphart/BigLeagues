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

public class RulesPreviewAdapter extends ListAdapter<LeagueRuleText, RulesPreviewAdapter.VH> {

    public interface OnRuleClick {
        void onClick(LeagueRuleText rule);
    }

    private final OnRuleClick onRuleClick;

    public RulesPreviewAdapter(OnRuleClick onRuleClick) {
        super(DIFF);
        this.onRuleClick = onRuleClick;
    }

    private static final DiffUtil.ItemCallback<LeagueRuleText> DIFF =
            new DiffUtil.ItemCallback<LeagueRuleText>() {
                @Override
                public boolean areItemsTheSame(@NonNull LeagueRuleText oldItem, @NonNull LeagueRuleText newItem) {
                    // If you have IDs later, use them. For now, title+category is a decent stand-in.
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