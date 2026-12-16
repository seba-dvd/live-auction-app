package ro.unitbv.liveauction.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.user.dto.UserDto;
import ro.unitbv.liveauction.user.entity.UserProfile;
import ro.unitbv.liveauction.user.exception.ApiException;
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

    UserProfile findProfile(String username) {
        return profileRepository.findById(username).orElseThrow(() -> ApiException.userNotFound(username));
    }
}
