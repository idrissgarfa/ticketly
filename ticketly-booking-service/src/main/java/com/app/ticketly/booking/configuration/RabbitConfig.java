package com.app.ticketly.booking.configuration;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "bookings.exchange";
    public static final String BOOKING_CREATED_KEY = "booking.created";
    public static final String PAYMENT_COMPLETED_KEY = "payment.completed";
    public static final String PAYMENT_COMPLETED_QUEUE = "payment.completed.queue";
    public static final String BOOKING_CREATED_QUEUE = "booking.created.queue";

    // ticketly-booking-service publishes BookingCreated on this exchange
    @Bean
    public TopicExchange bookingsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    // Declared here too (ticketly-payment-service also declares it): the queue exists as soon
    // as ticketly-booking-service starts, so a booking made before ticketly-payment-service ever
    // started waits in the queue instead of being dropped by the exchange.
    @Bean
    public Queue bookingCreatedQueue() {
        return new Queue(BOOKING_CREATED_QUEUE, true);
    }

    @Bean
    public Binding bookingCreatedBinding(Queue bookingCreatedQueue, TopicExchange bookingsExchange) {
        return BindingBuilder.bind(bookingCreatedQueue).to(bookingsExchange).with(BOOKING_CREATED_KEY);
    }

    // ticketly-booking-service listens to the payments on this queue
    @Bean
    public Queue paymentCompletedQueue() {
        return new Queue(PAYMENT_COMPLETED_QUEUE, true);
    }

    @Bean
    public Binding paymentCompletedBinding(Queue paymentCompletedQueue, TopicExchange bookingsExchange) {
        return BindingBuilder.bind(paymentCompletedQueue).to(bookingsExchange).with(PAYMENT_COMPLETED_KEY);
    }

    // messages are sent as JSON; on reception, JSON -> the type of the listener's parameter
    @Bean
    public MessageConverter jsonMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
