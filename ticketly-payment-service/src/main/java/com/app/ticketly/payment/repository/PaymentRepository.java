package com.app.ticketly.payment.repository;

import com.app.ticketly.payment.entities.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // derived query: the payment of a booking
    Optional<Payment> findByBookingId(Long bookingId);

    // derived query: the payment of a booking, only if it belongs to this user
    Optional<Payment> findByBookingIdAndUsername(Long bookingId, String username);
}
