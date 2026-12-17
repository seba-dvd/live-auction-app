package ro.unitbv.liveauction.user.dto;

/** Answer of POST /api/auth/login (docs/api-contracts.md §5.2). */
public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserDto user) {

    @Override
    public String toString() {
        return "LoginResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + ", user=" + user + "]";
    }
}
