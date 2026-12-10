-- demo data: four more concerts, and the seats already sold by the demo bookings
INSERT INTO concert (id, title, artist, venue, concert_date, price, total_seats, available_seats) VALUES
(4, 'Rock the Medina', 'Myrath', 'Théâtre de plein air de Hammamet', '2027-08-05 21:00:00', 50.0, 800, 798),
(5, 'Malouf Evening', 'Zied Gharsa', 'Cité de la Culture, Tunis', '2027-04-12 20:00:00', 40.0, 300, 297),
(6, 'Electro Sunset', 'Amine K', 'Marina de Port El Kantaoui', '2027-06-28 22:00:00', 30.0, 1000, 996),
(7, 'Strings of Carthage', 'Orchestre Symphonique Tunisien', 'Acropolium de Carthage', '2027-05-18 19:30:00', 55.0, 400, 398);

UPDATE concert SET available_seats = 494 WHERE id = 1;
UPDATE concert SET available_seats = 197 WHERE id = 2;
