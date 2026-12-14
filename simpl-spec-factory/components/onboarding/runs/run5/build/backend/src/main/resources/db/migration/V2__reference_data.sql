INSERT INTO participant_type (id, value, label, position) VALUES
    ('5c1b0a6e-6b0e-4f3c-9c3a-0a1d2f3e4c01', 'CONSUMER', 'Consumer', 1),
    ('5c1b0a6e-6b0e-4f3c-9c3a-0a1d2f3e4c02', 'DATA_PROVIDER', 'Data Provider', 2),
    ('5c1b0a6e-6b0e-4f3c-9c3a-0a1d2f3e4c03', 'INFRASTRUCTURE_PROVIDER', 'Infrastructure Provider', 3),
    ('5c1b0a6e-6b0e-4f3c-9c3a-0a1d2f3e4c04', 'APPLICATION_PROVIDER', 'Application Provider', 4);

INSERT INTO onboarding_status (id, value, label, position) VALUES
    ('8f031077-1d65-4f9c-96cf-8a388db51461', 'IN_PROGRESS', 'IN PROGRESS', 1),
    ('8f031077-1d65-4f9c-96cf-8a388db51462', 'EVALUATING', 'EVALUATING', 2),
    ('8f031077-1d65-4f9c-96cf-8a388db51463', 'IN_REVIEW', 'IN REVIEW', 3),
    ('8f031077-1d65-4f9c-96cf-8a388db51464', 'APPROVED', 'APPROVED', 4),
    ('8f031077-1d65-4f9c-96cf-8a388db51465', 'REJECTED', 'REJECTED', 5);

INSERT INTO mime_type (id, value, description, creation_timestamp, update_timestamp) VALUES
    ('a7d1c2e0-0000-4000-8000-000000000001', 'application/pdf', 'PDF document', now(), now()),
    ('a7d1c2e0-0000-4000-8000-000000000002', 'image/png', 'PNG image', now(), now()),
    ('a7d1c2e0-0000-4000-8000-000000000003', 'image/jpeg', 'JPEG image', now(), now()),
    ('a7d1c2e0-0000-4000-8000-000000000004', 'text/plain', 'Plain text', now(), now()),
    ('a7d1c2e0-0000-4000-8000-000000000005', 'application/json', 'JSON document', now(), now());
