INSERT INTO subjects (id, name, description) SELECT 1, 'Java', '문법, 객체지향, 컬렉션' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 1);
INSERT INTO subjects (id, name, description) SELECT 2, 'Spring', 'Spring Boot, MVC, REST API' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 2);
INSERT INTO subjects (id, name, description) SELECT 3, '알고리즘', '자료구조와 문제 풀이' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 3);
INSERT INTO subjects (id, name, description) SELECT 4, '데이터베이스', 'SQL, 정규화, 인덱스' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 4);
INSERT INTO subjects (id, name, description) SELECT 5, '웹 프론트엔드', 'HTML, CSS, JavaScript' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 5);
INSERT INTO subjects (id, name, description) SELECT 6, 'CS', '운영체제, 네트워크, 컴퓨터 구조' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 6);
INSERT INTO subjects (id, name, description) SELECT 7, '영어', '독해, 회화, 자격시험' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 7);
INSERT INTO subjects (id, name, description) SELECT 8, '기타', '자유 학습' WHERE NOT EXISTS (SELECT 1 FROM subjects WHERE id = 8);
