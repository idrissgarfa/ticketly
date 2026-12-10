package com.app.ticketly.payment.event;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Message sent by ticketly-booking-service to RabbitMQ when a booking is created
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BookingCreatedEvent {

    private Long bookingId;
    private Long concertId;
    private String username;
    private double amount;
}
