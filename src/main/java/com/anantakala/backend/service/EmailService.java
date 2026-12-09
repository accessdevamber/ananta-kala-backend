package com.anantakala.backend.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender javaMailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void sendSimpleEmail(
            String to,
            String subject,
            String body) {

        log.info("Sending email to: {}", to);

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);

        javaMailSender.send(message);

        log.info("Email submitted successfully to: {}", to);
    }

    public void sendHtmlEmail(
            String to,
            String subject,
            String htmlBody) throws MessagingException {

        log.info("Sending HTML email to: {}", to);

        MimeMessage message = javaMailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");

        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);

        javaMailSender.send(message);

        log.info("HTML email submitted successfully to: {}", to);
    }

    public void sendEmailWithAttachment(
            String to,
            String subject,
            String htmlBody) throws MessagingException {

        log.info("Sending email with attachment to: {}", to);

        MimeMessage message = javaMailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);

        ClassPathResource attachment = new ClassPathResource("email/attachments/sample-invoice.txt");

        helper.addAttachment("Ananta-Kala-Invoice.txt", attachment);

        javaMailSender.send(message);

        log.info("Email with attachment submitted successfully to: {}", to);
    }

}