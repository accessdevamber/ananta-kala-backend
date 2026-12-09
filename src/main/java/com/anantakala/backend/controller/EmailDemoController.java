package com.anantakala.backend.controller;

import com.anantakala.backend.dto.SendEmailRequest;
import com.anantakala.backend.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/emails/demo")
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class EmailDemoController {

    private final EmailService emailService;

    @PostMapping("/send")
    public ResponseEntity<String> sendEmail(@Valid @RequestBody SendEmailRequest request) {

        log.info("Received email request for: {}", request.to());

        emailService.sendSimpleEmail(
                request.to(),
                request.subject(),
                request.body()
        );

        return ResponseEntity.ok(
                "Email submitted successfully"
        );
    }

    @PostMapping("/send-html")
    public ResponseEntity<String> sendHtmlEmail(@Valid @RequestBody SendEmailRequest request)
            throws MessagingException {

        log.info("Received HTML email request for: {}", request.to());

        emailService.sendHtmlEmail(
                request.to(),
                request.subject(),
                request.body()
        );

        return ResponseEntity.ok(
                "HTML email submitted successfully"
        );
    }

    @PostMapping("/send-attachment")
    public ResponseEntity<String> sendEmailWithAttachment(@Valid @RequestBody SendEmailRequest request)
            throws MessagingException {

        log.info("Received email with attachment request for: {}", request.to());

        emailService.sendEmailWithAttachment(
                request.to(),
                request.subject(),
                request.body()
        );

        return ResponseEntity.ok(
                "Email with attachment submitted successfully"
        );
    }
}