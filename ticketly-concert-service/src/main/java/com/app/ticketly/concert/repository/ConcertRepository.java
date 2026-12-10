package com.app.ticketly.concert.repository;

import com.app.ticketly.concert.entities.Concert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConcertRepository extends JpaRepository<Concert, Long> {

    // derived query: all the concerts of an artist
    List<Concert> findByArtist(String artist);

    // One UPDATE checks and decrements in the database, so two bookings at the
    // same moment can never both take the last seats. Returns the number of
    // updated rows: 1 = reserved, 0 = not enough seats.
    @Modifying(clearAutomatically = true)
    @Query("update Concert c set c.availableSeats = c.availableSeats - :quantity "
            + "where c.id = :id and c.availableSeats >= :quantity")
    int reserveSeats(@Param("id") Long id, @Param("quantity") int quantity);

    // gives seats back, never above the total: 1 = released, 0 = unknown concert
    @Modifying(clearAutomatically = true)
    @Query("update Concert c set c.availableSeats = least(c.availableSeats + :quantity, c.totalSeats) "
            + "where c.id = :id")
    int releaseSeats(@Param("id") Long id, @Param("quantity") int quantity);
}
