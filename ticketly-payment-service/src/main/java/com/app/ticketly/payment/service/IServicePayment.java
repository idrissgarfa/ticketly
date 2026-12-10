package com.app.ticketly.payment.service;

import com.app.ticketly.payment.entities.Payment;
import com.app.ticketly.payment.event.BookingCreatedEvent;

import java.util.List;

public interface IServicePayment {

    Payment processPayment(BookingCreatedEvent event);

    List<Payment> getAllPayments();

    Payment getPaymentByBookingId(Long bookingId, String username);
}
