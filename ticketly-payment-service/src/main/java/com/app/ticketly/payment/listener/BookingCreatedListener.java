package com.app.ticketly.payment.listener;

import com.app.ticketly.payment.configuration.RabbitConfig;
import com.app.ticketly.payment.entities.Payment;
import com.app.ticketly.payment.event.BookingCreatedEvent;
import com.app.ticketly.payment.event.PaymentCompletedEvent;
import com.app.ticketly.payment.service.IServicePayment;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// Asynchronous communication: consumes BookingCreated, pays, then publishes PaymentCompleted
@Component
public class BookingCreatedListener {

    private final IServicePayment servicePayment;
    private final RabbitTemplate rabbitTemplate;

    public BookingCreatedListener(IServicePayment servicePayment, RabbitTemplate rabbitTemplate) {
        this.servicePayment = servicePayment;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = RabbitConfig.BOOKING_CREATED_QUEUE)
    public void onBookingCreated(BookingCreatedEvent event) {
        System.out.println(">>> BookingCreated received: booking " + event.getBookingId()
                + " by " + event.getUsername() + ", amount " + event.getAmount());

        Payment payment = servicePayment.processPayment(event);

        PaymentCompletedEvent completed = new PaymentCompletedEvent(
                payment.getBookingId(), payment.getId(), payment.getStatus());
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.PAYMENT_COMPLETED_KEY, completed);
    }
}
