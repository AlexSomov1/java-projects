package ru.course;


final class Catalog {
    record Field(String name, String label, String type, boolean required) {}
    record Choice(int id, String name) { public String toString() { return name; } }
    record Page(String title, String table, String query, Field... fields) {}

    static final Page DEPARTMENTS = new Page("Отделы", "departments",
        "SELECT id AS \"ID\", name AS \"Название\" FROM departments ORDER BY id",
        new Field("name", "Название", "text", true));
    static final Page EMPLOYEES = new Page("Сотрудники", "employees",
        "SELECT id AS \"ID\", last_name AS \"Фамилия\", first_name AS \"Имя\", " +
        "father_name AS \"Отчество\", position AS \"Должность\", salary AS \"Зарплата\" FROM employees ORDER BY id",
        new Field("last_name", "Фамилия", "text", true), new Field("first_name", "Имя", "text", true),
        new Field("father_name", "Отчество", "text", false), new Field("position", "Должность", "text", true),
        new Field("salary", "Зарплата", "money", true));
    static final Page PROJECTS = new Page("Проекты", "projects",
        "SELECT p.id AS \"ID\", p.name AS \"Проект\", p.cost AS \"Стоимость\", d.name AS \"Отдел\", " +
        "p.date_beg AS \"Начало\", p.date_end AS \"Плановый конец\", p.date_end_real AS \"Фактический конец\" " +
        "FROM projects p LEFT JOIN departments d ON d.id=p.department_id ORDER BY p.id",
        new Field("name", "Проект", "text", true), new Field("cost", "Стоимость", "money", true),
        new Field("department_id", "Отдел", "department", false),
        new Field("date_beg", "Начало (ГГГГ-ММ-ДД)", "date", true),
        new Field("date_end", "Плановый конец (ГГГГ-ММ-ДД)", "date", false),
        new Field("date_end_real", "Фактический конец (ГГГГ-ММ-ДД)", "date", false));
    static final Page MEMBERS = new Page("Состав отделов", "departments_employees",
        "SELECT de.id AS \"ID\", d.name AS \"Отдел\", e.last_name || ' ' || e.first_name AS \"Сотрудник\", " +
        "e.position AS \"Должность\" FROM departments_employees de " +
        "JOIN departments d ON d.id=de.department_id JOIN employees e ON e.id=de.employee_id ORDER BY de.id",
        new Field("department_id", "Отдел", "department", true),
        new Field("employee_id", "Сотрудник", "employee", true));
    static final String PROJECT_REPORT =
        "SELECT p.id AS \"ID\", p.name AS \"Проект\", d.name AS \"Отдел\", p.cost AS \"Стоимость\", " +
        "p.date_beg AS \"Начало\", p.date_end_real AS \"Завершён\", " +
        "CASE WHEN p.date_end_real IS NULL THEN 'В работе' ELSE 'Завершён' END AS \"Статус\" " +
        "FROM projects p LEFT JOIN departments d ON d.id=p.department_id ORDER BY p.id";
    static final String DEPARTMENT_REPORT =
        "SELECT d.id AS \"ID\", d.name AS \"Отдел\", " +
        "(SELECT COUNT(*) FROM departments_employees de WHERE de.department_id=d.id) AS \"Сотрудников\", " +
        "(SELECT COUNT(*) FROM projects p WHERE p.department_id=d.id) AS \"Проектов\", " +
        "(SELECT COALESCE(SUM(e.salary),0) FROM departments_employees de JOIN employees e ON e.id=de.employee_id " +
        "WHERE de.department_id=d.id) AS \"Зарплаты за месяц\" FROM departments d ORDER BY d.id";


}