CREATE TABLE booking (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    concert_id   BIGINT       NOT NULL,
    concert_title VARCHAR(255) NOT NULL,
    username     VARCHAR(255) NOT NULL,
    quantity     INT          NOT NULL,
    total_price  DOUBLE       NOT NULL,
    booking_date DATETIME(6)  NOT NULL,
    status       VARCHAR(20)  NOT NULL
);
