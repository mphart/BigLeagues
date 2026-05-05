package com.bigleagues.bet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.bet.model.Bet;

import java.util.List;
import java.util.Locale;

public class BetAdapter extends RecyclerView.Adapter<BetAdapter.BetViewHolder> {

    private final List<Bet> betList;

    public BetAdapter(List<Bet> betList) {
        this.betList = betList;
    }

    @NonNull
    @Override
    public BetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_bet, parent, false);
        return new BetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BetViewHolder holder, int position) {
        Bet b = betList.get(position);
        holder.tvBetId.setText(String.format(Locale.US, "Bet #%d", b.getBetId()));
        holder.tvStatus.setText(b.getStatus() != null ? b.getStatus() : "-");
        holder.tvGameId.setText(String.valueOf(b.getGameId()));
        if (b.getPlayerStatName() != null && !b.getPlayerStatName().isEmpty()) {
            String dir = b.getPlayerStatDirection() != null ? b.getPlayerStatDirection() : "";
            String betTypeText = dir.isEmpty()
                    ? b.getPlayerStatName()
                    : b.getPlayerStatName() + " " + dir;
            holder.tvBetType.setText(betTypeText);
        } else {
            holder.tvBetType.setText(b.getStatName() != null && !b.getStatName().isEmpty() ? b.getStatName() : "-");
        }

        if (b.getStatId() >= 0) {
            holder.layoutStatId.setVisibility(View.VISIBLE);
            holder.tvStatId.setText(String.valueOf(b.getStatId()));
        } else {
            holder.layoutStatId.setVisibility(View.GONE);
        }

        if (b.getTeamId() > 0) {
            holder.layoutTeamId.setVisibility(View.VISIBLE);
            holder.tvTeamId.setText(String.valueOf(b.getTeamId()));
        } else {
            holder.layoutTeamId.setVisibility(View.GONE);
        }

        if (b.getPlayerId() > 0) {
            holder.layoutPlayerId.setVisibility(View.VISIBLE);
            holder.tvPlayerId.setText(String.valueOf(b.getPlayerId()));
        } else {
            holder.layoutPlayerId.setVisibility(View.GONE);
        }

        holder.tvAmount.setText(String.format(Locale.US, "$%d", b.getAmount()));
    }

    @Override
    public int getItemCount() {
        return betList.size();
    }

    static class BetViewHolder extends RecyclerView.ViewHolder {
        final TextView tvBetId;
        final TextView tvStatus;
        final TextView tvGameId;
        final View layoutStatId;
        final TextView tvStatId;
        final TextView tvBetType;
        final View layoutTeamId;
        final TextView tvTeamId;
        final View layoutPlayerId;
        final TextView tvPlayerId;
        final TextView tvAmount;

        BetViewHolder(View itemView) {
            super(itemView);
            tvBetId = itemView.findViewById(R.id.tvBetId);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvGameId = itemView.findViewById(R.id.tvGameId);
            layoutStatId = itemView.findViewById(R.id.layoutStatId);
            tvStatId = itemView.findViewById(R.id.tvStatId);
            tvBetType = itemView.findViewById(R.id.tvBetType);
            layoutTeamId = itemView.findViewById(R.id.layoutTeamId);
            tvTeamId = itemView.findViewById(R.id.tvTeamId);
            layoutPlayerId = itemView.findViewById(R.id.layoutPlayerId);
            tvPlayerId = itemView.findViewById(R.id.tvPlayerId);
            tvAmount = itemView.findViewById(R.id.tvAmount);
        }
    }
}
