package com.manji.universityassets;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.manji.universityassets.mapper")
public class UniversityAssetsApplication {

    public static void main(String[] args) {
        SpringApplication.run(UniversityAssetsApplication.class, args);
    }

}
