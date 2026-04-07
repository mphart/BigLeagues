package bigleagues.leagues;

import java.util.List;

public record LeagueResponseDTO(
    Long id,
    String name,
    String sport,
    List<MemberResponseDTO> members) {
}
