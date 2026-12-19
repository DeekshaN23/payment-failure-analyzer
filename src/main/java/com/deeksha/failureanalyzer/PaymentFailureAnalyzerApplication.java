package com.deeksha.failureanalyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PaymentFailureAnalyzerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentFailureAnalyzerApplication.class, args);
    }
}
