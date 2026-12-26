package com.salessavvy.app.serviceImplementation;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Sends email through Brevo's HTTPS API instead of SMTP.
 *
 * Render's free tier blocks outbound SMTP (port 587), so the old
 * JavaMailSender + Gmail setup hung and failed once deployed.
 * An HTTPS call to Brevo is not affected by that block.
 */
@Service
public class BrevoEmailService {

    private static final Logger logger = LoggerFactory.getLogger(BrevoEmailService.class);

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    @Value("${brevo.api.key:}")
    private String brevoApiKey;

    @Value("${brevo.sender.email:}")
    private String senderEmail;

    @Value("${brevo.sender.name:SalesSavvy}")
    private String senderName;

    private final RestTemplate restTemplate;

    public BrevoEmailService() {

        // Fail fast instead of hanging for minutes if Brevo is unreachable
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);

        this.restTemplate = new RestTemplate(factory);
    }

    public void sendEmail(String toEmail, String subject, String textBody) {

        if (brevoApiKey == null || brevoApiKey.isBlank()
                || senderEmail == null || senderEmail.isBlank()) {

            logger.error("Brevo is not configured: set BREVO_API_KEY and BREVO_SENDER_EMAIL");
            throw new RuntimeException("Email service is not configured");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set("api-key", brevoApiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
                "sender", Map.of("name", senderName, "email", senderEmail),
                "to", List.of(Map.of("email", toEmail)),
                "subject", subject,
                "textContent", textBody
        );

        try {

            restTemplate.exchange(
                    BREVO_API_URL,
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    String.class);

            logger.info("Email sent via Brevo to {}", toEmail);

        } catch (RestClientException e) {

            // e.getMessage() includes Brevo's reason (e.g. sender not verified, bad key)
            logger.error("Brevo email failed for {}: {}", toEmail, e.getMessage());
            throw new RuntimeException("Failed to send email. Please try again.");
        }
    }
}
