package com.softstar.jaspercard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class JasperCardApplication {

    public static void main(String[] args) {
        SpringApplication.run(JasperCardApplication.class, args);
    }
}
