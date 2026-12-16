package ro.unitbv.liveauction.user.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ro.unitbv.liveauction.user.dto.PublicUserDto;
import ro.unitbv.liveauction.user.dto.UpdateProfileRequest;
import ro.unitbv.liveauction.user.dto.UserDto;
import ro.unitbv.liveauction.user.service.UserService;

/**
 * {@code /api/users/**} (docs/api-contracts.md §5.3–5.5). The caller is the {@code X-User-Name} set by the
 * api-gateway; without it the answer is 401 UNAUTHORIZED.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserDto me(@RequestHeader(UserHeaders.USER_NAME) String username) {
        return userService.getMe(username);
    }

    @PutMapping("/me")
    public UserDto updateMe(@RequestHeader(UserHeaders.USER_NAME) String username,
            @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateMe(username, request);
    }

    /** The header is required here too: the route is not public (docs/api-contracts.md §2.3). */
    @GetMapping("/{username}")
    public PublicUserDto publicProfile(@RequestHeader(UserHeaders.USER_NAME) String caller,
            @PathVariable String username) {
        return userService.getPublic(username);
    }
}
