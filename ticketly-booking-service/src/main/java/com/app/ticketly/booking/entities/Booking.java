package com.app.ticketly.booking.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // the concert lives in ticketly-concert-service: we only keep its id
    private Long concertId;

    // copy of the concert title at booking time, so listing bookings needs no extra call
    private String concertTitle;

    // taken from the JWT (preferred_username)
    private String username;

    private int quantity;
    private double totalPrice;
    private LocalDateTime bookingDate;

    // PENDING, then CONFIRMED when ticketly-payment-service sends PaymentCompleted
    private String status;
}
