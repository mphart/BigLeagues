package com.bigleagues.bet;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.game.model.Game;

import java.util.List;

public class BetAdapter extends RecyclerView.Adapter<com.bigleagues.bet.BetAdapter.BetViewHolder> {

    private List<Bet> betList;
    private Context ctx;

    public BetAdapter(Context ctx, List<Bet> betList) {
        this.ctx = ctx;
        this.betList = betList;
    }

    // Inflates item_game.xml for each item
    @Override
    public com.bigleagues.bet.BetAdapter.BetViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_bet, parent, false);
        return new com.bigleagues.bet.BetAdapter.BetViewHolder(view);
    }

    // Binds data to the views in item_game.xml
    @Override
    public void onBindViewHolder(com.bigleagues.bet.BetAdapter.BetViewHolder holder, int position) {

    }

    @Override
    public int getItemCount() { return betList.size(); }

    // Holds references to views inside item_game.xml
    static class BetViewHolder extends RecyclerView.ViewHolder {
        TextView textId;

        public BetViewHolder(View itemView) {
            super(itemView);
        }
    }
}