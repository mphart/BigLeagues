package bigleagues.teams;

public record TeamMemberResponseDTO(
    Long userId,
    String username,
    Long permissions) {
}
