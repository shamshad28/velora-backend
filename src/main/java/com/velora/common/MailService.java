package com.velora.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Week 1 placeholder: logs the email instead of sending it.
 * In Week 7 replace the body with JavaMailSender (or a provider API) and keep the method signatures.
 */
@Service
@Slf4j
public class MailService {

    public void sendInvitation(String toEmail, String agencyName, String inviteLink) {
        log.info("[MAIL] To: {} | {} invited you to a project | Accept here: {}", toEmail, agencyName, inviteLink);
    }
}
