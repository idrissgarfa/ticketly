package com.app.ticketly.concert.controller;

import com.app.ticketly.concert.dto.ConcertRequest;
import com.app.ticketly.concert.dto.ErrorResponse;
import com.app.ticketly.concert.entities.Concert;
import com.app.ticketly.concert.service.IServiceConcert;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/concerts")
public class ConcertController {

    private final IServiceConcert serviceConcert;

    public ConcertController(IServiceConcert serviceConcert) {
        this.serviceConcert = serviceConcert;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of all concerts"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<Concert> getAllConcerts() {
        return serviceConcert.getAllConcerts();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Concert found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Concert.class))),
            @ApiResponse(responseCode = "404", description = "Concert not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> getConcertById(@PathVariable Long id) {
        Concert concert = serviceConcert.getConcertById(id);
        if (concert == null) {
            return error(HttpStatus.NOT_FOUND, "Concert " + id + " not found");
        }
        return ResponseEntity.ok(concert);
    }

    @GetMapping("/artist")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Concerts of the artist (may be empty)")
    })
    public List<Concert> getConcertsByArtist(@RequestParam String artist) {
        return serviceConcert.getConcertsByArtist(artist);
    }

    @PostMapping
    @PreAuthorize("hasRole('ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Concert created",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Concert.class))),
            @ApiResponse(responseCode = "400", description = "Missing field, negative price or no seats",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Only an ADMIN can add a concert",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> addConcert(@RequestBody ConcertRequest request) {
        if (isBlank(request.getTitle()) || isBlank(request.getArtist()) || isBlank(request.getVenue())
                || request.getConcertDate() == null || request.getPrice() < 0 || request.getTotalSeats() <= 0) {
            return error(HttpStatus.BAD_REQUEST, "title, artist, venue and concertDate are required, price >= 0 and totalSeats > 0");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceConcert.addConcert(request));
    }

    // Endpoint called by ticketly-booking-service through OpenFeign (synchronous communication)
    @Hidden // internal: called by booking-service only, not shown in Swagger
    @PutMapping("/{id}/reserve")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Seats reserved, returns the updated concert",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Concert.class))),
            @ApiResponse(responseCode = "400", description = "Quantity must be positive",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Concert not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Not enough seats available",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> reserveSeats(@PathVariable Long id, @RequestParam int quantity) {
        if (quantity <= 0) {
            return error(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        Concert concert = serviceConcert.reserveSeats(id, quantity);
        if (concert == null) {
            // nothing reserved: either the concert does not exist or it has too few seats
            if (serviceConcert.getConcertById(id) == null) {
                return error(HttpStatus.NOT_FOUND, "Concert " + id + " not found");
            }
            return error(HttpStatus.CONFLICT, "Not enough seats available");
        }
        return ResponseEntity.ok(concert);
    }

    // Called by ticketly-booking-service when a booking fails after its seats were reserved
    @Hidden // internal: called by booking-service only, not shown in Swagger
    @PutMapping("/{id}/release")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Seats given back, returns the updated concert",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Concert.class))),
            @ApiResponse(responseCode = "400", description = "Quantity must be positive",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Concert not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> releaseSeats(@PathVariable Long id, @RequestParam int quantity) {
        if (quantity <= 0) {
            return error(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        Concert concert = serviceConcert.releaseSeats(id, quantity);
        if (concert == null) {
            return error(HttpStatus.NOT_FOUND, "Concert " + id + " not found");
        }
        return ResponseEntity.ok(concert);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // every error of this service has the same JSON shape: {"status", "error", "message"}
    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status, message));
    }
}
