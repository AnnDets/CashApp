package edu.bsu.cashstorage.service;

import edu.bsu.cashstorage.configuration.SecurityUtils;
import edu.bsu.cashstorage.dto.user.UserRegistrationRequest;
import edu.bsu.cashstorage.entity.User;
import edu.bsu.cashstorage.mapper.UserMapper;
import edu.bsu.cashstorage.repository.UserRepository;
import edu.bsu.cashstorage.service.auth.KeycloakAdminService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final KeycloakAdminService keycloakAdminService;
    private final UserMapper userMapper;

    /**
     * Gets the current user from the JWT token.
     * If the user doesn't exist in the database yet, auto-provisions from JWT claims.
     */
    @Transactional
    public User getCurrentUser() {
        UUID keycloakId = SecurityUtils.getCurrentKeycloakUserId();
        return userRepository.findById(keycloakId)
                .orElseGet(() -> autoProvisionUser(keycloakId));
    }

    @Transactional(readOnly = true)
    public User getUserDetails(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));
    }

    @Transactional
    public User updateProfile(UUID userId, User updated) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));
        userMapper.patchEntity(updated, user);
        return userRepository.save(user);
    }

    @Transactional
    public void deleteAccount(UUID userId) {
        keycloakAdminService.removeUser(userId);
        userRepository.deleteById(userId);
    }

    /**
     * Registers a new user via Keycloak Admin API and creates a local profile.
     */
    @Transactional
    public User registerUser(UserRegistrationRequest request) {
        UUID keycloakUserId = keycloakAdminService.createUser(request);

        User user = userMapper.toEntity(request, keycloakUserId);

        User savedUser = userRepository.save(user);
        log.info("Registered new user with ID: {}", savedUser.getId());
        return savedUser;
    }

    private User autoProvisionUser(UUID keycloakId) {
        log.info("Auto-provisioning user profile for Keycloak ID: {}", keycloakId);
        String email = SecurityUtils.getCurrentUserEmail();
        String username = SecurityUtils.getCurrentUsername();
        String firstName = SecurityUtils.getFirstName();
        String lastName = SecurityUtils.getLastName();

        User user = new User();
        user.setId(keycloakId);
        email = email != null ? email : keycloakId.toString();
        user.setEmail(email);
        user.setUsername(username != null ? username : email);
        user.setFirstName(firstName);
        user.setLastName(lastName);

        return userRepository.save(user);
    }
}