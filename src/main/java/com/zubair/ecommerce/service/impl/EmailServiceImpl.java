package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import com.zubair.ecommerce.dto.PendingOrderReminderDTO;

import java.util.List;

@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final String from;
    private final long activationTokenValidityHours;

    @Value("${app.password-reset.validity-minutes}")
    private long passwordResetValidityMinutes;

    @Value("${app.admin.email}")
    private String adminEmail;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String from,
            @Value("${app.activation-token.validity-hours}")
            long activationTokenValidityHours)
    {
        this.mailSender = mailSender;
        this.from = from;
        this.activationTokenValidityHours = activationTokenValidityHours;
    }

    @Override
    @Async
    public void sendActivationEmail(String toEmail, String token)
    {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("Activate your ecommerce account");
        message.setText(
                "Thank you for registering.\n\n"
                        + "Your activation token is:\n"
                        + token
                        + "\n\nThis token expires in "
                        + activationTokenValidityHours
                        + " hours."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendAccountActivationEmail(String toEmail) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("Your ecommerce account is active");
        message.setText(
                "Your account has been activated successfully."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendSellerRegistrationEmail(String toEmail) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("Seller registration received");
        message.setText(
                "Your seller registration was received.\n\n"
                        + "Your account is awaiting admin approval."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendAccountLockedEmail(String toEmail) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("Your ecommerce account has been locked");
        message.setText(
                "Your account has been locked after three incorrect "
                        + "password attempts. Please contact support."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendPasswordResetEmail(String toEmail, String token) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("Reset your ecommerce password");
        message.setText(
                "A password reset was requested for your account.\n\n"
                        + "Your reset token is:\n"
                        + token
                        + "\n\nThis token expires in "
                        + passwordResetValidityMinutes
                        + " minutes.\n\n"
                        + "If you did not request this, you can ignore this email."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendPasswordChangedEmail(String toEmail) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("Your ecommerce password was changed");
        message.setText(
                "Your account password has been changed successfully.\n\n"
                        + "If you did not make this change, contact support."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendAccountDeactivationEmail(String toEmail) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("Your ecommerce account has been deactivated");
        message.setText(
                "An administrator has deactivated your account.\n\n"
                        + "Please contact support if you need assistance."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendProductCreatedEmail(
            java.util.UUID productId,
            String name,
            String brand,
            String sellerEmail
    ) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(adminEmail);
        message.setSubject("New product awaiting activation");

        message.setText(
                "A seller has created a product.\n\n"
                        + "Product ID: " + productId + "\n"
                        + "Name: " + name + "\n"
                        + "Brand: " + brand + "\n"
                        + "Seller: " + sellerEmail + "\n\n"
                        + "Please review and activate the product."
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendProductStatusChangedEmail(
            String sellerEmail,
            java.util.UUID productId,
            String productName,
            boolean active
    ) {
        String status = active ? "activated" : "deactivated";

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(sellerEmail);
        message.setSubject("Your product has been " + status);

        message.setText(
                "An administrator has " + status + " your product.\n\n"
                        + "Product ID: " + productId + "\n"
                        + "Product name: " + productName
        );

        mailSender.send(message);
    }

    @Override
    @Async
    public void sendPendingOrderReminder(
            String sellerEmail,
            List<PendingOrderReminderDTO> items
    ) {
        if (items.isEmpty()) {
            return;
        }

        StringBuilder body = new StringBuilder();

        body.append("You have ")
                .append(items.size())
                .append(" order item(s) awaiting confirmation or rejection.")
                .append("\n\n");

        for (PendingOrderReminderDTO item : items) {
            body.append("Order ID: ")
                    .append(item.getOrderId())
                    .append("\n");

            body.append("Order item ID: ")
                    .append(item.getOrderItemId())
                    .append("\n");

            body.append("Product: ")
                    .append(item.getProductName())
                    .append("\n");

            body.append("Quantity: ")
                    .append(item.getQuantity())
                    .append("\n\n");
        }

        body.append("Please review these items in your seller account.");

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(sellerEmail);
        message.setSubject("Reminder: orders awaiting your response");
        message.setText(body.toString());

        try {
            mailSender.send(message);

            log.info(
                    "Pending-order reminder submitted to mail server: sellerId={}, itemCount={}",
                    items.getFirst().getSellerId(),
                    items.size()
            );
        } catch (MailException exception) {
            log.error(
                    "Pending-order reminder failed: sellerId={}, itemCount={}",
                    items.getFirst().getSellerId(),
                    items.size(),
                    exception
            );
        }
    }


}