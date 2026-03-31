package edu.bsu.cashstorage.service.auth.impl;

import edu.bsu.cashstorage.configuration.KeycloakAdminProperties;
import edu.bsu.cashstorage.dto.user.UserRegistrationRequest;
import edu.bsu.cashstorage.service.auth.KeycloakAdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

import static org.keycloak.OAuth2Constants.CLIENT_CREDENTIALS;
import static org.keycloak.OAuth2Constants.PASSWORD;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeycloakAdminServiceImpl implements KeycloakAdminService {

    private final String realm;
    private final Keycloak keycloak;

    @Autowired
    public KeycloakAdminServiceImpl(KeycloakAdminProperties properties) {
        this.realm = properties.getRealm();
        this.keycloak = KeycloakBuilder.builder()
                .serverUrl(properties.getServerUrl())
                .realm(properties.getRealm())
                .clientId(properties.getClientId())
                .username(properties.getUsername())
                .password(properties.getPassword())
                .grantType(PASSWORD)
                .build();
    }

    @Override
    public void removeUser(UUID userId) {
        try (var ignore = keycloak.realm(realm).users()
                     .delete(userId.toString())) {
            log.info("User deleted: {}", userId);
        } catch (Exception e) {
            log.error("Failed to delete user: {}", userId, e);
            throw new RuntimeException("Failed to delete user", e);
        }
    }

    @Override
    public UUID createUser(UserRegistrationRequest userRegistrationRequest) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(userRegistrationRequest.getUsername());
        user.setEmail(userRegistrationRequest.getEmail());
        user.setFirstName(userRegistrationRequest.getFirstName());
        user.setLastName(userRegistrationRequest.getLastName());
        user.setEnabled(true);

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(userRegistrationRequest.getPassword());
        credential.setTemporary(false);

        user.setCredentials(List.of(credential));

        try (var response = keycloak.realm(realm)
                .users()
                .create(user)) {

            if (response.getStatus() == 201) {
                String location = response.getLocation().getPath();
                String userId = location.substring(location.lastIndexOf('/') + 1);
                log.info("User created: {}", userId);
                return UUID.fromString(userId);
            } else if (response.getStatus() == 409) {
                throw new IllegalArgumentException("User with this email or username already exists");
            } else {
                throw new RuntimeException("Failed to create user. Status: " + response.getStatus());
            }
        }
    }
}