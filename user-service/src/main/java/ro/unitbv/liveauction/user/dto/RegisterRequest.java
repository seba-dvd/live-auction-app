package ro.unitbv.liveauction.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/register (docs/api-contracts.md §5.1). */
public record RegisterRequest(
        @NotNull @Pattern(regexp = Validation.USERNAME_REGEX, message = Validation.USERNAME_MESSAGE)
        String username,

        @NotBlank @Email @Size(max = 254)
        String email,

        @NotNull @Size(min = 8, max = 72)
        String password,

        @NotBlank @Size(min = 1, max = 60)
        String displayName) {

    /** Never print the password, not even in a log line or a debugger. */
    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + ", email=" + email + ", displayName=" + displayName + "]";
    }
}
