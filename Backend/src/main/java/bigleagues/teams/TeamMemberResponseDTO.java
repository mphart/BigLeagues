package bigleagues.teams;

public record TeamResponseDTO(
        Long userId,
        String username,
        TeamPermission permission
) {
}