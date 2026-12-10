package com.app.ticketly.concert.service;

import com.app.ticketly.concert.dto.ConcertRequest;
import com.app.ticketly.concert.entities.Concert;

import java.util.List;

public interface IServiceConcert {

    List<Concert> getAllConcerts();

    Concert getConcertById(Long id);

    Concert addConcert(ConcertRequest request);

    List<Concert> getConcertsByArtist(String artist);

    Concert reserveSeats(Long id, int quantity);

    Concert releaseSeats(Long id, int quantity);
}
