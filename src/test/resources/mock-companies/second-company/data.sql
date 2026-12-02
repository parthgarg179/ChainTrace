-- Invented test data. Every account's password is: demo123 (BCrypt).
INSERT INTO app_users (user_ref, user_name, email_addr, pw_bcrypt) VALUES
 ('U-1', 'Asha Verma',  'asha@second.test',  '$2a$10$m7YezGdRT5Dfk2JltFspH.NO.zSfmmSkrVpESYPAq/3QzGADYnio6'),
 ('U-2', 'Dev Kapoor',  'dev@second.test',   '$2a$10$m7YezGdRT5Dfk2JltFspH.NO.zSfmmSkrVpESYPAq/3QzGADYnio6');

INSERT INTO handsets (imei_no, handset_name, built_on, guarantee_end, market, blacklisted, storage_gb) VALUES
 ('356098123456786', 'Test Phone X', DATE '2022-01-10', DATE '2023-02-01', 'Delhi', FALSE, 128);

INSERT INTO handset_owners (imei_no, user_ref, acquired_on, how_acquired, city) VALUES
 ('356098123456786', 'U-1', DATE '2022-02-01', 'Store',  'Delhi'),
 ('356098123456786', 'U-2', DATE '2024-05-20', 'Resale', 'Jaipur');
