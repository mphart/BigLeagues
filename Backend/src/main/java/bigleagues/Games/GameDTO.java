package bigleagues.Games;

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

public record GameDTO(Long id, Long leagueID, long team1ID, long team2ID, String status, String time, String location) {
}
