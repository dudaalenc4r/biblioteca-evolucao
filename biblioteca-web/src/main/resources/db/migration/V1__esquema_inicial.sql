-- Esquema da versão web. Substitui as 4 tabelas do legado (lms.sql) por um modelo com chaves estrangeiras,
-- datas tipadas, histórico de empréstimos e usuários com papéis. Compatível com MySQL 8, MariaDB 10.6+ e H2 (modo MySQL).

CREATE TABLE users (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    name               VARCHAR(100) NOT NULL,
    email              VARCHAR(150) NOT NULL,
    password_hash      VARCHAR(100),
    mobile             VARCHAR(20),
    role               VARCHAR(20)  NOT NULL,
    provider           VARCHAR(20)  NOT NULL,
    provider_id        VARCHAR(100),
    enabled            BOOLEAN      NOT NULL DEFAULT TRUE,
    legacy_customer_id VARCHAR(50),
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_provider UNIQUE (provider, provider_id),
    CONSTRAINT uk_users_legacy UNIQUE (legacy_customer_id)
);

CREATE TABLE books (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    code          VARCHAR(35)   NOT NULL,
    serial_number VARCHAR(20),
    title         VARCHAR(150)  NOT NULL,
    author        VARCHAR(100)  NOT NULL,
    cost          DECIMAL(10,2) NOT NULL,
    status        VARCHAR(20)   NOT NULL,
    section       VARCHAR(60)   NOT NULL,
    shelf         VARCHAR(10)   NOT NULL,
    version       BIGINT        NOT NULL DEFAULT 0,
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_books_code UNIQUE (code),
    CONSTRAINT ck_books_cost CHECK (cost >= 0)
);

CREATE INDEX ix_books_title ON books (title);

-- Empréstimos com histórico (o legado apagava o registro na devolução).
-- As colunas geradas active_* garantem NO BANCO as regras do legado:
-- um empréstimo ativo por usuário e por livro (antes: UNIQUE em customer_details).
CREATE TABLE loans (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_id        BIGINT        NOT NULL,
    user_id        BIGINT        NOT NULL,
    borrowed_date  DATE          NOT NULL,
    due_date       DATE          NOT NULL,
    returned_date  DATE,
    fine           DECIMAL(10,2),
    active_user_id BIGINT GENERATED ALWAYS AS (CASE WHEN returned_date IS NULL THEN user_id END),
    active_book_id BIGINT GENERATED ALWAYS AS (CASE WHEN returned_date IS NULL THEN book_id END),
    CONSTRAINT fk_loans_book FOREIGN KEY (book_id) REFERENCES books (id),
    CONSTRAINT fk_loans_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_loans_active_user UNIQUE (active_user_id),
    CONSTRAINT uk_loans_active_book UNIQUE (active_book_id)
);

CREATE TABLE feedback (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    rating     VARCHAR(20)  NOT NULL,
    comment    VARCHAR(500),
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_feedback_user UNIQUE (user_id)
);
