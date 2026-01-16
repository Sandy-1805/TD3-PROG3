ALTER TABLE dish 
ADD COLUMN IF NOT EXISTS selling_price NUMERIC(10, 2);

ALTER TABLE ingredient 
DROP COLUMN IF EXISTS id_dish,
DROP COLUMN IF EXISTS required_quantity;

CREATE TABLE IF NOT EXISTS dish_ingredient (
    id SERIAL PRIMARY KEY,
    id_dish INTEGER NOT NULL REFERENCES dish(id) ON DELETE CASCADE,
    id_ingredient INTEGER NOT NULL REFERENCES ingredient(id) ON DELETE CASCADE,
    quantity_required NUMERIC(10, 2) NOT NULL DEFAULT 1.00,
    unit VARCHAR(20) NOT NULL DEFAULT 'KG',
    UNIQUE(id_dish, id_ingredient)
);