MERGE INTO app_users (username, password, role) KEY (username)
VALUES ('admin', '$2a$10$0Rj5i9eFd7NgwN7Nf4f6Oe5ejFwlS7x8eqX6QTHxwPjta6mW2qP2a', 'ADMIN');
