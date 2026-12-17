package ro.unitbv.liveauction.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/users/me (docs/api-contracts.md §5.4). The username never changes. */
public record UpdateProfileRequest(
        @NotBlank @Size(min = 1, max = 60) String displayName,
        @NotBlank @Email @Size(max = 254) String email) {
}
