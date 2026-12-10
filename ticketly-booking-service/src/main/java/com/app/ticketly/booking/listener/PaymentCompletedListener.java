package com.app.ticketly.booking.listener;

import com.app.ticketly.booking.configuration.RabbitConfig;
import com.app.ticketly.booking.event.PaymentCompletedEvent;
import com.app.ticketly.booking.service.IServiceBooking;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

// Asynchronous communication: receives the payment result from ticketly-payment-service
@Component
public class PaymentCompletedListener {

    private final IServiceBooking serviceBooking;

    public PaymentCompletedListener(IServiceBooking serviceBooking) {
        this.serviceBooking = serviceBooking;
    }

    @RabbitListener(queues = RabbitConfig.PAYMENT_COMPLETED_QUEUE)
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        System.out.println(">>> PaymentCompleted received for booking " + event.getBookingId()
                + " (payment " + event.getPaymentId() + ", " + event.getStatus() + ")");
        if ("PAID".equals(event.getStatus())) {
            serviceBooking.confirmBooking(event.getBookingId());
        }
    }
}
