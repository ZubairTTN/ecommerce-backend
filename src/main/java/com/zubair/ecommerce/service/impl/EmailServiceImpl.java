package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.service.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final String from;
    private final long activationTokenValidityHours;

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


}