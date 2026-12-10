package com.app.ticketly.payment.service;

import com.app.ticketly.payment.entities.Payment;
import com.app.ticketly.payment.event.BookingCreatedEvent;
import com.app.ticketly.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ServicePayment implements IServicePayment {

    private final PaymentRepository paymentRepository;

    public ServicePayment(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    // Simulated payment: always PAID. If RabbitMQ delivers the same message
    // twice, the existing payment is returned instead of paying twice.
    @Override
    public Payment processPayment(BookingCreatedEvent event) {
        Payment existing = paymentRepository.findByBookingId(event.getBookingId()).orElse(null);
        if (existing != null) {
            return existing;
        }
        Payment payment = new Payment(null, event.getBookingId(), event.getUsername(), event.getAmount(), LocalDateTime.now(), "PAID");
        return paymentRepository.save(payment);
    }

    @Override
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    @Override
    public Payment getPaymentByBookingId(Long bookingId, String username) {
        return paymentRepository.findByBookingIdAndUsername(bookingId, username).orElse(null);
    }
}
