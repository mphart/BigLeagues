package com.bigleagues.game.adapter;

import static android.view.View.INVISIBLE;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.api.GameStatsService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.game.ui.GameInfoActivity;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.game.ui.SubmitStatsActivity;

import java.util.ArrayList;
import java.util.List;

public class GameStatsAdapter extends RecyclerView.Adapter<GameStatsAdapter.GameViewHolder> {

    private List<GameStat> statList;
    private Context ctx;
    GameStatsService service;
    private SessionManager sessionManager;
    private int position;

    public GameStatsAdapter(Context ctx, List<GameStat> statList) {
        this.service = new GameStatsService(ctx);
        this.sessionManager = new SessionManager(ctx);
        this.ctx = ctx;
        this.statList = statList;
    }

    // Inflates item_game.xml for each item
    @Override
    public GameStatsAdapter.GameViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_game_stat, parent, false);
        return new GameStatsAdapter.GameViewHolder(view);
    }

    // Binds data to the views in item_game.xml
    @Override
    public void onBindViewHolder(GameStatsAdapter.GameViewHolder holder, int position) {
        int currentPos = holder.getAdapterPosition();
        GameStat stat = statList.get(position);
        holder.textType.setText(stat.statName);
        holder.textUser.setText(String.valueOf(stat.userID));
        holder.textValue.setText(String.valueOf(stat.statValue));
        holder.deleteStat.setVisibility(sessionManager.hasPermission(PermissionBits.Role.DELETE_STAT) ? View.VISIBLE : View.GONE);
        holder.editStat.setVisibility(sessionManager.hasPermission(PermissionBits.Role.MODIFY_STAT) ? View.VISIBLE : View.GONE);
        holder.deleteStat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                notifyItemRemoved(currentPos);
                statList.remove(currentPos);
                service.deleteStat(stat.id, new GameStatsService.Callback<Long>() {
                    @Override
                    public void onSuccess(Long data) {
                        Toast.makeText(ctx, "Deleted", Toast.LENGTH_SHORT).show();
                    }
                    @Override
                    public void onError(int statusCode, String message) {
                        Toast.makeText(ctx, "Failed to DELETE: "+message, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        holder.editStat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String value = holder.textValue.getText().toString();
                stat.statValue = Integer.parseInt(value);
                Log.d("Volley", value);
                service.updateStat(stat, new GameStatsService.Callback<Game>() {
                    @Override
                    public void onSuccess(Game data) {
                        Toast.makeText(ctx, "Updated", Toast.LENGTH_SHORT).show();
                    }
                    @Override
                    public void onError(int statusCode, String message) {
                        Toast.makeText(ctx, "Failed to UPDATE: "+message, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    @Override
    public int getItemCount() { return statList.size(); }

    // Holds references to views inside item_game.xml
    static class GameViewHolder extends RecyclerView.ViewHolder {
        TextView textType, textUser;
        EditText textValue;
        Button deleteStat, editStat;

        public GameViewHolder(View itemView) {
            super(itemView);
            textType = itemView.findViewById(R.id.textStatType);
            textUser = itemView.findViewById(R.id.textPlayerName);
            textValue = itemView.findViewById(R.id.textStatValue);
            deleteStat = itemView.findViewById(R.id.btnDeleteStat);
            editStat = itemView.findViewById(R.id.btnUpdateStat);
        }
    }
}
