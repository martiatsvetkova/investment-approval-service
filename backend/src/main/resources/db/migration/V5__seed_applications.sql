-- Demo investment applications (and their decisions) so reviewers see realistic data
-- without creating it by hand. Reference numbers are fixed; the reference sequence is
-- advanced afterwards so newly created applications continue after the seeded ones.

INSERT INTO investment_applications
    (title, description, amount, currency, requester_id, cost_center_id,
     required_approvals, status, created_at, updated_at, finalized_at, reference_number)
VALUES
    ('New office laptops', 'Replace five aging developer laptops.', 2500.00, 'EUR',
     (SELECT id FROM users WHERE username = 'alice'),
     (SELECT id FROM cost_centers WHERE name = 'Engineering'),
     3, 'PENDING', '2026-11-18 09:00:00+00', '2026-11-18 09:00:00+00', NULL, 'IA-2026-0001'),
    ('SaaS renewals', 'Annual renewal of design tools.', 500.00, 'EUR',
     (SELECT id FROM users WHERE username = 'frank'),
     (SELECT id FROM cost_centers WHERE name = 'SaaS Subscriptions'),
     1, 'PENDING', '2026-11-22 14:00:00+00', '2026-11-22 14:00:00+00', NULL, 'IA-2026-0002'),
    ('Office chairs', 'Ergonomic chairs for the team.', 1000.00, 'EUR',
     (SELECT id FROM users WHERE username = 'grace'),
     (SELECT id FROM cost_centers WHERE name = 'Office'),
     1, 'APPROVED', '2026-11-10 10:00:00+00', '2026-11-10 11:00:00+00', '2026-11-10 11:00:00+00', 'IA-2026-0003'),
    ('Data platform upgrade', 'Bump the analytics cluster.', 2000.00, 'EUR',
     (SELECT id FROM users WHERE username = 'alice'),
     (SELECT id FROM cost_centers WHERE name = 'Data Platform'),
     2, 'APPROVED', '2026-11-05 09:30:00+00', '2026-11-05 11:30:00+00', '2026-11-05 11:30:00+00', 'IA-2026-0004'),
    ('Marketing software', 'New campaign automation tool.', 1500.00, 'EUR',
     (SELECT id FROM users WHERE username = 'erin'),
     (SELECT id FROM cost_centers WHERE name = 'SaaS Subscriptions'),
     2, 'REJECTED', '2026-11-12 11:00:00+00', '2026-11-12 12:00:00+00', '2026-11-12 12:00:00+00', 'IA-2026-0005'),
    ('Server hardware', 'Additional compute nodes.', 3000.00, 'EUR',
     (SELECT id FROM users WHERE username = 'frank'),
     (SELECT id FROM cost_centers WHERE name = 'Engineering'),
     3, 'REJECTED', '2026-11-08 16:00:00+00', '2026-11-08 18:00:00+00', '2026-11-08 18:00:00+00', 'IA-2026-0006'),
    ('Office relocation', 'Move to a larger floor.', 3500.00, 'EUR',
     (SELECT id FROM users WHERE username = 'grace'),
     (SELECT id FROM cost_centers WHERE name = 'Office'),
     4, 'PENDING', '2026-11-20 13:00:00+00', '2026-11-20 13:00:00+00', NULL, 'IA-2026-0007');

INSERT INTO approval_decisions (application_id, approver_id, decision, comment, created_at)
SELECT ia.id, u.id, 'APPROVE', NULL, ia.created_at + interval '1 hour'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0001' AND u.username = 'bob'
UNION ALL
SELECT ia.id, u.id, 'APPROVE', NULL, ia.created_at + interval '1 hour'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0003' AND u.username = 'carol'
UNION ALL
SELECT ia.id, u.id, 'APPROVE', NULL, ia.created_at + interval '1 hour'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0004' AND u.username = 'bob'
UNION ALL
SELECT ia.id, u.id, 'APPROVE', NULL, ia.created_at + interval '2 hours'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0004' AND u.username = 'dave'
UNION ALL
SELECT ia.id, u.id, 'REJECT', 'Budget already allocated elsewhere.', ia.created_at + interval '1 hour'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0005' AND u.username = 'bob'
UNION ALL
SELECT ia.id, u.id, 'APPROVE', NULL, ia.created_at + interval '1 hour'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0006' AND u.username = 'carol'
UNION ALL
SELECT ia.id, u.id, 'REJECT', 'Too expensive this quarter.', ia.created_at + interval '2 hours'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0006' AND u.username = 'dave'
UNION ALL
SELECT ia.id, u.id, 'APPROVE', NULL, ia.created_at + interval '1 hour'
  FROM investment_applications ia, users u
 WHERE ia.reference_number = 'IA-2026-0007' AND u.username = 'bob';

SELECT setval('ia_reference_seq', 7, true);
