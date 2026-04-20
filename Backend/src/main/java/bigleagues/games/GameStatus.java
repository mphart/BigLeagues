package bigleagues.Games;
/**
 * GameStatus allows for easy selection of game status
 * Even input like in progress or in-progress will be valid
 * @author Dylan Kramer
 */
public enum GameStatus {
    SCHEDULED,
    IN_PROGRESS,
    COMPLETED;

    public static GameStatus fromString(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new IllegalArgumentException("Status cannot be null or blank");
        }

        String normalized = rawStatus.trim()
                .toUpperCase()
                .replace('-', '_')
                .replace(' ', '_');

        if ("COMPLETE".equals(normalized)) {
            normalized = "COMPLETED";
        }

        return GameStatus.valueOf(normalized);
    }
}
