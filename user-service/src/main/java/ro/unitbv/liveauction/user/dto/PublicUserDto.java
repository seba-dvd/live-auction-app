package ro.unitbv.liveauction.user.dto;

/** The public profile of GET /api/users/{username} (docs/api-contracts.md §5.5): no email, no roles. */
public record PublicUserDto(String username, String displayName) {
}
