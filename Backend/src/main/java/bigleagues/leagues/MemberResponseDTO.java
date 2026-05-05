package bigleagues.leagues;

public record MemberResponseDTO(
    Long userId,
    String username,
    Long permissions) {
}
