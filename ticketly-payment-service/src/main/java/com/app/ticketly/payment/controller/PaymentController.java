package com.app.ticketly.payment.controller;

import com.app.ticketly.payment.dto.ErrorResponse;
import com.app.ticketly.payment.entities.Payment;
import com.app.ticketly.payment.service.IServicePayment;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Payments are created by the RabbitMQ listener, not by this controller
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final IServicePayment servicePayment;

    public PaymentController(IServicePayment servicePayment) {
        this.servicePayment = servicePayment;
    }

    @GetMapping
    @PreAuthorize("hasRole('ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "All payments"),
            @ApiResponse(responseCode = "403", description = "Only an ADMIN can list payments", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<Payment> getAllPayments() {
        return servicePayment.getAllPayments();
    }

    @GetMapping("/booking/{bookingId}")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Payment of the booking",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Payment.class))),
            @ApiResponse(responseCode = "404", description = "No payment yet for this booking, or not yours",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> getPaymentByBookingId(@PathVariable Long bookingId, Authentication authentication) {
        Payment payment = servicePayment.getPaymentByBookingId(bookingId, authentication.getName());
        if (payment == null) {
            return error(HttpStatus.NOT_FOUND, "No payment for booking " + bookingId);
        }
        return ResponseEntity.ok(payment);
    }

    // every error of this service has the same JSON shape: {"status", "error", "message"}
    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status, message));
    }
}
