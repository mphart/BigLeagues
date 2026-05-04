package bigleagues.teams;

/**
 * Makes it so I don't have to return the Team entity directly w/ my endpoints
 * 
 * @author Dylan kramer
 */
public record TeamResponseDTO(Long id, String name, String sport, Long leagueId) {

}
