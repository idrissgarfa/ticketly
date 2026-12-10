package com.app.ticketly.concert.controller;

import com.app.ticketly.concert.entities.Concert;
import com.app.ticketly.concert.service.IServiceConcert;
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
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content)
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
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    })
    public ResponseEntity<?> getConcertById(@PathVariable Long id) {
        Concert concert = serviceConcert.getConcertById(id);
        if (concert == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Concert " + id + " not found");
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
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "403", description = "Only an ADMIN can add a concert", content = @Content)
    })
    public ResponseEntity<?> addConcert(@RequestBody Concert concert) {
        if (concert.getTitle() == null || concert.getArtist() == null || concert.getVenue() == null
                || concert.getConcertDate() == null || concert.getPrice() < 0 || concert.getTotalSeats() <= 0) {
            return ResponseEntity.badRequest()
                    .body("title, artist, venue and concertDate are required, price >= 0 and totalSeats > 0");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceConcert.addConcert(concert));
    }

    // Endpoint called by ticketly-booking-service through OpenFeign (synchronous communication)
    @PutMapping("/{id}/reserve")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Seats reserved, returns the updated concert",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Concert.class))),
            @ApiResponse(responseCode = "400", description = "Quantity must be positive",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "404", description = "Concert not found",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "409", description = "Not enough seats available",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    })
    public ResponseEntity<?> reserveSeats(@PathVariable Long id, @RequestParam int quantity) {
        if (quantity <= 0) {
            return ResponseEntity.badRequest().body("Quantity must be positive");
        }
        Concert concert = serviceConcert.reserveSeats(id, quantity);
        if (concert == null) {
            // nothing reserved: either the concert does not exist or it has too few seats
            if (serviceConcert.getConcertById(id) == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Concert " + id + " not found");
            }
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Not enough seats available");
        }
        return ResponseEntity.ok(concert);
    }

    // Called by ticketly-booking-service when a booking fails after its seats were reserved
    @PutMapping("/{id}/release")
    @PreAuthorize("hasAnyRole('ticketly_user','ticketly_admin')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Seats given back, returns the updated concert",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Concert.class))),
            @ApiResponse(responseCode = "400", description = "Quantity must be positive",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "404", description = "Concert not found",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    })
    public ResponseEntity<?> releaseSeats(@PathVariable Long id, @RequestParam int quantity) {
        if (quantity <= 0) {
            return ResponseEntity.badRequest().body("Quantity must be positive");
        }
        Concert concert = serviceConcert.releaseSeats(id, quantity);
        if (concert == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Concert " + id + " not found");
        }
        return ResponseEntity.ok(concert);
    }
}
