CREATE TABLE concert (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(255) NOT NULL,
    artist          VARCHAR(255) NOT NULL,
    venue           VARCHAR(255) NOT NULL,
    concert_date    DATETIME(6)  NOT NULL,
    price           DOUBLE       NOT NULL,
    total_seats     INT          NOT NULL,
    available_seats INT          NOT NULL
);
