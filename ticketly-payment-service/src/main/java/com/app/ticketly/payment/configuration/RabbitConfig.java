package com.app.ticketly.payment.configuration;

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
    public static final String BOOKING_CREATED_QUEUE = "booking.created.queue";

    @Bean
    public TopicExchange bookingsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    // ticketly-payment-service receives the new bookings on this queue
    @Bean
    public Queue bookingCreatedQueue() {
        return new Queue(BOOKING_CREATED_QUEUE, true);
    }

    @Bean
    public Binding bookingCreatedBinding(Queue bookingCreatedQueue, TopicExchange bookingsExchange) {
        return BindingBuilder.bind(bookingCreatedQueue).to(bookingsExchange).with(BOOKING_CREATED_KEY);
    }

    // messages are sent as JSON; on reception, JSON -> the type of the listener's parameter
    @Bean
    public MessageConverter jsonMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
