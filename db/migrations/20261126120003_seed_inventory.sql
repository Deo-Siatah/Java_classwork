-- migrate:up
-- Opening stock for every branch/drink pair.
--
-- Migrations 1 and 2 created and seeded the reference tables only, so `inventory` started empty:
-- every branch reported zero stock, the customer catalogue rendered nothing, and restocking failed
-- with 404 because `UPDATE inventory ...` matched no row.
--
-- Quantities vary per branch and drink so the demo does not look uniform, and all sit above the
-- 10-unit threshold so no alert fires until a real order pushes a row under it.
INSERT INTO inventory (branch_id, drink_id, quantity, min_threshold)
SELECT b.branch_id,
       d.drink_id,
       12 + (b.branch_id * 11 + d.drink_id * 17) % 48,
       10
FROM branches b
CROSS JOIN drinks d
ON CONFLICT (branch_id, drink_id) DO NOTHING;

-- migrate:down
DELETE FROM inventory;
