package com.msedcl.nesl;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class NeslEBgIntegrationApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(NeslEBgIntegrationApplication.class, args);
        
        System.out.println("=== APPLICATION STARTED ===");
        System.out.println("Total beans: " + context.getBeanDefinitionCount());
        
        if (context.containsBean("neslRestTemplate")) {
            System.out.println("✓ neslRestTemplate bean found");
        } else {
            System.out.println("✗ neslRestTemplate bean NOT found");
        }
        
        if (context.containsBean("neSLHandshakeController")) {
            System.out.println("✓ NeSLHandshakeController bean found");
        } else {
            System.out.println("✗ NeSLHandshakeController bean NOT found");
        }
    }
}