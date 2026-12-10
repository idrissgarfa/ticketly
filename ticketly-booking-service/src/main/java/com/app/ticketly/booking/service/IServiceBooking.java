package com.app.ticketly.booking.service;

import com.app.ticketly.booking.dto.BookingDTO;
import com.app.ticketly.booking.dto.BookingRequest;

import java.util.List;

public interface IServiceBooking {

    BookingDTO addBooking(BookingRequest request, String username);

    BookingDTO getBookingById(Long id, String username);

    List<BookingDTO> getBookingsByUsername(String username);

    List<BookingDTO> getAllBookings();

    void confirmBooking(Long bookingId);
}
