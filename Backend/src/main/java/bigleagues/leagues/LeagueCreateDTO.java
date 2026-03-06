package bigleagues.leagues;

public record LeagueCreateDTO(Long commissionerId, String name, League.Sport sport, int zipcode, String state) {
}
