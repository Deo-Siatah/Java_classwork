-- migrate:up
CREATE TABLE branches (
    branch_id SERIAL PRIMARY KEY,
    branch_name VARCHAR(50) NOT NULL UNIQUE,
    location VARCHAR(100) NOT NULL,
    CONSTRAINT branches_branch_name_check CHECK (branch_name IN ('NAIROBI', 'NAKURU', 'MOMBASA', 'KISUMU'))
);

CREATE TABLE drinks (
    drink_id SERIAL PRIMARY KEY,
    brand_name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    unit_price NUMERIC(10, 2) NOT NULL CHECK (unit_price > 0),
    CONSTRAINT drinks_category_check CHECK (category IN ('Beer', 'Soda', 'Juice', 'Water'))
);

CREATE TABLE inventory (
    inventory_id SERIAL PRIMARY KEY,
    branch_id INT NOT NULL REFERENCES branches(branch_id) ON DELETE CASCADE,
    drink_id INT NOT NULL REFERENCES drinks(drink_id) ON DELETE CASCADE,
    quantity INT NOT NULL CHECK (quantity >= 0),
    min_threshold INT NOT NULL DEFAULT 10 CHECK (min_threshold >= 0),
    CONSTRAINT unique_branch_drink UNIQUE (branch_id, drink_id)
);

CREATE TABLE customers (
    customer_id SERIAL PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) UNIQUE
);

CREATE TABLE orders (
    order_id SERIAL PRIMARY KEY,
    customer_id INT NOT NULL REFERENCES customers(customer_id),
    branch_id INT NOT NULL REFERENCES branches(branch_id),
    order_date TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_amount NUMERIC(10, 2) NOT NULL CHECK (total_amount >= 0)
);

CREATE TABLE order_items (
    item_id SERIAL PRIMARY KEY,
    order_id INT NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,
    drink_id INT NOT NULL REFERENCES drinks(drink_id),
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10, 2) NOT NULL CHECK (unit_price > 0),
    subtotal NUMERIC(10, 2) NOT NULL CHECK (subtotal > 0)
);

CREATE INDEX idx_inventory_branch_id ON inventory (branch_id);
CREATE INDEX idx_inventory_drink_id ON inventory (drink_id);
CREATE INDEX idx_orders_branch_id ON orders (branch_id);
CREATE INDEX idx_orders_customer_id ON orders (customer_id);
CREATE INDEX idx_orders_order_date ON orders (order_date);
CREATE INDEX idx_order_items_order_id ON order_items (order_id);
CREATE INDEX idx_order_items_drink_id ON order_items (drink_id);
CREATE INDEX idx_customers_phone_number ON customers (phone_number);

-- migrate:down
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS inventory;
DROP TABLE IF EXISTS drinks;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS branches;
