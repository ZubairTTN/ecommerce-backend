package com.zubair.ecommerce.scheduler;

import com.zubair.ecommerce.dto.PendingOrderReminderDTO;
import com.zubair.ecommerce.enums.OrderStatusType;
import com.zubair.ecommerce.repository.OrderProductRepository;
import com.zubair.ecommerce.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.order-reminder",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class PendingOrderReminderScheduler {

    private final OrderProductRepository orderProductRepository;
    private final EmailService emailService;

    @Scheduled(
            cron = "${app.order-reminder.cron}",
            zone = "${app.order-reminder.timezone}"
    )
    public void remindSellers() {
        log.info("Pending-order reminder scan started");

        List<PendingOrderReminderDTO> pendingItems =
                orderProductRepository.findItemsForSellerReminder(
                        OrderStatusType.ORDER_PLACED
                );

        if (pendingItems.isEmpty()) {
            log.info("No pending order items found");
            return;
        }

        Map<UUID, List<PendingOrderReminderDTO>> itemsBySeller =
                pendingItems.stream()
                        .collect(
                                Collectors.groupingBy(
                                        PendingOrderReminderDTO::getSellerId,
                                        LinkedHashMap::new,
                                        Collectors.toList()
                                )
                        );

        int queuedCount = 0;

        for (Map.Entry<UUID, List<PendingOrderReminderDTO>> entry
                : itemsBySeller.entrySet()) {

            List<PendingOrderReminderDTO> sellerItems =
                    entry.getValue();

            String sellerEmail = sellerItems.getFirst()
                    .getSellerEmail();

            try {
                emailService.sendPendingOrderReminder(
                        sellerEmail,
                        List.copyOf(sellerItems)
                );

                queuedCount++;

            } catch (RuntimeException exception) {
                log.error(
                        "Could not queue pending-order reminder: sellerId={}",
                        entry.getKey(),
                        exception
                );
            }
        }

        log.info(
                "Pending-order reminder scan finished: itemCount={}, sellerCount={}, queuedCount={}",
                pendingItems.size(),
                itemsBySeller.size(),
                queuedCount
        );
    }
}