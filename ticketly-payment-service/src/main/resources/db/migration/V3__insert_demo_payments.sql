-- demo data: the payments of the demo bookings, made a few seconds after each booking
INSERT INTO payment (id, booking_id, username, amount, payment_date, status) VALUES
(1, 1, 'user1', 120.0, '2026-12-01 18:20:02', 'PAID'),
(2, 2, 'user1', 45.0, '2026-12-02 10:05:02', 'PAID'),
(3, 3, 'sara', 240.0, '2026-12-03 21:40:02', 'PAID'),
(4, 4, 'sara', 100.0, '2026-12-04 12:15:02', 'PAID'),
(5, 5, 'youssef', 120.0, '2026-12-05 09:30:02', 'PAID'),
(6, 6, 'youssef', 110.0, '2026-12-06 16:45:02', 'PAID'),
(7, 7, 'user1', 120.0, '2026-12-07 20:10:02', 'PAID'),
(8, 8, 'sara', 90.0, '2026-12-08 11:25:02', 'PAID');
