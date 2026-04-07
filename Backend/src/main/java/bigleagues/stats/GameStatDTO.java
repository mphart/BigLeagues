package bigleagues.stats;

/**
 * @author Dylan Kramer
 * @param statID
 * @param gameID
 * @param userID
 * @param statName  e.g. "points", "goals", "strikeouts"
 * @param statValue numeric value for the stat
 */
public record GameStatDTO(Long statID, Long gameID, Long userID, String statName, Double statValue) {
}