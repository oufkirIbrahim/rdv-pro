-- =============================================================================
-- V1 : schéma initial de Slotly (Document de conception §4)
--
-- Règles suivies partout :
--   * Clés primaires UUID générées par PostgreSQL (gen_random_uuid()).
--   * Toutes les dates/heures absolues en TIMESTAMPTZ : PostgreSQL les stocke en UTC.
--   * Les horaires récurrents (WorkingHours) sont des heures "murales" (TIME) dans le
--     fuseau de l'établissement : 09:00 reste 09:00, été comme hiver.
--   * Chaque table métier porte business_id (multi-établissements, §3.4).
--   * Énumérations en VARCHAR + CHECK : plus simple à faire évoluer qu'un type ENUM.
--
-- Une migration déjà appliquée ne se modifie JAMAIS : on crée V2, V3...
-- =============================================================================

-- btree_gist permet de mélanger "=" (staff_id) et "&&" (chevauchement de plages)
-- dans une même contrainte d'exclusion, utilisée sur appointment.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- -----------------------------------------------------------------------------
-- business : l'établissement du professionnel
-- -----------------------------------------------------------------------------
CREATE TABLE business (
    id                         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name                       VARCHAR(150) NOT NULL,
    slug                       VARCHAR(100) NOT NULL,
    address                    VARCHAR(255),
    phone                      VARCHAR(30),
    logo_url                   VARCHAR(500),
    description                TEXT,
    category                   VARCHAR(50),
    time_zone                  VARCHAR(50)  NOT NULL DEFAULT 'Europe/Paris',
    -- Paramètres de réservation
    min_booking_notice_minutes INTEGER      NOT NULL DEFAULT 60,
    max_booking_horizon_days   INTEGER      NOT NULL DEFAULT 90,
    slot_step_minutes          INTEGER      NOT NULL DEFAULT 15,
    manual_confirmation        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uk_business_slug UNIQUE (slug),
    CONSTRAINT ck_business_slug_format CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    CONSTRAINT ck_business_notice CHECK (min_booking_notice_minutes >= 0),
    CONSTRAINT ck_business_horizon CHECK (max_booking_horizon_days > 0),
    CONSTRAINT ck_business_step CHECK (slot_step_minutes > 0)
);

-- -----------------------------------------------------------------------------
-- staff : un collaborateur d'un établissement
-- user_id pointera vers le compte de connexion (Keycloak, phase 2) : pas de FK ici.
-- -----------------------------------------------------------------------------
CREATE TABLE staff (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id  UUID         NOT NULL REFERENCES business (id) ON DELETE CASCADE,
    user_id      UUID,
    display_name VARCHAR(100) NOT NULL,
    color        CHAR(7)      NOT NULL DEFAULT '#3B82F6',
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    -- Sert de cible aux FK composites (voir appointment) : garantit qu'un rendez-vous
    -- ne peut pas mélanger un collaborateur d'un établissement A avec un établissement B.
    CONSTRAINT uk_staff_id_business UNIQUE (id, business_id),
    CONSTRAINT ck_staff_color CHECK (color ~ '^#[0-9A-Fa-f]{6}$')
);
CREATE INDEX ix_staff_business ON staff (business_id);

-- -----------------------------------------------------------------------------
-- service : une prestation (coupe homme, massage 1h...)
-- -----------------------------------------------------------------------------
CREATE TABLE service (
    id                   UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id          UUID          NOT NULL REFERENCES business (id) ON DELETE CASCADE,
    name                 VARCHAR(150)  NOT NULL,
    description          TEXT,
    duration_minutes     INTEGER       NOT NULL,
    price                NUMERIC(10,2) NOT NULL DEFAULT 0,
    buffer_before_minutes INTEGER      NOT NULL DEFAULT 0,
    buffer_after_minutes INTEGER       NOT NULL DEFAULT 0,
    active               BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uk_service_id_business UNIQUE (id, business_id),
    CONSTRAINT ck_service_duration CHECK (duration_minutes > 0),
    CONSTRAINT ck_service_price CHECK (price >= 0),
    CONSTRAINT ck_service_buffers CHECK (buffer_before_minutes >= 0 AND buffer_after_minutes >= 0)
);
CREATE INDEX ix_service_business ON service (business_id);

-- -----------------------------------------------------------------------------
-- staff_service : table de jointure n-n "quel collaborateur fait quelle prestation"
-- La clé primaire composite empêche les doublons.
-- -----------------------------------------------------------------------------
CREATE TABLE staff_service (
    staff_id   UUID NOT NULL REFERENCES staff (id)   ON DELETE CASCADE,
    service_id UUID NOT NULL REFERENCES service (id) ON DELETE CASCADE,

    CONSTRAINT pk_staff_service PRIMARY KEY (staff_id, service_id)
);
-- La PK indexe déjà (staff_id, service_id) ; cet index sert la recherche inverse
-- "quels collaborateurs font ce service ?".
CREATE INDEX ix_staff_service_service ON staff_service (service_id);

-- -----------------------------------------------------------------------------
-- working_hours : plages de travail récurrentes, par jour de la semaine
-- day_of_week suit la norme ISO 8601 (1 = lundi ... 7 = dimanche), comme
-- java.time.DayOfWeek.getValue() : aucune conversion à faire côté Java.
-- Plusieurs lignes par jour possibles (ex. 09:00-12:00 puis 14:00-19:00).
-- -----------------------------------------------------------------------------
CREATE TABLE working_hours (
    id          UUID     PRIMARY KEY DEFAULT gen_random_uuid(),
    staff_id    UUID     NOT NULL REFERENCES staff (id) ON DELETE CASCADE,
    day_of_week SMALLINT NOT NULL,
    start_time  TIME     NOT NULL,
    end_time    TIME     NOT NULL,

    CONSTRAINT ck_working_hours_day CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT ck_working_hours_range CHECK (end_time > start_time)
);
CREATE INDEX ix_working_hours_staff_day ON working_hours (staff_id, day_of_week);

-- -----------------------------------------------------------------------------
-- time_off : absences, congés, blocages ponctuels (instants absolus => UTC)
-- -----------------------------------------------------------------------------
CREATE TABLE time_off (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    staff_id   UUID         NOT NULL REFERENCES staff (id) ON DELETE CASCADE,
    start_at   TIMESTAMPTZ  NOT NULL,
    end_at     TIMESTAMPTZ  NOT NULL,
    reason     VARCHAR(255),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_time_off_range CHECK (end_at > start_at)
);
CREATE INDEX ix_time_off_staff_start ON time_off (staff_id, start_at);

-- -----------------------------------------------------------------------------
-- customer : le fichier clients, propre à chaque établissement
-- -----------------------------------------------------------------------------
CREATE TABLE customer (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id       UUID         NOT NULL REFERENCES business (id) ON DELETE CASCADE,
    first_name        VARCHAR(100) NOT NULL,
    last_name         VARCHAR(100) NOT NULL,
    email             VARCHAR(255),
    phone             VARCHAR(30),
    notes             TEXT,
    marketing_consent BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uk_customer_id_business UNIQUE (id, business_id),
    CONSTRAINT ck_customer_contact CHECK (email IS NOT NULL OR phone IS NOT NULL)
);
CREATE INDEX ix_customer_business ON customer (business_id);
-- Un même email ne peut exister qu'une fois par établissement, sans tenir compte
-- des majuscules. Index "partiel" : les clients sans email ne sont pas concernés.
CREATE UNIQUE INDEX uk_customer_business_email
    ON customer (business_id, lower(email)) WHERE email IS NOT NULL;

-- -----------------------------------------------------------------------------
-- appointment : le cœur du système
-- -----------------------------------------------------------------------------
CREATE TABLE appointment (
    id           UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id  UUID          NOT NULL REFERENCES business (id) ON DELETE CASCADE,
    staff_id     UUID          NOT NULL,
    service_id   UUID          NOT NULL,
    customer_id  UUID          NOT NULL,
    start_at     TIMESTAMPTZ   NOT NULL,
    end_at       TIMESTAMPTZ   NOT NULL,
    status       VARCHAR(20)   NOT NULL DEFAULT 'confirmed',
    price        NUMERIC(10,2) NOT NULL,
    source       VARCHAR(20)   NOT NULL DEFAULT 'online',
    -- Jeton secret envoyé au client pour gérer son RDV sans compte (lien dans l'email).
    manage_token UUID          NOT NULL DEFAULT gen_random_uuid(),
    notes        TEXT,
    -- Verrou optimiste JPA (@Version) : détecte deux modifications simultanées.
    version      BIGINT        NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),

    -- FK composites : staff, service et client doivent appartenir AU MÊME établissement
    -- que le rendez-vous. PostgreSQL le garantit, même si le code Java a un bug.
    CONSTRAINT fk_appointment_staff    FOREIGN KEY (staff_id, business_id)    REFERENCES staff (id, business_id),
    CONSTRAINT fk_appointment_service  FOREIGN KEY (service_id, business_id)  REFERENCES service (id, business_id),
    CONSTRAINT fk_appointment_customer FOREIGN KEY (customer_id, business_id) REFERENCES customer (id, business_id),

    CONSTRAINT uk_appointment_manage_token UNIQUE (manage_token),
    CONSTRAINT ck_appointment_range  CHECK (end_at > start_at),
    CONSTRAINT ck_appointment_price  CHECK (price >= 0),
    CONSTRAINT ck_appointment_status CHECK (status IN ('pending', 'confirmed', 'cancelled', 'completed', 'no_show')),
    CONSTRAINT ck_appointment_source CHECK (source IN ('online', 'manual')),

    -- ANTI DOUBLE RÉSERVATION (§5) :
    -- deux lignes ne peuvent pas avoir le même staff_id (=) ET des plages qui se
    -- chevauchent (&&), tant que le RDV est actif (pending/confirmed).
    -- '[)' = début inclus, fin exclue : un RDV 10:00-10:30 et un autre 10:30-11:00
    -- se touchent sans se chevaucher, c'est autorisé.
    -- Un RDV annulé libère donc le créneau.
    CONSTRAINT ex_appointment_no_overlap EXCLUDE USING gist (
        staff_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status IN ('pending', 'confirmed'))
);
-- Agenda du pro : "les RDV de mon établissement entre telle et telle date".
CREATE INDEX ix_appointment_business_start ON appointment (business_id, start_at);
-- Agenda d'un collaborateur (et calcul des disponibilités).
CREATE INDEX ix_appointment_staff_start    ON appointment (staff_id, start_at);
-- Historique d'un client.
CREATE INDEX ix_appointment_customer       ON appointment (customer_id);
CREATE INDEX ix_appointment_service        ON appointment (service_id);
