-- Demo data.
-- All demo users share the password "password" (BCrypt hash below).
-- alice: REQUESTER. bob/carol/dave: APPROVER. erin: REQUESTER + APPROVER.

INSERT INTO users (username, password_hash, enabled) VALUES
    ('alice', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('bob',   '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('carol', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('dave',  '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('erin',  '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE);

INSERT INTO user_roles (user_id, role)
SELECT id, 'REQUESTER' FROM users WHERE username = 'alice'
UNION ALL SELECT id, 'APPROVER' FROM users WHERE username = 'bob'
UNION ALL SELECT id, 'APPROVER' FROM users WHERE username = 'carol'
UNION ALL SELECT id, 'APPROVER' FROM users WHERE username = 'dave'
UNION ALL SELECT id, 'REQUESTER' FROM users WHERE username = 'erin'
UNION ALL SELECT id, 'APPROVER' FROM users WHERE username = 'erin';

INSERT INTO categories (name) VALUES ('IT Equipment'), ('Software'), ('Facilities');

INSERT INTO cost_centers (category_id, name)
SELECT c.id, 'Engineering' FROM categories c WHERE c.name = 'IT Equipment'
UNION ALL SELECT c.id, 'Data Platform' FROM categories c WHERE c.name = 'IT Equipment'
UNION ALL SELECT c.id, 'SaaS Subscriptions' FROM categories c WHERE c.name = 'Software'
UNION ALL SELECT c.id, 'Office' FROM categories c WHERE c.name = 'Facilities';
