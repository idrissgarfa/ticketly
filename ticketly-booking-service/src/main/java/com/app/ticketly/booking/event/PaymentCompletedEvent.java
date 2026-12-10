package com.app.ticketly.booking.event;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Message sent by ticketly-payment-service to RabbitMQ when a booking is paid
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCompletedEvent {

    private Long bookingId;
    private Long paymentId;
    private String status;
}
