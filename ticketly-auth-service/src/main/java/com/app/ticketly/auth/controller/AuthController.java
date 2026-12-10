package com.app.ticketly.auth.controller;

import com.app.ticketly.auth.dto.ErrorResponse;
import com.app.ticketly.auth.dto.LoginRequest;
import com.app.ticketly.auth.dto.RegisterRequest;
import com.app.ticketly.auth.dto.RegisterResponse;
import com.app.ticketly.auth.dto.TokenResponse;
import com.app.ticketly.auth.service.IServiceAuth;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.Locale;
import java.util.Map;

// Public endpoints: no token needed to create an account or to log in
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IServiceAuth serviceAuth;

    public AuthController(IServiceAuth serviceAuth) {
        this.serviceAuth = serviceAuth;
    }

    @PostMapping("/register")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Account created with the role USER",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = RegisterResponse.class))),
            @ApiResponse(responseCode = "400", description = "A field is missing, the password is under 8 characters, or Keycloak refused a value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Username or email already taken",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Keycloak is not reachable",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (isBlank(request.getUsername()) || isBlank(request.getEmail()) || isBlank(request.getFirstName())
                || isBlank(request.getLastName()) || isBlank(request.getPassword())) {
            return error(HttpStatus.BAD_REQUEST, "username, email, firstName, lastName and password are required");
        }
        if (request.getPassword().length() < 8) {
            return error(HttpStatus.BAD_REQUEST, "password must have at least 8 characters");
        }
        try {
            serviceAuth.register(request);
            // Keycloak stores username and email in lower case
            RegisterResponse account = new RegisterResponse(request.getUsername().toLowerCase(Locale.ROOT),
                    request.getEmail().toLowerCase(Locale.ROOT),
                    request.getFirstName(), request.getLastName(), "USER", "Account created, you can now log in");
            return ResponseEntity.status(HttpStatus.CREATED).body(account);
        } catch (HttpClientErrorException.Conflict e) {
            return error(HttpStatus.CONFLICT, "Username or email already taken");
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            // the Keycloak admin login was refused: our configuration is wrong, not the user's input
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Auth service cannot manage Keycloak users (check keycloak.admin-*)");
        } catch (HttpClientErrorException e) {
            return error(HttpStatus.BAD_REQUEST, keycloakMessage(e));
        } catch (RestClientException e) {
            // Keycloak down, starting up (5xx) or answering something unreadable
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Keycloak is not reachable");
        }
    }

    @PostMapping("/login")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "JWT to paste in the Authorize button of the other services",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "username or password missing",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Wrong username or password",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Keycloak is not reachable",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (isBlank(request.getUsername()) || isBlank(request.getPassword())) {
            return error(HttpStatus.BAD_REQUEST, "username and password are required");
        }
        try {
            return ResponseEntity.ok(serviceAuth.login(request));
        } catch (HttpClientErrorException e) {
            // Keycloak answers "invalid_grant" (401, or 400 for a disabled account) when the credentials are refused
            if (e.getStatusCode().value() == 401 || e.getResponseBodyAsString().contains("invalid_grant")) {
                return error(HttpStatus.UNAUTHORIZED, "Wrong username or password");
            }
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Login is misconfigured: " + e.getStatusText());
        } catch (RestClientException e) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Keycloak is not reachable");
        }
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status, message));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Keycloak explains a refusal in "errorMessage", for example "invalidEmailMessage"
    private String keycloakMessage(HttpClientErrorException e) {
        try {
            Map<?, ?> body = e.getResponseBodyAs(Map.class);
            if (body != null && body.get("errorMessage") != null) {
                String code = body.get("errorMessage").toString();
                if (code.contains("invalid-email") || code.contains("invalidEmail")) {
                    return "email is not a valid address";
                }
                return "Refused by Keycloak: " + code;
            }
        } catch (RuntimeException ignored) {
            // body is not JSON: fall back to the status text
        }
        return "Refused by Keycloak: " + e.getStatusText();
    }
}
