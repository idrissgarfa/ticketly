package com.app.ticketly.booking.repository;

import com.app.ticketly.booking.entities.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // derived query: the bookings of one user
    List<Booking> findByUsername(String username);

    // derived query: a booking only if it belongs to this user
    Optional<Booking> findByIdAndUsername(Long id, String username);
}
