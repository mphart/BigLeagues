package com.bigleagues.league.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.league.model.LeagueRule;

/**
 * Adapter used inside LeagueRulesActivity to show editable/deletable rules.
 */
public class LeagueRulesAdapter extends ListAdapter<LeagueRule, LeagueRulesAdapter.VH> {

    public interface Listener {
        void onEdit(@NonNull LeagueRule rule);
        void onDelete(@NonNull LeagueRule rule);
    }

    private final Listener listener;
    private final boolean canModify;

    public LeagueRulesAdapter(Listener listener, boolean canModify) {
        super(DIFF);
        this.listener = listener;
        this.canModify = canModify;
    }

    private static final DiffUtil.ItemCallback<LeagueRule> DIFF = new DiffUtil.ItemCallback<LeagueRule>() {
        @Override
        public boolean areItemsTheSame(@NonNull LeagueRule oldItem, @NonNull LeagueRule newItem) {
            return oldItem.id != null && oldItem.id.equals(newItem.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull LeagueRule oldItem, @NonNull LeagueRule newItem) {
            return safe(oldItem.rule).equals(safe(newItem.rule));
        }

        private String safe(String value) {
            return value == null ? "" : value;
        }
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_league_rule, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        LeagueRule rule = getItem(position);
        holder.bind(rule, listener, canModify);
    }

    static class VH extends RecyclerView.ViewHolder {
        private final TextView tvRuleText;
        private final ImageButton btnEdit;
        private final ImageButton btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            tvRuleText = itemView.findViewById(R.id.tvRuleText);
            btnEdit = itemView.findViewById(R.id.btnEditRule);
            btnDelete = itemView.findViewById(R.id.btnDeleteRule);
        }

        void bind(@NonNull LeagueRule rule, Listener listener, boolean canModify) {
            tvRuleText.setText(rule.rule != null ? rule.rule : "");
            btnEdit.setVisibility(canModify ? View.VISIBLE : View.GONE);
            btnDelete.setVisibility(canModify ? View.VISIBLE : View.GONE);
            btnEdit.setOnClickListener(v -> listener.onEdit(rule));
            btnDelete.setOnClickListener(v -> listener.onDelete(rule));
        }
    }
}
