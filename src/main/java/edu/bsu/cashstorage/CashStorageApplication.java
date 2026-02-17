package edu.bsu.cashstorage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class CashStorageApplication {

    public static void main(String[] args) {
        SpringApplication.run(CashStorageApplication.class, args);
    }

}
