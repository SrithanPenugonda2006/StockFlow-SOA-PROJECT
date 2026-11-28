package com.omnistock.auth_service;

import com.omnistock.auth_service.service.EmailService;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.mail.host=${SPRING_MAIL_HOST:smtp.gmail.com}",
    "spring.mail.port=${SPRING_MAIL_PORT:587}",
    "spring.mail.username=${SPRING_MAIL_USERNAME:}",
    "spring.mail.password=${SPRING_MAIL_PASSWORD:}",
    "spring.mail.properties.mail.smtp.auth=true",
    "spring.mail.properties.mail.smtp.starttls.enable=true",
    "spring.mail.properties.mail.smtp.starttls.required=true",
    "spring.mail.properties.mail.smtp.ssl.trust=smtp.gmail.com"
})
@Disabled("Diagnostic SMTP test for live Gmail SMTP connection; set SPRING_MAIL_USERNAME and SPRING_MAIL_PASSWORD to run")
class SmtpMailTest {

    @Autowired
    private EmailService emailService;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Test
    void testSendDiagnosticEmail() {
        Assumptions.assumeTrue(
            mailUsername != null && !mailUsername.isBlank()
                && mailPassword != null && !mailPassword.isBlank(),
            "Skipping diagnostic SMTP test: SPRING_MAIL_USERNAME and SPRING_MAIL_PASSWORD environment variables are not set."
        );

        System.out.println("Running SMTP Diagnostic Test...");
        boolean result = emailService.sendTestEmail(mailUsername);
        System.out.println("sendTestEmail result: " + result);
        assertThat(result).isTrue();
    }
}
