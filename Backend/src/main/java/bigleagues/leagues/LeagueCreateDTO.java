package bigleagues.leagues;

public record LeagueCreateDTO(Long commissionerId, String name, String sport, int zipcode, String state) {
}
