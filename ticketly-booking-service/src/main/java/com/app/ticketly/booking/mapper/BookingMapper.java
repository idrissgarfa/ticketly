package com.app.ticketly.booking.mapper;

import com.app.ticketly.booking.dto.BookingDTO;
import com.app.ticketly.booking.dto.BookingRequest;
import com.app.ticketly.booking.entities.Booking;
import org.springframework.stereotype.Component;

import java.util.List;

// Converts Booking <-> DTO (pattern DTO, as in TP2)
@Component
public class BookingMapper {

    // the service fills the other fields (title, price, username, date, status)
    public Booking toEntity(BookingRequest request) {
        Booking booking = new Booking();
        booking.setConcertId(request.getConcertId());
        booking.setQuantity(request.getQuantity());
        return booking;
    }

    public BookingDTO toDTO(Booking booking) {
        return new BookingDTO(
                booking.getId(),
                booking.getConcertTitle(),
                booking.getQuantity(),
                booking.getTotalPrice(),
                booking.getStatus(),
                booking.getBookingDate());
    }

    public List<BookingDTO> toDTOList(List<Booking> bookings) {
        return bookings.stream().map(this::toDTO).toList();
    }
}
