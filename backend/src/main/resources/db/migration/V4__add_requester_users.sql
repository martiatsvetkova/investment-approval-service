-- Two additional REQUESTER users for demo/testing, so reviewers have more
-- accounts to create investment applications from. Same password "password".

INSERT INTO users (username, password_hash, enabled) VALUES
    ('frank', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('grace', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE);

INSERT INTO user_roles (user_id, role)
SELECT id, 'REQUESTER' FROM users WHERE username IN ('frank', 'grace');
