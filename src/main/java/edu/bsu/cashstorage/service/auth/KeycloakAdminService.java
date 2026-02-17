package edu.bsu.cashstorage.service.auth;

import edu.bsu.cashstorage.dto.user.UserRegistrationRequest;

import java.util.UUID;

public interface KeycloakAdminService {
    UUID createUser(UserRegistrationRequest userRegistrationRequest);

    void removeUser(UUID userId);
}
