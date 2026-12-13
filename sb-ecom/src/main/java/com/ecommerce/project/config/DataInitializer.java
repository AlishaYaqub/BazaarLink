package com.ecommerce.project.config;

import com.ecommerce.project.service.SeedService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private SeedService seedService;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Override
    public void run(String... args) {
        if (seedEnabled) {
            seedService.seedIfEmpty();
        } else {
            seedService.ensureDatabaseConstraintsAndSequences();
        }
    }
}
