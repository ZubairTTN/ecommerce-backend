package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.ProductReviewRequestDTO;
import com.zubair.ecommerce.entity.Customer;
import com.zubair.ecommerce.entity.Product;
import com.zubair.ecommerce.entity.ProductReview;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.CustomerRepository;
import com.zubair.ecommerce.repository.ProductRepository;
import com.zubair.ecommerce.repository.ProductReviewRepository;
import com.zubair.ecommerce.service.MessageService;
import com.zubair.ecommerce.service.ProductReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zubair.ecommerce.dto.ProductReviewResponseDTO;
import com.zubair.ecommerce.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductReviewServiceImpl
        implements ProductReviewService {

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ProductReviewRepository productReviewRepository;
    private final MessageService messageService;

    @Override
    @Transactional
    public ApiResponseDTO addReview(
            UUID userId,
            UUID productId,
            ProductReviewRequestDTO request
    ) {
        Customer customer = customerRepository
                .findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get(
                                        "cart.customer-unavailable"
                                ),
                                403
                        ));

        Product product = productRepository
                .findByIdAndIsDeletedFalseAndIsActiveTrue(productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        boolean alreadyReviewed = productReviewRepository
                .existsByCustomer_IdAndProduct_Id(
                        customer.getId(),
                        product.getId()
                );

        if (alreadyReviewed) {
            throw new ApiException(
                    messageService.get("review.already-exists"),
                    409
            );
        }

        ProductReview review = new ProductReview();

        review.setCustomer(customer);
        review.setProduct(product);
        review.setReview(request.getReview().strip());
        review.setRating(request.getRating());

        productReviewRepository.saveAndFlush(review);

        log.debug(
                "Product review creation prepared: "
                        + "userId={}, productId={}, reviewId={}, rating={}",
                userId,
                productId,
                review.getId(),
                review.getRating()
        );

        return new ApiResponseDTO(
                messageService.get("review.created"),
                201
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductReviewResponseDTO> getReviews(
            UUID productId,
            int pageNumber,
            int pageSize
    ) {
        if (pageNumber < 0 || pageSize < 1 || pageSize > 100) {
            throw new ApiException(
                    messageService.get("review.pagination-invalid"),
                    400
            );
        }

        productRepository
                .findByIdAndIsDeletedFalseAndIsActiveTrue(productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        PageRequest pageable = PageRequest.of(
                pageNumber,
                pageSize,
                Sort.by("id").ascending()
        );

        Page<ProductReview> reviews = productReviewRepository
                .findByProduct_Id(productId, pageable);

        log.debug(
                "Product reviews loaded: productId={}, pageNumber={}, "
                        + "pageSize={}, returned={}, total={}",
                productId,
                pageNumber,
                pageSize,
                reviews.getNumberOfElements(),
                reviews.getTotalElements()
        );

        return reviews.map(review -> {

            User user = review.getCustomer().getUser();

            String customerName = Stream.of(
                            user.getFirstName(),
                            user.getMiddleName(),
                            user.getLastName()
                    )
                    .filter(name -> name != null && !name.isBlank())
                    .collect(Collectors.joining(" "));

            return new ProductReviewResponseDTO(
                    review.getId(),
                    customerName,
                    review.getReview(),
                    review.getRating()
            );
        });
    }
}