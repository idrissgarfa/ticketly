package com.app.ticketly.booking.controller;

import com.app.ticketly.booking.dto.BookingDTO;
import com.app.ticketly.booking.dto.BookingRequest;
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
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "404", description = "Concert not found",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "409", description = "Not enough seats available",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT, or token refused by ticketly-concert-service", content = @Content),
            @ApiResponse(responseCode = "403", description = "Token refused by ticketly-concert-service", content = @Content),
            @ApiResponse(responseCode = "503", description = "ticketly-concert-service or RabbitMQ unavailable",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    })
    public ResponseEntity<?> addBooking(@RequestBody BookingRequest request, Authentication authentication) {
        if (request.getConcertId() == null || request.getQuantity() <= 0) {
            return ResponseEntity.badRequest().body("concertId is required and quantity must be positive");
        }
        try {
            BookingDTO booking = serviceBooking.addBooking(request, authentication.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(booking);
        } catch (FeignException.NotFound e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Concert " + request.getConcertId() + " not found");
        } catch (FeignException.Conflict e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Not enough seats available");
        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            // ticketly-concert-service refused the forwarded token (expired, or role missing)
            return ResponseEntity.status(e.status()).body("Token refused by ticketly-concert-service");
        } catch (FeignException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("ticketly-concert-service unavailable");
        } catch (AmqpException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Message broker unavailable, booking cancelled");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Booking found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BookingDTO.class))),
            @ApiResponse(responseCode = "404", description = "Booking not found or not yours",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    })
    public ResponseEntity<?> getBookingById(@PathVariable Long id, Authentication authentication) {
        BookingDTO booking = serviceBooking.getBookingById(id, authentication.getName());
        if (booking == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Booking " + id + " not found");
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
            @ApiResponse(responseCode = "403", description = "Only an ADMIN can list all bookings", content = @Content)
    })
    public List<BookingDTO> getAllBookings() {
        return serviceBooking.getAllBookings();
    }
}
