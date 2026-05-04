package bigleagues.games;

/**
 * @author Dylan Kramer
 * @param id
 * @param leagueID
 * @param team1ID
 * @param team2ID
 * @param status
 * @param time
 * @param location
 */

public record GameDTO(Long id, Long leagueID, Long team1ID, Long team2ID, Long winningTeamID, String status,
    String time, String location) {
}
