package com.loanorigination.bff;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = "com.loanorigination.bff")
public class LoanOrchestrationBFFApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanOrchestrationBFFApplication.class, args);
    }
}
