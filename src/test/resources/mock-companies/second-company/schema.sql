-- Test-only mock database for "Second Company (test)", a phone maker.
-- Deliberately unlike BMW India's schema: other table names, one name column,
-- BCrypt passwords, a blacklist flag instead of accident/recall columns.
DROP TABLE IF EXISTS handset_owners;
DROP TABLE IF EXISTS handsets;
DROP TABLE IF EXISTS app_users;

CREATE TABLE app_users (
    user_ref   VARCHAR(20)  PRIMARY KEY,
    user_name  VARCHAR(120) NOT NULL,
    email_addr VARCHAR(150) NOT NULL UNIQUE,
    pw_bcrypt  VARCHAR(100) NOT NULL
);

CREATE TABLE handsets (
    imei_no       CHAR(15)     PRIMARY KEY,
    handset_name  VARCHAR(80)  NOT NULL,
    built_on      DATE,
    guarantee_end DATE,
    market        VARCHAR(40),
    blacklisted   BOOLEAN      DEFAULT FALSE,
    storage_gb    INT
);

CREATE TABLE handset_owners (
    imei_no      CHAR(15)    NOT NULL REFERENCES handsets(imei_no),
    user_ref     VARCHAR(20) NOT NULL REFERENCES app_users(user_ref),
    acquired_on  DATE        NOT NULL,
    how_acquired VARCHAR(30),
    city         VARCHAR(60)
);
