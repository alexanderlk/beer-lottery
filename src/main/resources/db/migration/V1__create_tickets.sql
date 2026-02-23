-- Beer Lottery schema
-- Tickets are numbered 1-100. Only sold tickets are stored.

CREATE TABLE ticket (
    number     INTEGER      NOT NULL,
    owner      VARCHAR(255) NOT NULL,
    bought_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_ticket PRIMARY KEY (number),
    CONSTRAINT chk_ticket_number CHECK (number BETWEEN 1 AND 100)
);
