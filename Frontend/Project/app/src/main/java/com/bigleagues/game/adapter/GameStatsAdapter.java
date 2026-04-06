package com.bigleagues.game.adapter;

import static android.view.View.INVISIBLE;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.game.ui.GameInfoActivity;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.game.ui.SubmitStatsActivity;

import java.util.List;

public class GameStatsAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder> {

    private List<GameStat> statList;
    private Context ctx;

    public GameStatsAdapter(Context ctx, List<GameStat> statList) {
        this.ctx = ctx;
        this.statList = statList;
    }

    // Inflates item_game.xml for each item
    @Override
    public GameAdapter.GameViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_game_stat, parent, false);
        return new GameAdapter.GameViewHolder(view);
    }

    // Binds data to the views in item_game.xml
    @Override
    public void onBindViewHolder(GameAdapter.GameViewHolder holder, int position) {
        GameStat stat = statList.get(position);
    }

    @Override
    public int getItemCount() { return statList.size(); }

    // Holds references to views inside item_game.xml
    static class GameViewHolder extends RecyclerView.ViewHolder {
        TextView textType, textUser, textValue;

        public GameViewHolder(View itemView) {
            super(itemView);
            textType = itemView.findViewById(R.id.textStatType);
            textUser = itemView.findViewById(R.id.textPlayerName);
            textValue = itemView.findViewById(R.id.textStatValue);
        }
    }
}