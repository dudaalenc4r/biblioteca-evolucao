-- =====================================================================================================
-- Migração dos dados do sistema legado (banco "lms", criado por lms.sql) para o esquema web ("biblioteca").
-- Pré-requisitos: os dois bancos no mesmo servidor MySQL/MariaDB e a aplicação já iniciada uma vez
-- (o Flyway cria as tabelas do banco "biblioteca"). Execute com um usuário que leia "lms" e escreva em "biblioteca":
--     mysql -u <usuario> -p < scripts/migracao/migrar-dados-legado.sql
-- O que NÃO é migrado: a tabela password_details (senha em texto puro). O administrador é criado pela
-- aplicação a partir de APP_ADMIN_EMAIL / APP_ADMIN_PASSWORD.
-- =====================================================================================================
START TRANSACTION;

-- 1) Livros. Um livro com Status = 1 SEM registro de empréstimo é resultado do defeito do legado
--    (empréstimo não atômico, D-05): ele volta a ficar disponível.
INSERT INTO biblioteca.books (code, serial_number, title, author, cost, status, section, shelf)
SELECT l.Book_Id, l.Sl_No, TRIM(l.Book_Name), TRIM(l.Book_Author), l.Cost,
       CASE WHEN EXISTS (SELECT 1 FROM lms.customer_details cd WHERE cd.Book_Id = l.Book_Id)
            THEN 'BORROWED' ELSE 'AVAILABLE' END,
       TRIM(l.Section), TRIM(l.`Row_Number`)
FROM lms.library l;

-- 2) Clientes do legado viram usuários MEMBER sem senha (precisam de uma senha definida pelo administrador
--    ou de login social com o mesmo e-mail depois que o administrador atualizar o e-mail real).
INSERT INTO biblioteca.users (name, email, mobile, role, provider, enabled, legacy_customer_id)
SELECT MAX(c.nome), CONCAT(LOWER(c.id), '@legado.biblioteca.local'), MAX(c.celular), 'MEMBER', 'LOCAL', TRUE, c.id
FROM (SELECT Customer_Id AS id, Customer_Name AS nome, Mobile_No AS celular FROM lms.customer_details
      UNION ALL
      SELECT Customer_Id, Customer_Name, NULL FROM lms.customer_feedback) c
GROUP BY c.id;

-- 3) Empréstimos ativos (as datas eram texto AAAA-MM-DD no legado).
INSERT INTO biblioteca.loans (book_id, user_id, borrowed_date, due_date)
SELECT b.id, u.id, STR_TO_DATE(cd.Borrowed_Date, '%Y-%m-%d'), STR_TO_DATE(cd.Return_Date, '%Y-%m-%d')
FROM lms.customer_details cd
JOIN biblioteca.books b ON b.code = cd.Book_Id COLLATE utf8mb4_general_ci
JOIN biblioteca.users u ON u.legacy_customer_id = cd.Customer_Id COLLATE utf8mb4_general_ci;

-- 4) Feedbacks (texto livre do legado -> enum da versão web).
INSERT INTO biblioteca.feedback (user_id, rating, created_at)
SELECT u.id,
       CASE f.Feedback WHEN 'Excellent' THEN 'EXCELLENT' WHEN 'Very Good' THEN 'VERY_GOOD' WHEN 'Good' THEN 'GOOD'
                       WHEN 'Average' THEN 'AVERAGE' ELSE 'SATISFACTORY' END,
       f.Date
FROM lms.customer_feedback f
JOIN biblioteca.users u ON u.legacy_customer_id = f.Customer_Id COLLATE utf8mb4_general_ci;

COMMIT;

-- Conferência
SELECT 'livros' AS tabela, COUNT(*) AS registros FROM biblioteca.books
UNION ALL SELECT 'usuarios migrados', COUNT(*) FROM biblioteca.users WHERE legacy_customer_id IS NOT NULL
UNION ALL SELECT 'emprestimos ativos', COUNT(*) FROM biblioteca.loans WHERE returned_date IS NULL
UNION ALL SELECT 'feedbacks', COUNT(*) FROM biblioteca.feedback
UNION ALL SELECT 'livros presos corrigidos', COUNT(*) FROM lms.library l
          WHERE l.Status = 1 AND NOT EXISTS (SELECT 1 FROM lms.customer_details cd WHERE cd.Book_Id = l.Book_Id);
