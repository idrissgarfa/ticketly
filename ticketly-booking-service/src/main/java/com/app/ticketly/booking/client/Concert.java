package com.app.ticketly.booking.client;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// The fields of the concert returned by ticketly-concert-service that a booking needs (not an entity here)
@Getter
@Setter
@NoArgsConstructor
public class Concert {

    private String title;
    private double price;
}
