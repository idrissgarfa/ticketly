package com.app.ticketly.auth.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// The account that was created (never the password)
@Data
@JsonPropertyOrder({"message", "username", "email", "firstName", "lastName", "role"})
@NoArgsConstructor
@AllArgsConstructor
public class RegisterResponse {
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String role;
    private String message;
}
