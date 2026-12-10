-- demo data: confirmed bookings of three customers (users of ticketly-realm)
INSERT INTO booking (id, concert_id, concert_title, username, quantity, total_price, booking_date, status) VALUES
(1, 1, 'Summer Night Live', 'user1', 2, 120.0, '2026-12-01 18:20:00', 'CONFIRMED'),
(2, 2, 'Jazz à Sousse', 'user1', 1, 45.0, '2026-12-02 10:05:00', 'CONFIRMED'),
(3, 1, 'Summer Night Live', 'sara', 4, 240.0, '2026-12-03 21:40:00', 'CONFIRMED'),
(4, 4, 'Rock the Medina', 'sara', 2, 100.0, '2026-12-04 12:15:00', 'CONFIRMED'),
(5, 5, 'Malouf Evening', 'youssef', 3, 120.0, '2026-12-05 09:30:00', 'CONFIRMED'),
(6, 7, 'Strings of Carthage', 'youssef', 2, 110.0, '2026-12-06 16:45:00', 'CONFIRMED'),
(7, 6, 'Electro Sunset', 'user1', 4, 120.0, '2026-12-07 20:10:00', 'CONFIRMED'),
(8, 2, 'Jazz à Sousse', 'sara', 2, 90.0, '2026-12-08 11:25:00', 'CONFIRMED');
