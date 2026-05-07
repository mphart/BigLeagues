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
import com.bigleagues.game.ui.GameInfoActivity;
import com.bigleagues.game.ui.SubmitStatsActivity;
import com.bigleagues.game.ui.ViewStatsActivity;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder> {

    private List<Game> gameList;
    private Context ctx;
    private Map<Long, String> teamNamesById;

    public GameAdapter(Context ctx, List<Game> gameList) {
        this(ctx, gameList, Collections.emptyMap());
    }

    public GameAdapter(Context ctx, List<Game> gameList, Map<Long, String> teamNamesById) {
        this.ctx = ctx;
        this.gameList = gameList;
        this.teamNamesById = teamNamesById != null ? teamNamesById : Collections.emptyMap();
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
        // text views
        holder.textId.setText(game.location);
        String team1Name = resolveTeamName(game.team1ID);
        String team2Name = resolveTeamName(game.team2ID);
        holder.textTeams.setText(team1Name + " vs " + team2Name);
        holder.textStatus.setText(game.status);
        // button
        if(game.status.equals("SCHEDULED") || game.status.equals("CANCELLED")){
            holder.detailsButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Intent intent = new Intent(ctx, GameInfoActivity.class);
                    intent.putExtra("GAME_ID", game.id);
                    intent.putExtra("LEAGUE_ID", game.leagueID);
                    ctx.startActivity(intent);
                }
            });
        } else if(game.status.equals("IN_PROGRESS")){
            holder.detailsButton.setText("Close");
            holder.detailsButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Intent intent = new Intent(ctx, SubmitStatsActivity.class);
                    intent.putExtra("GAME_ID", game.id);
                    intent.putExtra("LEAGUE_ID", game.leagueID);
                    ctx.startActivity(intent);
                }
            });
        } else {
            holder.detailsButton.setText("Results");
            holder.detailsButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Intent intent = new Intent(ctx, ViewStatsActivity.class);
                    intent.putExtra("GAME_ID", game.id);
                    intent.putExtra("LEAGUE_ID", game.leagueID);
                    ctx.startActivity(intent);
                }
            });
        }
    }

    @Override
    public int getItemCount() { return gameList.size(); }

    private String resolveTeamName(long teamId) {
        String resolved = teamNamesById.get(teamId);
        if (resolved != null && !resolved.trim().isEmpty()) {
            return resolved.trim();
        }
        return "Team #" + teamId;
    }

    // Holds references to views inside item_game.xml
    static class GameViewHolder extends RecyclerView.ViewHolder {
        TextView textId, textTeams, textStatus;
        Button detailsButton;

        public GameViewHolder(View itemView) {
            super(itemView);
            textId = itemView.findViewById(R.id.textMatchId);
            textTeams = itemView.findViewById(R.id.textTeams);
            textStatus = itemView.findViewById(R.id.textStatus);
            detailsButton = itemView.findViewById(R.id.buttonSeeMore);
        }
    }
}