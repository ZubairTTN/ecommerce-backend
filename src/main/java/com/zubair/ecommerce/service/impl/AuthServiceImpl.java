package com.zubair.ecommerce.service.impl;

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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.zubair.ecommerce.dto.LoginResponseDTO;
import com.zubair.ecommerce.util.JwtUtil;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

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

    @Value("${app.activation-token.validity-hours}")
    private long activationTokenValidityHours;

    @Override
    @Transactional
    public ApiResponseDTO register(RegisterRequestDTO request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ApiException("Passwords do not match", 400);
        }

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException("Email is already registered", 409);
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

        return new ApiResponseDTO(
                "Customer account created. Activation is required.",
                201
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO registerSeller(SellerRegisterRequestDTO request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ApiException("Passwords do not match", 400);
        }

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String gst = request.getGst()
                .trim()
                .toUpperCase(Locale.ROOT);

        String companyName = request.getCompanyName().trim();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException("Email is already registered", 409);
        }

        if (sellerRepository.existsByGstIgnoreCase(gst)) {
            throw new ApiException("GST number is already registered", 409);
        }

        if (sellerRepository.existsByCompanyNameIgnoreCase(companyName)) {
            throw new ApiException(
                    "Company name is already registered",
                    409
            );
        }

        AddressDTO addressRequest = request.getAddress();

        if (addressRequest.getLabel() != AddressType.OFFICE) {
            throw new ApiException(
                    "Seller address must use OFFICE label",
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

        return new ApiResponseDTO(
                "Seller registered successfully. Admin approval is required.",
                201
        );
    }

    @Override
    public LoginResponseDTO login(LoginRequestDTO request) {
        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                email,
                                request.getPassword()
                        )
                );

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        String role = userDetails.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        String accessToken = jwtUtil.generateAccessToken(
                userDetails.getUserId(),
                userDetails.getUsername(),
                role
        );

        return new LoginResponseDTO(
                accessToken,
                "Bearer",
                userDetails.getUsername(),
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
}