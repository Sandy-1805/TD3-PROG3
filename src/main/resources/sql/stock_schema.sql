CREATE TABLE IF NOT EXISTS stock_movement (
    id SERIAL PRIMARY KEY,
    id_ingredient INTEGER REFERENCES ingredient(id) ON DELETE CASCADE,
    quantity NUMERIC(10, 2) NOT NULL,
    unit VARCHAR(20) NOT NULL DEFAULT 'KG',
    movement_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

INSERT INTO stock_movement (id_ingredient, quantity, unit, movement_date) VALUES
(1, 5.0, 'KG', '2026-01-10 08:00:00'),
(1, 3.0, 'KG', '2026-01-15 09:30:00'),

(2, 10.0, 'KG', '2026-01-10 08:15:00'),
(2, -0.15, 'KG', '2026-01-20 12:00:00'),

(3, 20.0, 'KG', '2026-01-05 07:45:00'),
(3, -1.0, 'KG', '2026-01-20 13:30:00'),

(4, 15.0, 'KG', '2026-01-12 10:00:00'),
(4, -0.3, 'KG', '2026-01-20 14:00:00'),

(5, 8.0, 'KG', '2026-01-12 10:15:00'),
(5, -0.2, 'KG', '2026-01-20 14:05:00');