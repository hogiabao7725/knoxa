package com.knoxa.backend.features.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.knoxa.backend.common.exception.AppException;
import com.knoxa.backend.common.exception.ErrorCode;
import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.dto.request.UpdateProfileRequest;
import com.knoxa.backend.features.auth.dto.response.UserProfileResponse;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.repository.UserRepository;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

	@Mock private UserRepository userRepository;

	private UserProfileService userProfileService;

	@BeforeEach
	void setUp() {
		userProfileService = new UserProfileService(userRepository);
	}

	@Test
	void getProfile_WhenUserActive_ShouldReturnProfile() {
		User user = buildActiveUser();
		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

		UserProfileResponse profile = userProfileService.getProfile(user.getId());

		assertThat(profile.id()).isEqualTo(user.getId());
		assertThat(profile.email()).isEqualTo("alice@example.com");
		assertThat(profile.username()).isEqualTo("alice_a1b2c3");
		assertThat(profile.displayName()).isEqualTo("Alice");
		assertThat(profile.bio()).isEqualTo("Knowledge builder");
		assertThat(profile.avatarUrl()).isEqualTo("https://cdn.example.com/avatar.png");
		assertThat(profile.role()).isEqualTo(Role.USER);
	}

	@Test
	void getProfile_WhenUserNotFound_ShouldThrowUnauthorized() {
		UUID userId = UUID.randomUUID();
		when(userRepository.findById(userId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> userProfileService.getProfile(userId))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.UNAUTHORIZED);
	}

	@Test
	void getProfile_WhenUserLocked_ShouldThrowAccountLocked() {
		User user = buildActiveUser();
		user.lock();
		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

		assertThatThrownBy(() -> userProfileService.getProfile(user.getId()))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_ACCOUNT_LOCKED);
	}

	@Test
	void updateProfile_WhenInputValid_ShouldNormalizeUpdateAndKeepAvatar() {
		User user = buildActiveUser();
		UpdateProfileRequest request =
				new UpdateProfileRequest("  Alice Nguyen  ", "  Alice_Dev  ", "   ");

		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
		when(userRepository.existsByUsernameIgnoreCaseAndIdNot("alice_dev", user.getId()))
				.thenReturn(false);

		UserProfileResponse profile = userProfileService.updateProfile(user.getId(), request);

		verify(userRepository).flush();
		assertThat(profile.displayName()).isEqualTo("Alice Nguyen");
		assertThat(profile.username()).isEqualTo("alice_dev");
		assertThat(profile.bio()).isNull();
		assertThat(profile.avatarUrl()).isEqualTo("https://cdn.example.com/avatar.png");
	}

	@Test
	void updateProfile_WhenUsernameTaken_ShouldThrowUsernameExists() {
		User user = buildActiveUser();
		UpdateProfileRequest request = new UpdateProfileRequest("Alice", "taken_name", "Bio");

		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
		when(userRepository.existsByUsernameIgnoreCaseAndIdNot("taken_name", user.getId()))
				.thenReturn(true);

		assertThatThrownBy(() -> userProfileService.updateProfile(user.getId(), request))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_USERNAME_EXISTS);

		verify(userRepository, never()).flush();
	}

	@Test
	void updateProfile_WhenConcurrentUsernameConflict_ShouldMapToUsernameExists() {
		User user = buildActiveUser();
		UpdateProfileRequest request = new UpdateProfileRequest("Alice", "race_name", "Bio");
		SQLException psqlException =
				new SQLException("duplicate key value violates unique constraint \"uq_users_username_lower\"");
		DataIntegrityViolationException springException =
				new DataIntegrityViolationException("constraint violation", psqlException);

		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
		when(userRepository.existsByUsernameIgnoreCaseAndIdNot("race_name", user.getId()))
				.thenReturn(false);
		doThrow(springException).when(userRepository).flush();

		assertThatThrownBy(() -> userProfileService.updateProfile(user.getId(), request))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_USERNAME_EXISTS);
	}

	@Test
	void updateProfile_WhenUnknownDataIntegrityViolation_ShouldRethrowOriginalException() {
		User user = buildActiveUser();
		UpdateProfileRequest request = new UpdateProfileRequest("Alice", "valid_name", "Bio");
		DataIntegrityViolationException unknownException =
				new DataIntegrityViolationException("other constraint error");

		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
		when(userRepository.existsByUsernameIgnoreCaseAndIdNot("valid_name", user.getId()))
				.thenReturn(false);
		doThrow(unknownException).when(userRepository).flush();

		assertThatThrownBy(() -> userProfileService.updateProfile(user.getId(), request))
				.isSameAs(unknownException);
	}

	private User buildActiveUser() {
		return User.builder()
				.id(UUID.randomUUID())
				.email("alice@example.com")
				.username("alice_a1b2c3")
				.passwordHash("hashed-pass")
				.displayName("Alice")
				.bio("Knowledge builder")
				.avatarUrl("https://cdn.example.com/avatar.png")
				.build();
	}
}
