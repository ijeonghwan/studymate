-- MySQL 관리자 계정으로 실행. 아래 예시 비밀번호를 먼저 변경하세요.
-- 기존 DB와 이름이 겹치지 않는지 확인한 후 사용합니다.
CREATE DATABASE IF NOT EXISTS studymate CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'studymate'@'localhost' IDENTIFIED BY 'CHANGE_THIS_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES, INDEX ON studymate.* TO 'studymate'@'localhost';
-- 이미 존재하는 계정의 비밀번호는 위 CREATE USER IF NOT EXISTS로 바뀌지 않습니다.
-- 앱 시작 시 src/main/resources/schema.sql 및 data.sql이 적용됩니다.
