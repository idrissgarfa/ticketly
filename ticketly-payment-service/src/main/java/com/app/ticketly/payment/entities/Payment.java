package com.app.ticketly.payment.entities;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // one payment per booking
    @Column(unique = true, nullable = false)
    private Long bookingId;

    // taken from the BookingCreated event
    private String username;

    private double amount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime paymentDate;

    private String status;
}
