package com.app.ticketly.booking.service;

import com.app.ticketly.booking.client.Concert;
import com.app.ticketly.booking.client.ConcertClient;
import com.app.ticketly.booking.configuration.RabbitConfig;
import com.app.ticketly.booking.dto.BookingDTO;
import com.app.ticketly.booking.dto.BookingRequest;
import com.app.ticketly.booking.entities.Booking;
import com.app.ticketly.booking.event.BookingCreatedEvent;
import com.app.ticketly.booking.mapper.BookingMapper;
import com.app.ticketly.booking.repository.BookingRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ServiceBooking implements IServiceBooking {

    private final BookingRepository bookingRepository;
    private final BookingMapper bookingMapper;
    private final ConcertClient concertClient;
    private final RabbitTemplate rabbitTemplate;

    public ServiceBooking(BookingRepository bookingRepository, BookingMapper bookingMapper,
                          ConcertClient concertClient, RabbitTemplate rabbitTemplate) {
        this.bookingRepository = bookingRepository;
        this.bookingMapper = bookingMapper;
        this.concertClient = concertClient;
        this.rabbitTemplate = rabbitTemplate;
    }

    // The caller checks quantity > 0. Feign errors (404, 409, service down)
    // are thrown as FeignException and handled in the controller.
    @Override
    public BookingDTO addBooking(BookingRequest request, String username) {
        // synchronous call: we wait for ticketly-concert-service to reserve the seats
        Concert concert = concertClient.reserveSeats(request.getConcertId(), request.getQuantity());

        Booking booking = bookingMapper.toEntity(request);
        booking.setConcertTitle(concert.getTitle());
        booking.setUsername(username);
        booking.setTotalPrice(concert.getPrice() * request.getQuantity());
        booking.setBookingDate(LocalDateTime.now());
        booking.setStatus("PENDING");
        try {
            // saved (committed) before the event is sent, so the payment answer always finds it
            bookingRepository.save(booking);

            // asynchronous: publish the event and return without waiting for the payment
            BookingCreatedEvent event = new BookingCreatedEvent(
                    booking.getId(), booking.getConcertId(), username, booking.getTotalPrice());
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.BOOKING_CREATED_KEY, event);
        } catch (RuntimeException e) {
            // the booking failed: give the seats back to ticketly-concert-service, then delete it
            // (delete does nothing if the booking was never saved)
            try {
                concertClient.releaseSeats(request.getConcertId(), request.getQuantity());
                bookingRepository.delete(booking);
            } catch (RuntimeException undoError) {
                System.out.println(">>> Could not undo booking for concert " + request.getConcertId()
                        + " (" + request.getQuantity() + " seats): " + undoError.getMessage());
            }
            throw e;
        }

        return bookingMapper.toDTO(booking);
    }

    // a user only sees his own bookings (null = not found or not his)
    @Override
    public BookingDTO getBookingById(Long id, String username) {
        return bookingRepository.findByIdAndUsername(id, username).map(bookingMapper::toDTO).orElse(null);
    }

    @Override
    public List<BookingDTO> getBookingsByUsername(String username) {
        return bookingMapper.toDTOList(bookingRepository.findByUsername(username));
    }

    @Override
    public List<BookingDTO> getAllBookings() {
        return bookingMapper.toDTOList(bookingRepository.findAll());
    }

    @Override
    public void confirmBooking(Long bookingId) {
        bookingRepository.findById(bookingId).ifPresent(booking -> {
            booking.setStatus("CONFIRMED");
            bookingRepository.save(booking);
        });
    }
}
