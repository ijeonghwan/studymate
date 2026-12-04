package com.ssafy.studymate;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;
@SpringBootApplication
@MapperScan("com.ssafy.studymate.mapper")
public class StudyMateApplication {
    public static void main(String[] args) { SpringApplication.run(StudyMateApplication.class, args); }
}
