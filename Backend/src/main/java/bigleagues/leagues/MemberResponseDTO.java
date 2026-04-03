package bigleagues.leagues;

public record MemberResponseDTO(
    Long userId,
    String username,
    Permission permission) {
}
