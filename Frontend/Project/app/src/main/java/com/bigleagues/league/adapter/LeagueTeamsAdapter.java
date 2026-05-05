package com.bigleagues.league.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.league.model.User;
import com.bigleagues.team.model.Team;

import java.util.ArrayList;
import java.util.List;

public class LeagueTeamsAdapter extends RecyclerView.Adapter<LeagueTeamsAdapter.TeamViewHolder> {
    public interface OnTeamClickListener {
        void onTeamClick(Team team);
    }

    private final List<Team> teams = new ArrayList<>();
    private final OnTeamClickListener onTeamClickListener;

    public LeagueTeamsAdapter(OnTeamClickListener onTeamClickListener) {
        this.onTeamClickListener = onTeamClickListener;
    }

    public void submitList(List<Team> data) {
        teams.clear();
        if (data != null) {
            teams.addAll(data);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TeamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_league_team, parent, false);
        return new TeamViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TeamViewHolder holder, int position) {
        Team team = teams.get(position);
        holder.tvTeamName.setText(team.name != null ? team.name : "Team");
        holder.tvTeamSport.setText("Sport: " + (team.sport != null ? team.sport : "N/A"));

        List<String> memberNames = new ArrayList<>();
        if (team.members != null) {
            for (User member : team.members) {
                if (member == null) {
                    continue;
                }
                if (member.username != null && !member.username.trim().isEmpty()) {
                    memberNames.add(member.username.trim());
                } else if (member.name != null && !member.name.trim().isEmpty()) {
                    memberNames.add(member.name.trim());
                } else if (member.id != null) {
                    memberNames.add("User #" + member.id);
                }
            }
        }

        if (memberNames.isEmpty()) {
            holder.tvTeamMembers.setText("Members: No member details available");
        } else {
            holder.tvTeamMembers.setText("Members: " + android.text.TextUtils.join(", ", memberNames));
        }

        Log.d("LEAGUE_TEAMS_UI", "Bind item pos=" + position
                + ", id=" + team.id
                + ", name=" + team.name
                + ", sport=" + team.sport
                + ", membersShown=" + memberNames.size());

        holder.itemView.setOnClickListener(v -> {
            if (onTeamClickListener != null) {
                onTeamClickListener.onTeamClick(team);
            }
        });
    }

    @Override
    public int getItemCount() {
        return teams.size();
    }

    static class TeamViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTeamName;
        final TextView tvTeamSport;
        final TextView tvTeamMembers;

        TeamViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTeamName = itemView.findViewById(R.id.tvLeagueTeamName);
            tvTeamSport = itemView.findViewById(R.id.tvLeagueTeamSport);
            tvTeamMembers = itemView.findViewById(R.id.tvLeagueTeamMembers);
        }
    }
}
