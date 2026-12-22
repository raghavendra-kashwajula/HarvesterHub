-- HarvesterHUb V2 Reference Data (roles and standard expense categories)

INSERT INTO roles (name) VALUES
    ('OWNER'),
    ('PARTNER'),
    ('DRIVER'),
    ('ADMIN');

INSERT INTO expense_categories (code, name, description, system_default) VALUES
    ('DIESEL', 'Diesel', 'Fuel consumed by combine harvesters during operations', TRUE),
    ('DRIVER_WAGE', 'Driver wages', 'Operating wages incurred for harvester drivers', TRUE),
    ('HELPER_WAGE', 'Helper wages', 'Operating wages incurred for field and machine helpers', TRUE),
    ('MEALS', 'Meals', 'Daily food and refreshment expenses for crew', TRUE),
    ('REPAIRS', 'Repairs', 'Breakdown fixes and replacement parts', TRUE),
    ('MAINTENANCE', 'Maintenance', 'Scheduled servicing, oil, grease, and filters', TRUE),
    ('TRANSPORT', 'Transport', 'Machine carrier, trailer, and travel costs', TRUE),
    ('EQUIPMENT', 'Equipment', 'Tools, blades, belts, and accessories', TRUE),
    ('INSURANCE', 'Insurance', 'Vehicle and agricultural machinery insurance', TRUE),
    ('PERMITS', 'Permits', 'Road tax, fitness certificates, and permits', TRUE),
    ('OTHER', 'Other expenses', 'Miscellaneous authorized operating expenses', TRUE);
