package com.kyzx.examscopebackend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.kyzx.examscopebackend.mapper")
@SpringBootApplication
public class ExamScopeBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(ExamScopeBackendApplication.class, args);
	}

}
