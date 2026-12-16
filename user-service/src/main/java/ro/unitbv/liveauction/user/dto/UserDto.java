package ro.unitbv.liveauction.user.dto;

import java.time.Instant;
import java.util.List;

import ro.unitbv.liveauction.user.entity.Authority;
import ro.unitbv.liveauction.user.entity.User;
import ro.unitbv.liveauction.user.entity.UserProfile;

/** The account as the user sees it (docs/api-contracts.md §5.1). */
public record UserDto(String username, String email, String displayName, List<String> roles, Instant createdAt) {

    public static UserDto of(User user, UserProfile profile) {
        List<String> roles = user.getAuthorities().stream().map(Authority::getAuthority).sorted().toList();
        return new UserDto(user.getUsername(), profile.getEmail(), profile.getDisplayName(), roles,
                profile.getCreatedAt());
    }
}
