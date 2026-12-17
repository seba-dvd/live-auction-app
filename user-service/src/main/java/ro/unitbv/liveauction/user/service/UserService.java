package ro.unitbv.liveauction.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.user.dto.PublicUserDto;
import ro.unitbv.liveauction.user.dto.UpdateProfileRequest;
import ro.unitbv.liveauction.user.dto.UserDto;
import ro.unitbv.liveauction.user.entity.UserProfile;
import ro.unitbv.liveauction.user.exception.ApiException;
import ro.unitbv.liveauction.user.exception.ErrorCode;
import ro.unitbv.liveauction.user.repository.UserProfileRepository;

/** Profiles (docs/api-contracts.md §5.3–5.5). */
@Service
public class UserService {

    private final UserProfileRepository profileRepository;

    public UserService(UserProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public UserDto getMe(String username) {
        UserProfile profile = findProfile(username);
        return UserDto.of(profile.getUser(), profile);
    }

    @Transactional
    public UserDto updateMe(String username, UpdateProfileRequest request) {
        UserProfile profile = findProfile(username);
        if (profileRepository.existsByEmailAndUsernameNot(request.email(), profile.getUsername())) {
            throw new ApiException(ErrorCode.EMAIL_TAKEN, "Emailul este deja folosit.");
        }
        profile.update(request.displayName(), request.email());
        return UserDto.of(profile.getUser(), profile);
    }

    @Transactional(readOnly = true)
    public PublicUserDto getPublic(String username) {
        UserProfile profile = findProfile(username);
        return new PublicUserDto(profile.getUsername(), profile.getDisplayName());
    }

    private UserProfile findProfile(String username) {
        return profileRepository.findById(username).orElseThrow(() -> ApiException.userNotFound(username));
    }
}
