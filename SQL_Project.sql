CREATE DATABASE topic03
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
USE topic03;
SELECT DATABASE();
CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    role ENUM('STUDENT', 'MANAGEMENT') NOT NULL
);
DESCRIBE users;

CREATE TABLE students (
    student_id INT PRIMARY KEY,
    academic_year TINYINT NOT NULL,
    major VARCHAR(100) NOT NULL,
    student_code VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,

    CONSTRAINT fk_students_users
        FOREIGN KEY (student_id)
        REFERENCES users(user_id)
);
DESCRIBE students;

-- check if it has FOREIGN KEY (`student_id`)
-- REFERENCES `users` (`user_id`)
SHOW CREATE TABLE students; 


CREATE TABLE management (
    user_id INT PRIMARY KEY,

    CONSTRAINT fk_management_users
        FOREIGN KEY (user_id)
        REFERENCES users(user_id)
);

-- SHOW CREATE TABLE management;


CREATE TABLE courses (
    course_id INT AUTO_INCREMENT PRIMARY KEY,
    course_code VARCHAR(20) NOT NULL UNIQUE,
    credits TINYINT NOT NULL,
    course_name VARCHAR(100) NOT NULL
);
SHOW CREATE TABLE courses;

CREATE TABLE course_sections (
    section_id INT AUTO_INCREMENT PRIMARY KEY,
    max_capacity INT NOT NULL,
    semester VARCHAR(20) NOT NULL,
    section_code VARCHAR(20) NOT NULL,
    academic_year SMALLINT NOT NULL,
    status ENUM('OPEN', 'CLOSED') NOT NULL DEFAULT 'CLOSED',
    course_id INT NOT NULL,

    CONSTRAINT fk_course_sections_courses
        FOREIGN KEY (course_id)
        REFERENCES courses(course_id)
);
SHOW CREATE TABLE course_sections;

CREATE TABLE registrations (
    registration_id INT AUTO_INCREMENT PRIMARY KEY,
    status ENUM('REGISTERED', 'CANCELLED')
        NOT NULL DEFAULT 'REGISTERED',
    registered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    section_id INT NOT NULL,
    student_id INT NOT NULL,

    CONSTRAINT fk_registrations_sections
        FOREIGN KEY (section_id)
        REFERENCES course_sections(section_id),

    CONSTRAINT fk_registrations_students
        FOREIGN KEY (student_id)
        REFERENCES students(student_id),

    CONSTRAINT uq_student_section
        UNIQUE (student_id, section_id)
);
SHOW CREATE TABLE registrations;

CREATE TABLE prerequisites (
    prerequisite_course_id INT NOT NULL,
    course_id INT NOT NULL,

    PRIMARY KEY (prerequisite_course_id, course_id),

    CONSTRAINT fk_prerequisites_required_course
        FOREIGN KEY (prerequisite_course_id)
        REFERENCES courses(course_id),

    CONSTRAINT fk_prerequisites_course
        FOREIGN KEY (course_id)
        REFERENCES courses(course_id)
);
SHOW CREATE TABLE prerequisites;

-- CHECK TABLE
SHOW TABLES;
-- check all foreign key 
SELECT
    TABLE_NAME,
    COLUMN_NAME,
    CONSTRAINT_NAME,
    REFERENCED_TABLE_NAME,
    REFERENCED_COLUMN_NAME
FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'topic03'
  AND REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY TABLE_NAME;
-- check unique 
SELECT
    TABLE_NAME,
    COLUMN_NAME,
    INDEX_NAME,
    NON_UNIQUE
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'topic03'
  AND NON_UNIQUE = 0
ORDER BY TABLE_NAME, INDEX_NAME;


-- update status of registration
ALTER TABLE registrations
MODIFY COLUMN status
ENUM('REGISTERED', 'CANCELLED', 'COMPLETED')
NOT NULL;

SHOW COLUMNS FROM registrations LIKE 'status';

use topic03;
SELECT *
FROM users;

USE topic03;

INSERT INTO users (username, password_hash, is_active, role)
VALUES
('admin01', 'demo_hash_admin', TRUE, 'MANAGEMENT'),
('student01', 'demo_hash_01', TRUE, 'STUDENT'),
('student02', 'demo_hash_02', TRUE, 'STUDENT');

SELECT * FROM users;

-- ---------------------------------------------

INSERT INTO students (
    student_id,
    academic_year,
    major,
    student_code,
    full_name
)
VALUES
(2, 3, 'Information Technology', 'IT2024001', 'Nguyen Van An'),
(3, 3, 'Information Technology', 'IT2024002', 'Tran Thi Binh');

-- ---------------------------------------------

INSERT INTO management (user_id)
VALUES (1);

SELECT * FROM students;

SELECT * FROM management;

-- ---------------------------------------------

INSERT INTO courses (course_code, credits, course_name)
VALUES
('IT101', 3, 'Introduction to Programming'),
('IT201', 3, 'Data Structures and Algorithms'),
('IT301', 3, 'Advanced Programming');

SELECT * FROM courses;
-- ---------------------------------------------

INSERT INTO course_sections (
    max_capacity,
    semester,
    section_code,
    academic_year,
    status,
    course_id
)
VALUES
(40, 'HK1', 'IT101-01', 2026, 'OPEN', 1),
(35, 'HK1', 'IT201-01', 2026, 'OPEN', 2),
(30, 'HK1', 'IT301-01', 2026, 'CLOSED', 3);
SELECT * FROM course_sections;

-- ---------------------------------------------

INSERT INTO prerequisites (
    prerequisite_course_id,
    course_id
)
VALUES
(1, 2),
(2, 3);
SELECT * FROM prerequisites;

-- ---------------------------------------------

INSERT INTO registrations (
    status,
    section_id,
    student_id
)
VALUES
('REGISTERED', 1, 2),
('REGISTERED', 1, 3);
SELECT * FROM registrations;

-- --------------------------------------------------------------------------
USE topic03;

INSERT INTO courses (course_code, credits, course_name)
VALUES
('IT401', 3, 'Software Engineering'),
('IT402', 3, 'Database Systems'),
('IT403', 3, 'Web Development'),
('IT501', 3, 'Network Programming');
-- ------------------------------------------------------------------------------
USE topic03;

INSERT INTO course_sections (
    max_capacity,
    semester,
    section_code,
    academic_year,
    status,
    course_id
)
VALUES
(40, 'HK1', 'IT401-01', 2026, 'OPEN',
    (SELECT course_id FROM courses WHERE course_code = 'IT401')),

(40, 'HK1', 'IT402-01', 2026, 'OPEN',
    (SELECT course_id FROM courses WHERE course_code = 'IT402')),

(40, 'HK1', 'IT403-01', 2026, 'OPEN',
    (SELECT course_id FROM courses WHERE course_code = 'IT403')),

(40, 'HK1', 'IT501-01', 2026, 'OPEN',
    (SELECT course_id FROM courses WHERE course_code = 'IT501'));

SELECT * FROM course_sections;

USE topic03;

ALTER TABLE registrations
MODIFY COLUMN status
ENUM('REGISTERED', 'CANCELLED', 'COMPLETED')
NOT NULL DEFAULT 'REGISTERED';

SHOW COLUMNS FROM registrations LIKE 'status';

select * from courses;
select * from prerequisites;
select * from students;

select * from users;


