package com.knoxa.backend.features.auth.service;

import com.knoxa.backend.common.exception.AppException;
import com.knoxa.backend.common.exception.ErrorCode;
import com.knoxa.backend.features.auth.dto.request.UpdateProfileRequest;
import com.knoxa.backend.features.auth.dto.response.UserProfileResponse;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.repository.UserRepository;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

	private static final String USERNAME_UNIQUE_CONSTRAINT = "uq_users_username_lower";

	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public UserProfileResponse getProfile(UUID userId) {
		return UserProfileResponse.from(findActiveUser(userId));
	}

	@Transactional
	public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
		User user = findActiveUser(userId);
		if (userRepository.existsByUsernameIgnoreCaseAndIdNot(request.username(), userId)) {
			throw new AppException(ErrorCode.AUTH_USERNAME_EXISTS);
		}
		user.updateProfile(request.displayName(), request.username(), request.bio());
		try {
			userRepository.flush();
			return UserProfileResponse.from(user);
		} catch (DataIntegrityViolationException ex) {
			throw toDuplicateUsernameError(ex);
		}
	}

	private RuntimeException toDuplicateUsernameError(DataIntegrityViolationException ex) {
		String message = String.valueOf(ex.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
		if (message.contains(USERNAME_UNIQUE_CONSTRAINT)) {
			return new AppException(ErrorCode.AUTH_USERNAME_EXISTS, ex);
		}
		return ex;
	}

	private User findActiveUser(UUID userId) {
		User user = userRepository
				.findById(userId)
				.orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
		if (user.isLocked()) {
			throw new AppException(ErrorCode.AUTH_ACCOUNT_LOCKED);
		}
		return user;
	}
}
