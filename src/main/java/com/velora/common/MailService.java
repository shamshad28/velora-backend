package com.velora.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends real emails via SMTP when spring.mail.host is configured; otherwise logs to console for local dev.
 */
@Service
@Slf4j
public class MailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;
    private final String fromAddress;

    public MailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${velora.mail.from:no-reply@velora.local}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
    }

    public void sendInvitation(String toEmail, String agencyName, String inviteLink) {
        sendInvitation(toEmail, agencyName, inviteLink, null);
    }

    public void sendInvitation(String toEmail, String agencyName, String inviteLink, String loginLink) {
        String subject = agencyName + " invited you to a project on Velora";
        String signInLine = loginLink != null && !loginLink.isBlank()
                ? "\nSign in later at:\n" + loginLink + "\n"
                : "";
        String body = "Hello,\n\n" + agencyName + " invited you to collaborate on a project.\n"
                + "Accept your invitation here (valid for 7 days):\n" + inviteLink + "\n" + signInLine;
        String loginSuffix = loginLink != null && !loginLink.isBlank() ? " | Login here: " + loginLink : "";
        sendOrLog(toEmail, subject, body, "[MAIL] To: " + toEmail + " | " + agencyName
                + " invited you to a project | Accept here: " + inviteLink + loginSuffix);
    }

    public void sendPasswordReset(String toEmail, String agencyName, String resetLink) {
        String subject = "Reset your " + agencyName + " Velora password";
        String body = "Hello,\n\nReset your password using the link below (valid for 1 hour):\n"
                + resetLink + "\n\nIf you did not request this, you can safely ignore this email.\n";
        sendOrLog(toEmail, subject, body, "[MAIL] To: " + toEmail + " | Password reset for "
                + agencyName + " | Reset here: " + resetLink);
    }

    public void sendProjectUpdate(String toEmail, String subject, String body) {
        sendOrLog(toEmail, subject, body, "[MAIL] To: " + toEmail + " | " + subject + " | " + body);
    }

    private void sendOrLog(String toEmail, String subject, String body, String logFallback) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (mailHost == null || mailHost.isBlank() || sender == null) {
            log.info("{}", logFallback);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromAddress);
            msg.setTo(toEmail);
            msg.setSubject(subject);
            msg.setText(body);
            sender.send(msg);
        } catch (MailException e) {
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
        }
    }
}
