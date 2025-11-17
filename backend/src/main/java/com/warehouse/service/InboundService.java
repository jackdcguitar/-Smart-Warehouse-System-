package com.warehouse.service;

import com.warehouse.dto.request.InboundRequest;
import com.warehouse.dto.response.InboundResponse;
import com.warehouse.entity.mongo.InboundEvent;
import com.warehouse.entity.mysql.Inventory;
import com.warehouse.entity.mysql.Location;
import com.warehouse.entity.mysql.Product;
import com.warehouse.mapper.InventoryMapper;
import com.warehouse.mapper.LocationMapper;
import com.warehouse.mapper.ProductMapper;
import com.warehouse.util.QRCodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class InboundService {

    private final ProductMapper productMapper;
    private final LocationMapper locationMapper;
    private final InventoryMapper inventoryMapper;
    private final MongoTemplate mongoTemplate;
    private final RedisTemplate<String, Object> redisTemplate;
    private final QRCodeService qrCodeService;

    @Transactional(rollbackFor = Exception.class)
    public InboundResponse processInbound(InboundRequest request, String username) {
        String lockKey = "inbound:lock:" + request.getProductCode() + ":" + request.getLocationCode();

        try {
            // Acquire distributed lock
            Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);
            if (Boolean.FALSE.equals(locked)) {
                throw new RuntimeException("Another inbound operation is in progress");
            }

            // Validate product
            Product product = productMapper.findByProductCode(request.getProductCode());
            if (product == null || !product.getActive()) {
                throw new RuntimeException("Product not found or inactive");
            }

            // Validate location
            Location location = locationMapper.findByLocationCode(request.getLocationCode());
            if (location == null || !location.getActive()) {
                throw new RuntimeException("Location not found or inactive");
            }

            // Update or create inventory
            Inventory inventory = inventoryMapper.findByProductLocationBatch(
                    product.getId(), location.getId(), request.getBatchNumber());

            LocalDateTime now = LocalDateTime.now();

            if (inventory == null) {
                inventory = Inventory.builder()
                        .productId(product.getId())
                        .locationId(location.getId())
                        .quantity(request.getQuantity())
                        .reservedQuantity(BigDecimal.ZERO)
                        .batchNumber(request.getBatchNumber())
                        .manufactureDate(request.getManufactureDate())
                        .expiryDate(request.getExpiryDate())
                        .lastInboundAt(now)
                        .build();
                inventoryMapper.insert(inventory);
            } else {
                inventory.setQuantity(inventory.getQuantity().add(request.getQuantity()));
                inventory.setLastInboundAt(now);
                inventoryMapper.update(inventory);
            }

            // Save event to MongoDB
            String eventId = "INB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            InboundEvent event = InboundEvent.builder()
                    .eventId(eventId)
                    .eventType("INBOUND")
                    .warehouseCode(location.getWarehouseId().toString())
                    .locationCode(request.getLocationCode())
                    .productCode(request.getProductCode())
                    .productName(product.getProductName())
                    .quantity(request.getQuantity())
                    .batchNumber(request.getBatchNumber())
                    .manufactureDate(request.getManufactureDate())
                    .expiryDate(request.getExpiryDate())
                    .status("COMPLETED")
                    .createdAt(now)
                    .completedAt(now)
                    .build();

            mongoTemplate.insert(event, "inbound_events");

            // Clear cache
            redisTemplate.delete("inventory:" + product.getId() + ":" + location.getId());

            return InboundResponse.builder()
                    .eventId(eventId)
                    .success(true)
                    .message("Inbound completed successfully")
                    .build();

        } finally {
            redisTemplate.delete(lockKey);
        }
    }
}
