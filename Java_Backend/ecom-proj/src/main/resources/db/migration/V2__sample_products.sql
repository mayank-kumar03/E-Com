-- The six products from the original data.sql, with their original ids. Hide them through the admin API when you
-- have your own.
INSERT INTO categories (id, name, slug) VALUES
    (1, 'Smartphones', 'smartphones'), (2, 'Laptops', 'laptops'), (3, 'Audio', 'audio'),
    (4, 'Accessories', 'accessories'), (5, 'Gaming', 'gaming');

INSERT INTO products (id, category_id, name, description, brand, release_date) VALUES
    (1, 1, 'iPhone 15', 'Apple smartphone with A16 Bionic chip', 'Apple', '2023-09-22'),
    (2, 1, 'Galaxy S24', 'Samsung flagship with AI features', 'Samsung', '2024-01-17'),
    (3, 2, 'MacBook Air M3', 'Lightweight laptop for professionals', 'Apple', '2024-03-08'),
    (4, 3, 'Sony WH-1000XM5', 'Noise cancelling wireless headphones', 'Sony', '2022-05-20'),
    (5, 4, 'Logitech MX Master 3S', 'Ergonomic performance mouse', 'Logitech', '2022-09-28'),
    (6, 5, 'PlayStation 5', 'Next-gen gaming console', 'Sony', '2020-11-12');

INSERT INTO product_variants (id, product_id, sku, name, price_amount, currency, is_default) VALUES
    (1, 1, 'APL-IP15', 'Standard', 999.99, 'USD', TRUE),
    (2, 2, 'SAM-S24', 'Standard', 850.00, 'USD', TRUE),
    (3, 3, 'APL-MBA-M3', 'Standard', 1200.50, 'USD', TRUE),
    (4, 4, 'SNY-XM5', 'Standard', 348.00, 'USD', TRUE),
    (5, 5, 'LOG-MX3S', 'Standard', 99.99, 'USD', TRUE),
    (6, 6, 'SNY-PS5', 'Standard', 499.99, 'USD', TRUE);

INSERT INTO inventory (variant_id, quantity) VALUES (1, 50), (2, 40), (3, 25), (4, 100), (5, 200), (6, 0);

-- New rows continue after the fixed ids above.
SELECT setval(pg_get_serial_sequence('categories', 'id'), 5);
SELECT setval(pg_get_serial_sequence('products', 'id'), 6);
SELECT setval(pg_get_serial_sequence('product_variants', 'id'), 6);
