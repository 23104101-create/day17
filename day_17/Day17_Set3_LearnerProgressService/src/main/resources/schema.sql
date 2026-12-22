CREATE DATABASE IF NOT EXISTS learner_db;
USE learner_db;

CREATE TABLE IF NOT EXISTS learners (
    learner_id INT PRIMARY KEY AUTO_INCREMENT,
    learner_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    course_name VARCHAR(100) NOT NULL,
    progress_percent DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_progress CHECK (progress_percent BETWEEN 0 AND 100)
);

CREATE OR REPLACE VIEW vw_learner_progress AS
SELECT learner_id, learner_name, email, course_name, progress_percent, updated_at
FROM learners;

-- Sample data (run once; duplicate emails are ignored)
INSERT IGNORE INTO learners (learner_name,email,course_name,progress_percent) VALUES
('Arun','arun@example.com','Java',20),('Bala','bala@example.com','Java',35),
('Charan','charan@example.com','SQL',50),('Divya','divya@example.com','Python',65);
