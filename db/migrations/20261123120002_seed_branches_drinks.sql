-- migrate:up
INSERT INTO branches (branch_name, location) VALUES
    ('NAIROBI', 'Headquarter Server'),
    ('NAKURU', 'Nakuru Town Branch'),
    ('MOMBASA', 'Mombasa Coastal Branch'),
    ('KISUMU', 'Kisumu Lakefront Branch')
ON CONFLICT (branch_name) DO NOTHING;

INSERT INTO drinks (brand_name, category, unit_price) VALUES
    ('Tusker Lager 500ml', 'Beer', 220.00),
    ('White Cap Crisp 500ml', 'Beer', 220.00),
    ('Guinness Stout 500ml', 'Beer', 250.00),
    ('Coca-Cola 500ml', 'Soda', 80.00),
    ('Fanta Orange 500ml', 'Soda', 80.00),
    ('Sprite 500ml', 'Soda', 80.00),
    ('Minute Maid Mango 400ml', 'Juice', 130.00),
    ('Delmonte Pineapple 1L', 'Juice', 250.00),
    ('Dasani Water 500ml', 'Water', 60.00),
    ('Kilimanjaro Water 1L', 'Water', 100.00);

-- migrate:down
DELETE FROM drinks WHERE brand_name IN (
    'Tusker Lager 500ml',
    'White Cap Crisp 500ml',
    'Guinness Stout 500ml',
    'Coca-Cola 500ml',
    'Fanta Orange 500ml',
    'Sprite 500ml',
    'Minute Maid Mango 400ml',
    'Delmonte Pineapple 1L',
    'Dasani Water 500ml',
    'Kilimanjaro Water 1L'
);

DELETE FROM branches WHERE branch_name IN ('NAIROBI', 'NAKURU', 'MOMBASA', 'KISUMU');
