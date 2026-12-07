BEGIN;

CREATE TABLE employees (
    id          SERIAL PRIMARY KEY,           -- автоинкремент
    first_name  VARCHAR(50)  NOT NULL,
    father_name VARCHAR(50),
    last_name   VARCHAR(50)  NOT NULL,
    position    VARCHAR(50)  NOT NULL,
    salary      NUMERIC(12,2) NOT NULL CHECK (salary >= 0)
);

-- Отделы
CREATE TABLE departments (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE          -- UNIQUE нужен для ON CONFLICT (name)
);

-- Проекты
CREATE TABLE projects (
    id             SERIAL PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    cost           NUMERIC(14,2) NOT NULL CHECK (cost >= 0),
    department_id  INTEGER REFERENCES departments(id) ON DELETE CASCADE,
    date_beg       DATE NOT NULL,
    date_end       DATE,
    date_end_real  DATE,
    CHECK (date_end IS NULL OR date_end >= date_beg)
);

-- Привязка служащих к отделам (кто в каком отделе работает)
CREATE TABLE departments_employees (
    id            SERIAL PRIMARY KEY,
    department_id INTEGER NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    employee_id   INTEGER NOT NULL REFERENCES employees(id)   ON DELETE CASCADE,
    UNIQUE (department_id, employee_id)         -- служащий не может быть в отделе дважды
);

COMMIT;
