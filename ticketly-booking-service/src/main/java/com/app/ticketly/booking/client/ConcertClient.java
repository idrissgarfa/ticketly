package com.app.ticketly.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

// Synchronous communication: OpenFeign asks Eureka for the address of
// ticketly-concert-service, sends the HTTP request and waits for the response.
@FeignClient(name = "ticketly-concert-service")
public interface ConcertClient {

    @PutMapping("/api/concerts/{id}/reserve")
    Concert reserveSeats(@PathVariable("id") Long id, @RequestParam("quantity") int quantity);

    @PutMapping("/api/concerts/{id}/release")
    Concert releaseSeats(@PathVariable("id") Long id, @RequestParam("quantity") int quantity);
}
