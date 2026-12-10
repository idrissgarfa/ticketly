package com.app.ticketly.booking.controller;

import com.app.ticketly.booking.dto.BookingDTO;
import com.app.ticketly.booking.dto.BookingRequest;
import com.app.ticketly.booking.dto.ErrorResponse;
import com.app.ticketly.booking.service.IServiceBooking;
import feign.FeignException;
import org.springframework.amqp.AmqpException;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final IServiceBooking serviceBooking;

    public BookingController(IServiceBooking serviceBooking) {
        this.serviceBooking = serviceBooking;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Booking created with status PENDING",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BookingDTO.class))),
            @ApiResponse(responseCode = "400", description = "Quantity must be positive",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Concert not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Not enough seats available",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT, or token refused by ticketly-concert-service",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Token refused by ticketly-concert-service",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "ticketly-concert-service or RabbitMQ unavailable",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> addBooking(@RequestBody BookingRequest request, Authentication authentication) {
        if (request.getConcertId() == null || request.getQuantity() <= 0) {
            return error(HttpStatus.BAD_REQUEST, "concertId is required and quantity must be positive");
        }
        try {
            BookingDTO booking = serviceBooking.addBooking(request, authentication.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(booking);
        } catch (FeignException.NotFound e) {
            return error(HttpStatus.NOT_FOUND, "Concert " + request.getConcertId() + " not found");
        } catch (FeignException.Conflict e) {
            return error(HttpStatus.CONFLICT, "Not enough seats available");
        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            // ticketly-concert-service refused the forwarded token (expired, or role missing)
            return error(HttpStatus.valueOf(e.status()), "Token refused by ticketly-concert-service");
        } catch (FeignException e) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "ticketly-concert-service unavailable");
        } catch (AmqpException e) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Message broker unavailable, booking cancelled");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Booking found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BookingDTO.class))),
            @ApiResponse(responseCode = "404", description = "Booking not found or not yours",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> getBookingById(@PathVariable Long id, Authentication authentication) {
        BookingDTO booking = serviceBooking.getBookingById(id, authentication.getName());
        if (booking == null) {
            return error(HttpStatus.NOT_FOUND, "Booking " + id + " not found");
        }
        return ResponseEntity.ok(booking);
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Bookings of the authenticated user")
    })
    public List<BookingDTO> getMyBookings(Authentication authentication) {
        return serviceBooking.getBookingsByUsername(authentication.getName());
    }

    @GetMapping
    @PreAuthorize("hasRole('ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "All bookings"),
            @ApiResponse(responseCode = "403", description = "Only an ADMIN can list all bookings", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<BookingDTO> getAllBookings() {
        return serviceBooking.getAllBookings();
    }

    // every error of this service has the same JSON shape: {"status", "error", "message"}
    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status, message));
    }
}
