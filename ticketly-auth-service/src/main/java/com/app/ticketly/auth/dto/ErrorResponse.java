package com.app.ticketly.auth.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

// Every error of this service has the same JSON shape, for example
// {"status": 409, "error": "Conflict", "message": "Username or email already taken"}
@Data
@JsonPropertyOrder({"status", "error", "message"})
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    private int status;
    private String error;
    private String message;

    public ErrorResponse(HttpStatus status, String message) {
        this(status.value(), status.getReasonPhrase(), message);
    }
}
