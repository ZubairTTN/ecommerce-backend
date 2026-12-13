package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.entity.AccessToken;
import com.zubair.ecommerce.repository.AccessTokenRepository;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import com.zubair.ecommerce.dto.AddressDTO;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.LoginRequestDTO;
import com.zubair.ecommerce.dto.RegisterRequestDTO;
import com.zubair.ecommerce.dto.SellerRegisterRequestDTO;
import com.zubair.ecommerce.entity.ActivationToken;
import com.zubair.ecommerce.entity.Address;
import com.zubair.ecommerce.entity.Customer;
import com.zubair.ecommerce.entity.Role;
import com.zubair.ecommerce.entity.Seller;
import com.zubair.ecommerce.entity.User;
import com.zubair.ecommerce.enums.AddressType;
import com.zubair.ecommerce.enums.RoleEnums;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.exception.IncorrectPasswordException;
import com.zubair.ecommerce.service.MessageService;
import com.zubair.ecommerce.repository.ActivationTokenRepository;
import com.zubair.ecommerce.repository.AddressRepository;
import com.zubair.ecommerce.repository.CustomerRepository;
import com.zubair.ecommerce.repository.RoleRepository;
import com.zubair.ecommerce.repository.SellerRepository;
import com.zubair.ecommerce.repository.UserRepository;
import com.zubair.ecommerce.service.AuthService;
import com.zubair.ecommerce.service.EmailService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.zubair.ecommerce.dto.LoginResponseDTO;
import com.zubair.ecommerce.util.JwtUtil;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import com.zubair.ecommerce.entity.PasswordResetToken;
import com.zubair.ecommerce.repository.PasswordResetTokenRepository;
import java.time.temporal.ChronoUnit;
import com.zubair.ecommerce.entity.RefreshToken;
import com.zubair.ecommerce.repository.RefreshTokenRepository;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.BadCredentialsException;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import com.zubair.ecommerce.dto.ResetPasswordRequestDTO;
import com.zubair.ecommerce.dto.ChangePasswordRequestDTO;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final MessageService messageService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final SellerRepository sellerRepository;
    private final AddressRepository addressRepository;
    private final ActivationTokenRepository activationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;
    private final JwtUtil jwtUtil;
    private final AccessTokenRepository accessTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private static final int MAX_FAILED_ATTEMPTS = 3;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    @Value("${app.password-reset.validity-minutes}")
    private long passwordResetValidityMinutes;

    @Value("${app.activation-token.validity-hours}")
    private long activationTokenValidityHours;

    @Override
    @Transactional
    public ApiResponseDTO register(RegisterRequestDTO request) {
        log.debug("Customer registration requested");

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            log.warn("Customer registration rejected: reason=password-confirmation-mismatch");
            throw new ApiException(messageService.get("auth.passwords-mismatch"), 400);
        }

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Customer registration rejected: reason=email-already-registered");
            throw new ApiException(messageService.get("auth.email-exists"), 409);
        }

        Role customerRole = roleRepository
                .findByAuthority(RoleEnums.ROLE_CUSTOMER)
                .orElseThrow(() ->
                        new IllegalStateException("Customer role is missing"));

        User user = new User();
        user.setEmail(email);
        user.setFirstName(request.getFirstName());
        user.setMiddleName(request.getMiddleName());
        user.setLastName(request.getLastName());
        user.setHashedPassword(
                passwordEncoder.encode(request.getPassword())
        );
        user.setActive(false);
        user.setPasswordUpdateDate(LocalDateTime.now());
        user.setRole(customerRole);

        userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setContact(request.getPhoneNumber());

        customerRepository.save(customer);

        createActivationToken(user);

        log.info(
                "Customer registration prepared: userId={}, customerId={}, activationRequired=true",
                user.getId(),
                customer.getId()
        );

        return new ApiResponseDTO(
                messageService.get("auth.customer-registered"),
                201
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO registerSeller(SellerRegisterRequestDTO request) {
        log.debug("Seller registration requested");

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            log.warn("Seller registration rejected: reason=password-confirmation-mismatch");
            throw new ApiException(messageService.get("auth.passwords-mismatch"), 400);
        }

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String gst = request.getGst()
                .trim()
                .toUpperCase(Locale.ROOT);

        String companyName = request.getCompanyName().trim();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Seller registration rejected: reason=email-already-registered");
            throw new ApiException(messageService.get("auth.email-exists"), 409);
        }

        if (sellerRepository.existsByGstIgnoreCase(gst)) {
            log.warn("Seller registration rejected: reason=gst-already-registered");
            throw new ApiException(messageService.get("auth.seller-gst-exists"), 409);
        }

        if (sellerRepository.existsByCompanyNameIgnoreCase(companyName)) {
            log.warn("Seller registration rejected: reason=company-name-already-registered");
            throw new ApiException(
                    messageService.get("auth.seller-company-exists"),
                    409
            );
        }

        AddressDTO addressRequest = request.getAddress();

        if (addressRequest.getLabel() != AddressType.OFFICE) {
            log.warn("Seller registration rejected: reason=office-address-required");
            throw new ApiException(
                    messageService.get("auth.seller-office-required"),
                    400
            );
        }

        Role sellerRole = roleRepository
                .findByAuthority(RoleEnums.ROLE_SELLER)
                .orElseThrow(() ->
                        new IllegalStateException("Seller role is missing"));

        User user = new User();
        user.setEmail(email);
        user.setFirstName(request.getFirstName());
        user.setMiddleName(request.getMiddleName());
        user.setLastName(request.getLastName());
        user.setHashedPassword(
                passwordEncoder.encode(request.getPassword())
        );
        user.setActive(false);
        user.setPasswordUpdateDate(LocalDateTime.now());
        user.setRole(sellerRole);

        userRepository.save(user);

        Seller seller = new Seller();
        seller.setUser(user);
        seller.setGst(gst);
        seller.setCompanyName(companyName);
        seller.setCompanyContact(request.getCompanyContact());
        seller.setApproved(false);

        sellerRepository.save(seller);

        Address address = new Address();
        address.setUser(user);
        address.setAddressLine(addressRequest.getAddressLine());
        address.setCity(addressRequest.getCity());
        address.setState(addressRequest.getState());
        address.setCountry(addressRequest.getCountry());
        address.setZipCode(addressRequest.getZipCode());
        address.setLabel(addressRequest.getLabel());

        addressRepository.save(address);

        emailService.sendSellerRegistrationEmail(user.getEmail());

        log.info(
                "Seller registration prepared: userId={}, sellerId={}, adminApprovalRequired=true",
                user.getId(),
                seller.getId()
        );

        return new ApiResponseDTO(
                messageService.get("auth.seller-registered"),
                201
        );
    }

    @Override
    @Transactional(dontRollbackOn = BadCredentialsException.class)
    public LoginResponseDTO login(LoginRequestDTO request) {
        log.debug("Login requested");

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> {
                    log.warn("Login rejected: reason=user-not-found");
                    return new BadCredentialsException("Authentication failed");
                });

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException exception) {
            if (user.getRole().getAuthority() != RoleEnums.ROLE_ADMIN) {
                int currentCount = user.getInvalidAttemptCount() == null
                        ? 0
                        : user.getInvalidAttemptCount();

                int newCount = currentCount + 1;
                user.setInvalidAttemptCount(newCount);

                log.warn(
                        "Password authentication failed: userId={}, failedAttempts={}",
                        user.getId(),
                        newCount
                );

                if (newCount >= MAX_FAILED_ATTEMPTS) {
                    user.setLocked(true);

                    log.warn(
                            "Account locked after failed authentication attempts: userId={}",
                            user.getId()
                    );

                    emailService.sendAccountLockedEmail(user.getEmail());
                }
            } else {
                log.warn(
                        "Password authentication failed: userId={}, role=ROLE_ADMIN",
                        user.getId()
                );
            }

            throw new IncorrectPasswordException();
        } catch (AuthenticationException exception) {
            log.warn(
                    "Authentication rejected: userId={}, reason={}",
                    user.getId(),
                    exception.getClass().getSimpleName()
            );
            throw exception;
        }

        user.setInvalidAttemptCount(0);

        log.info(
                "Password authentication succeeded: userId={}, role={}",
                user.getId(),
                user.getRole().getAuthority()
        );

        return issueTokens(user);
    }

    @Override
    @Transactional
    public ApiResponseDTO logout(
            UUID userId,
            String accessToken,
            String refreshToken) {

        Claims accessClaims;
        Claims refreshClaims;

        try {
            accessClaims = jwtUtil.parseAccessToken(accessToken);
            refreshClaims = jwtUtil.parseRefreshToken(refreshToken);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new ApiException(messageService.get("auth.token-invalid"), 401);
        }

        String refreshTokenId = refreshClaims.getId();

        if (refreshTokenId == null || refreshTokenId.isBlank()) {
            throw new ApiException(messageService.get("auth.refresh-invalid"), 401);
        }

        RefreshToken storedToken = refreshTokenRepository
                .findByTokenId(refreshTokenId)
                .orElseThrow(() ->
                        new ApiException(messageService.get("auth.refresh-unrecognized"), 401));

        if (storedToken.isRevoked()
                || !storedToken.getExpiresAt().isAfter(Instant.now())) {
            throw new ApiException(messageService.get("auth.refresh-expired"), 401);
        }

        if (!storedToken.getUser().getId().equals(userId)
                || !userId.toString().equals(
                refreshClaims.get("userId", String.class))
                || !userId.toString().equals(
                accessClaims.get("userId", String.class))
                || !storedToken.getAccessTokenJti().equals(accessClaims.getId())) {
            throw new ApiException(messageService.get("auth.session-mismatch"), 401);
        }

        storedToken.setRevoked(true);

        accessTokenRepository.deleteByJtiAndUser_Id(
                accessClaims.getId(),
                userId
        );

        return new ApiResponseDTO(messageService.get("auth.logged-out"), 200);
    }

    @Override
    @Transactional(dontRollbackOn = ApiException.class)
    public ApiResponseDTO resetPassword(ResetPasswordRequestDTO request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ApiException("Passwords do not match", 400);
        }

        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByToken(request.getToken())
                .orElseThrow(() ->
                        new ApiException("Password reset token is invalid", 400));

        if (!resetToken.getExpiresAt().isAfter(Instant.now())) {
            passwordResetTokenRepository.delete(resetToken);

            throw new ApiException("Password reset token has expired", 400);
        }

        User user = resetToken.getUser();

        if (user.isDeleted()) {
            throw new ApiException("Account not found", 404);
        }

        if (!user.isActive()) {
            throw new ApiException("Account must be activated first", 400);
        }

        user.setHashedPassword(
                passwordEncoder.encode(request.getPassword())
        );
        user.setPasswordUpdateDate(LocalDateTime.now());

        refreshTokenRepository.deleteByUser_Id(user.getId());
        accessTokenRepository.deleteByUser_Id(user.getId());
        passwordResetTokenRepository.delete(resetToken);

        emailService.sendPasswordChangedEmail(user.getEmail());

        return new ApiResponseDTO("Password reset successfully", 200);
    }

    /* Access and Refresh Token */
    private LoginResponseDTO issueTokens(User user) {
        String role = user.getRole().getAuthority().name();

        String accessToken = jwtUtil.generateAccessToken(
                user.getId(),
                user.getEmail(),
                role
        );

        Claims accessClaims = jwtUtil.parseAccessToken(accessToken);

        AccessToken accessRecord = new AccessToken();
        accessRecord.setJti(accessClaims.getId());
        accessRecord.setUser(user);
        accessRecord.setCreatedAt(Instant.now());
        accessRecord.setExpiresAt(accessClaims.getExpiration().toInstant());

        accessTokenRepository.save(accessRecord);

        String refreshToken = jwtUtil.generateRefreshToken(
                user.getId(),
                user.getEmail()
        );

        Claims refreshClaims = jwtUtil.parseRefreshToken(refreshToken);

        RefreshToken refreshRecord = new RefreshToken();
        refreshRecord.setTokenId(refreshClaims.getId());
        refreshRecord.setAccessTokenJti(accessClaims.getId());
        refreshRecord.setUser(user);
        refreshRecord.setCreatedAt(Instant.now());
        refreshRecord.setExpiresAt(refreshClaims.getExpiration().toInstant());

        refreshTokenRepository.save(refreshRecord);

        return new LoginResponseDTO(
                accessToken,
                refreshToken,
                "Bearer",
                user.getEmail(),
                role
        );
    }

    @Override
    @Transactional(dontRollbackOn = ApiException.class)
    public ApiResponseDTO activateAccount(String token) {
        ActivationToken activationToken = activationTokenRepository
                .findByToken(token)
                .orElseThrow(() ->
                        new ApiException("Activation token is invalid", 400));

        User user = activationToken.getUser();

        if (user.isDeleted()) {
            throw new ApiException("Account not found", 404);
        }

        if (user.getRole().getAuthority() != RoleEnums.ROLE_CUSTOMER) {
            throw new ApiException(
                    "Email activation is available for customer accounts",
                    400
            );
        }

        if (user.isActive()) {
            throw new ApiException("Account is already active", 400);
        }

        if (!activationToken.getExpiryDate().isAfter(LocalDateTime.now())) {
            activationTokenRepository.delete(activationToken);
            createActivationToken(user);

            throw new ApiException(
                    "Activation token expired. A new token has been emailed.",
                    400
            );
        }

        user.setActive(true);
        activationTokenRepository.delete(activationToken);

        emailService.sendAccountActivationEmail(user.getEmail());

        return new ApiResponseDTO(
                "Account activated successfully",
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO resendActivationLink(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() ->
                        new ApiException("Account not found", 404));

        if (user.isDeleted()) {
            throw new ApiException("Account not found", 404);
        }

        if (user.isActive()) {
            throw new ApiException("Account is already active", 400);
        }

        if (user.getRole().getAuthority() != RoleEnums.ROLE_CUSTOMER
                || customerRepository.findByUserId(user.getId()).isEmpty()) {
            throw new ApiException(
                    "Email activation is available for customer accounts",
                    400
            );
        }

        activationTokenRepository.deleteByUser(user);
        createActivationToken(user);

        return new ApiResponseDTO(
                "A new activation token has been emailed.",
                200
        );
    }

    private void createActivationToken(User user) {
        ActivationToken activationToken = new ActivationToken();
        activationToken.setToken(UUID.randomUUID().toString());
        activationToken.setUser(user);
        activationToken.setExpiryDate(
                LocalDateTime.now().plusHours(activationTokenValidityHours)
        );

        activationTokenRepository.save(activationToken);

        emailService.sendActivationEmail(
                user.getEmail(),
                activationToken.getToken()
        );
    }

    @Override
    @Transactional
    public LoginResponseDTO refresh(String refreshToken) {
        Claims claims;

        try {
            claims = jwtUtil.parseRefreshToken(refreshToken);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new ApiException("Invalid or expired refresh token", 401);
        }

        String tokenId = claims.getId();

        if (tokenId == null || tokenId.isBlank()) {
            throw new ApiException("Invalid refresh token", 401);
        }

        RefreshToken storedToken = refreshTokenRepository
                .findByTokenId(tokenId)
                .orElseThrow(() ->
                        new ApiException("Refresh token is not recognized", 401));

        if (storedToken.isRevoked()
                || !storedToken.getExpiresAt().isAfter(Instant.now())) {
            throw new ApiException("Refresh token is revoked or expired", 401);
        }

        User user = storedToken.getUser();

        if (!user.getId().toString().equals(claims.get("userId", String.class))
                || !user.getEmail().equals(claims.getSubject())) {
            throw new ApiException("Refresh token identity mismatch", 401);
        }

        if (!user.isActive()
                || user.isDeleted()
                || user.isLocked()
                || user.isExpired()) {
            throw new ApiException("Account cannot refresh tokens", 401);
        }

        storedToken.setRevoked(true);

        accessTokenRepository.deleteByJtiAndUser_Id(
                storedToken.getAccessTokenJti(),
                user.getId()
        );

        return issueTokens(user);
    }

    @Override
    @Transactional
    public ApiResponseDTO requestPasswordReset(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() ->
                        new ApiException("Account not found", 404));

        if (user.isDeleted()) {
            throw new ApiException("Account not found", 404);
        }

        if (!user.isActive()) {
            throw new ApiException("Account must be activated first", 400);
        }

        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByUser_Id(user.getId())
                .orElseGet(PasswordResetToken::new); /* Constructor Method Reference */

        resetToken.setUser(user);
        resetToken.setToken(UUID.randomUUID().toString());
        resetToken.setExpiresAt(
                Instant.now().plus(
                        passwordResetValidityMinutes,
                        ChronoUnit.MINUTES
                )
        );

        passwordResetTokenRepository.save(resetToken);

        emailService.sendPasswordResetEmail(
                user.getEmail(),
                resetToken.getToken()
        );

        return new ApiResponseDTO("Password reset instructions emailed.", 200);
    }

    @Override
    @Transactional
    public ApiResponseDTO changePassword(
            UUID userId,
            ChangePasswordRequestDTO request
    ) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new ApiException("Passwords do not match", 400);
        }

        User user = userRepository.findById(userId)
                .filter(account -> !account.isDeleted())
                .orElseThrow(() ->
                        new ApiException("Account not found", 404));

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getHashedPassword()
        )) {
            throw new ApiException("Current password is incorrect", 400);
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getHashedPassword()
        )) {
            throw new ApiException(
                    "New password must be different from the current password",
                    400
            );
        }

        user.setHashedPassword(
                passwordEncoder.encode(request.getNewPassword())
        );
        user.setPasswordUpdateDate(LocalDateTime.now());

        refreshTokenRepository.deleteByUser_Id(userId);
        accessTokenRepository.deleteByUser_Id(userId);

        passwordResetTokenRepository.findByUser_Id(userId)
                .ifPresent(passwordResetTokenRepository::delete);

        emailService.sendPasswordChangedEmail(user.getEmail());

        return new ApiResponseDTO(
                "Password changed successfully. Please log in again.",
                200
        );
    }
}