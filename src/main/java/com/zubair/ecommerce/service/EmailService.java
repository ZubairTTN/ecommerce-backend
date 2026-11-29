package com.zubair.ecommerce.service;

public interface EmailService {

    void sendActivationEmail(String toEmail, String token);
    void sendAccountActivationEmail(String toEmail);
    void sendSellerRegistrationEmail(String toEmail);
}
