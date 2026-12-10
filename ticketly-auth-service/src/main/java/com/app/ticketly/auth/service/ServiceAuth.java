package com.app.ticketly.auth.service;

import com.app.ticketly.auth.configuration.KeycloakProperties;
import com.app.ticketly.auth.dto.LoginRequest;
import com.app.ticketly.auth.dto.RegisterRequest;
import com.app.ticketly.auth.dto.RegisterResponse;
import com.app.ticketly.auth.dto.TokenResponse;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Ticketly stores no users: everything here is an HTTP call to Keycloak.
// Errors from Keycloak (HttpClientErrorException) or Keycloak being down (ResourceAccessException)
// are passed up to AuthController, which turns them into the right HTTP status.
@Service
public class ServiceAuth implements IServiceAuth {

    private final KeycloakProperties keycloak;
    private final RestClient restClient;

    public ServiceAuth(KeycloakProperties keycloak) {
        this.keycloak = keycloak;
        // a Keycloak that hangs gives 503 after a few seconds instead of blocking the request forever
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(Duration.ofSeconds(3));
        timeouts.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(timeouts).build();
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        // Same call as the curl command: Keycloak checks the password and signs the JWT
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", keycloak.getClientId());
        form.add("username", request.getUsername());
        form.add("password", request.getPassword());
        return requestToken(keycloak.getRealm(), form);
    }

    @Override
    public RegisterResponse register(RegisterRequest request) {
        String adminToken = adminToken();
        String usersUrl = keycloak.getServerUrl() + "/admin/realms/" + keycloak.getRealm() + "/users";

        // 1. create the user with its password (Keycloak answers 409 if the username or email is taken)
        Map<String, Object> user = Map.of(
                "username", request.getUsername(),
                "email", request.getEmail(),
                "firstName", request.getFirstName(),
                "lastName", request.getLastName(),
                "enabled", true,
                "emailVerified", true,
                "credentials", List.of(Map.of("type", "password", "value", request.getPassword(), "temporary", false)));
        URI location = restClient.post().uri(usersUrl)
                .headers(h -> h.setBearerAuth(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .body(user)
                .retrieve()
                .toBodilessEntity()
                .getHeaders().getLocation();
        if (location == null) {
            throw new IllegalStateException("Keycloak created the user but did not say where");
        }
        String userUrl = location.toString();

        // 2. give the new user the realm role USER (which contains ticketly_user)
        try {
            Map<?, ?> userRole = restClient.get()
                    .uri(keycloak.getServerUrl() + "/admin/realms/" + keycloak.getRealm() + "/roles/USER")
                    .headers(h -> h.setBearerAuth(adminToken))
                    .retrieve()
                    .body(Map.class);
            restClient.post().uri(userUrl + "/role-mappings/realm")
                    .headers(h -> h.setBearerAuth(adminToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(userRole))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            // no account without a role: remove the half-created user, then report the first error
            try {
                restClient.delete().uri(userUrl).headers(h -> h.setBearerAuth(adminToken)).retrieve().toBodilessEntity();
            } catch (RuntimeException deleteError) {
                e.addSuppressed(deleteError);
            }
            throw e;
        }

        // the account as Keycloak stored it (username and email in lower case), never the password
        return new RegisterResponse(request.getUsername().toLowerCase(Locale.ROOT),
                request.getEmail().toLowerCase(Locale.ROOT), request.getFirstName(), request.getLastName(),
                "USER", "Account created, you can now log in");
    }

    // Token of the Keycloak administrator (master realm), needed to call the admin API
    private String adminToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", "admin-cli");
        form.add("username", keycloak.getAdminUsername());
        form.add("password", keycloak.getAdminPassword());
        return requestToken("master", form).getAccessToken();
    }

    private TokenResponse requestToken(String realm, MultiValueMap<String, String> form) {
        return restClient.post()
                .uri(keycloak.getServerUrl() + "/realms/" + realm + "/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);
    }
}
