package com.example.mandi;

import com.example.mandi.config.AppConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/**
 * Mandi Vani — AI-Powered Mandi Price Voice Assistant for Farmers.
 *
 * Production-ready Spring Boot application providing:
 *  - Single and multi-crop mandi price lookup (Agmarknet / data.gov.in)
 *  - AI-powered intent extraction and crop advisory
 *  - Price history and trend analysis
 *  - Professional multi-language UI (English, Hindi, Marathi)
 *
 * @author Mandi Vani Team
 */
@SpringBootApplication
@Import(AppConfig.class)
public class MandiApplication {

    public static void main(String[] args) {
        SpringApplication.run(MandiApplication.class, args);
    }
}
