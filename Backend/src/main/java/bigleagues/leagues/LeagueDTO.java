package bigleagues.leagues;

public record LeagueDTO(Long id, String commissionerUsername, Long commissionerId, String name, String sport, int zipcode, String state) {
}
