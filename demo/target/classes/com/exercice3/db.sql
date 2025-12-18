CREATE DATABASE mini_football_db;

CREATE USER mini_football_db_manager WITH PASSWORD '123456';

GRANT ALL PRIVILEGES ON DATABASE mini_football_db TO mini_football_db_manager;

\c mini_football_db mini_football_db_manager