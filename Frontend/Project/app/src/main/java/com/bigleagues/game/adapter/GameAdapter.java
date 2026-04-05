package com.bigleagues.game.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.game.model.Game;

import java.util.List;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder> {

    private List<Game> gameList;

    public GameAdapter(List<Game> gameList) {
        this.gameList = gameList;
    }

    // Inflates item_game.xml for each item
    @Override
    public GameViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_game_list, parent, false);
        return new GameViewHolder(view);
    }

    // Binds data to the views in item_game.xml
    @Override
    public void onBindViewHolder(GameViewHolder holder, int position) {
        Game game = gameList.get(position);
        holder.textGameName.setText(game.getName());
        holder.textGameDate.setText(game.getDate());
    }

    @Override
    public int getItemCount() { return gameList.size(); }

    // Holds references to views inside item_game.xml
    static class GameViewHolder extends RecyclerView.ViewHolder {
        TextView textGameName, textGameDate;

        public GameViewHolder(View itemView) {
            super(itemView);
            textGameName = itemView.findViewById(R.id.textGameName);
            textGameDate = itemView.findViewById(R.id.textGameDate);
        }
    }
}