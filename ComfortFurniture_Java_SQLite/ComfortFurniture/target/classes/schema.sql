PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS product_type (
    product_type_id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    coefficient REAL NOT NULL CHECK (coefficient > 0)
);

CREATE TABLE IF NOT EXISTS material_type (
    material_type_id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    loss_percent REAL NOT NULL CHECK (loss_percent >= 0)
);

CREATE TABLE IF NOT EXISTS workshop (
    workshop_id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    workshop_type TEXT NOT NULL,
    workers_count INTEGER NOT NULL CHECK (workers_count >= 0)
);

CREATE TABLE IF NOT EXISTS product (
    product_id INTEGER PRIMARY KEY AUTOINCREMENT,
    article TEXT NOT NULL,
    product_type_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    min_partner_price NUMERIC NOT NULL CHECK (min_partner_price >= 0),
    material_type_id INTEGER NOT NULL,
    FOREIGN KEY (product_type_id) REFERENCES product_type(product_type_id),
    FOREIGN KEY (material_type_id) REFERENCES material_type(material_type_id)
);

CREATE TABLE IF NOT EXISTS product_workshop (
    product_workshop_id INTEGER PRIMARY KEY AUTOINCREMENT,
    product_id INTEGER NOT NULL,
    workshop_id INTEGER NOT NULL,
    production_hours REAL NOT NULL CHECK (production_hours >= 0),
    FOREIGN KEY (product_id) REFERENCES product(product_id) ON DELETE CASCADE,
    FOREIGN KEY (workshop_id) REFERENCES workshop(workshop_id),
    UNIQUE(product_id, workshop_id)
);

CREATE INDEX IF NOT EXISTS idx_product_name ON product(name);
CREATE INDEX IF NOT EXISTS idx_product_article ON product(article);

-- Представление для списка продукции и суммарного времени изготовления.
CREATE VIEW IF NOT EXISTS product_list_view AS
SELECT p.product_id, p.article, pt.name AS product_type, p.name AS product_name,
       p.min_partner_price, mt.name AS material_name,
       CAST(COALESCE(SUM(pw.production_hours), 0) AS INTEGER) AS production_time_hours
FROM product p
JOIN product_type pt ON pt.product_type_id = p.product_type_id
JOIN material_type mt ON mt.material_type_id = p.material_type_id
LEFT JOIN product_workshop pw ON pw.product_id = p.product_id
GROUP BY p.product_id;
