package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.PendingOrderReminderDTO;

import java.util.List;

public interface EmailService {

    void sendActivationEmail(String toEmail, String token);
    void sendAccountActivationEmail(String toEmail);
    void sendSellerRegistrationEmail(String toEmail);
    void sendAccountLockedEmail(String toEmail);
    void sendPasswordResetEmail(String toEmail, String token);
    void sendPasswordChangedEmail(String toEmail);
    void sendAccountDeactivationEmail(String toEmail);

    void sendProductCreatedEmail(
            java.util.UUID productId,
            String name,
            String brand,
            String sellerEmail
    );

    void sendProductStatusChangedEmail(
            String sellerEmail,
            java.util.UUID productId,
            String productName,
            boolean active
    );

    void sendPendingOrderReminder(
            String sellerEmail,
            List<PendingOrderReminderDTO> items
    );
}
