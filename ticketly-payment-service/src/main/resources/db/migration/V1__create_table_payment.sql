CREATE TABLE payment (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id   BIGINT      NOT NULL UNIQUE,
    amount       DOUBLE      NOT NULL,
    payment_date DATETIME(6) NOT NULL,
    status       VARCHAR(20) NOT NULL
);
