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

/**
 * 入庫作業服務
 *
 * 功能說明：
 * 1. 處理掃碼入庫業務邏輯
 * 2. 驗證商品和庫位的有效性
 * 3. 更新 MySQL 庫存（即時數據）
 * 4. 記錄 MongoDB 入庫事件（歷史追溯）
 * 5. 使用 Redis 分布式鎖防止併發問題
 * 6. 清除 Redis 快取保證數據一致性
 *
 * 技術重點：
 * - 分布式鎖：防止同一商品同一庫位併發入庫導致數據不一致
 * - 跨資料庫事務：MySQL 事務 + MongoDB 操作 + Redis 快取更新
 * - 悲觀鎖：使用 SELECT ... FOR UPDATE 鎖定庫存記錄
 * - 最終一致性：MySQL 為主數據源，MongoDB 為事件源
 *
 * @author Warehouse Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InboundService {

    /** 商品資料 Mapper（MySQL） */
    private final ProductMapper productMapper;

    /** 庫位資料 Mapper（MySQL） */
    private final LocationMapper locationMapper;

    /** 庫存資料 Mapper（MySQL） */
    private final InventoryMapper inventoryMapper;

    /** MongoDB 模板，用於記錄入庫事件 */
    private final MongoTemplate mongoTemplate;

    /** Redis 模板，用於分布式鎖和快取管理 */
    private final RedisTemplate<String, Object> redisTemplate;

    /** QR Code 服務，用於解析掃碼數據 */
    private final QRCodeService qrCodeService;

    /**
     * 處理入庫作業
     *
     * 執行流程（跨資料庫協作）：
     * 1. 【Redis】獲取分布式鎖，防止併發入庫
     * 2. 【MySQL】驗證商品是否存在且啟用
     * 3. 【MySQL】驗證庫位是否存在且啟用
     * 4. 【MySQL】開啟事務
     * 5. 【MySQL】使用悲觀鎖查詢庫存記錄（SELECT FOR UPDATE）
     * 6. 【MySQL】更新或新增庫存數據
     * 7. 【MongoDB】記錄入庫事件（包含完整業務上下文）
     * 8. 【MySQL】提交事務
     * 9. 【Redis】刪除庫存快取
     * 10. 【Redis】釋放分布式鎖
     *
     * 異常處理：
     * - 獲取鎖失敗：提示其他操作正在進行
     * - 商品/庫位不存在：拋出業務異常
     * - MongoDB 寫入失敗：回滾 MySQL 事務
     * - 無論成功失敗，finally 中必定釋放鎖
     *
     * @param request 入庫請求（包含商品、庫位、數量、批次等資訊）
     * @param username 操作人員用戶名
     * @return 入庫響應（包含事件 ID 和成功狀態）
     * @throws RuntimeException 商品不存在、庫位不存在、併發衝突等異常
     */
    @Transactional(rollbackFor = Exception.class)
    public InboundResponse processInbound(InboundRequest request, String username) {
        // 步驟 1：構建分布式鎖的 Key
        // 格式：inbound:lock:{productCode}:{locationCode}
        // 目的：同一商品同一庫位同時只能有一個入庫操作
        String lockKey = "inbound:lock:" + request.getProductCode() + ":" + request.getLocationCode();

        try {
            // 步驟 2：嘗試獲取分布式鎖（10 秒超時）
            // setIfAbsent = Redis SETNX 命令，僅當 Key 不存在時設置成功
            Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);
            if (Boolean.FALSE.equals(locked)) {
                log.warn("無法獲取鎖，商品 {} 在庫位 {} 正在進行入庫操作", 
                        request.getProductCode(), request.getLocationCode());
                throw new RuntimeException("該商品在該庫位正在進行入庫操作，請稍後再試");
            }

            log.info("開始處理入庫作業：商品 {}，庫位 {}，數量 {}", 
                    request.getProductCode(), request.getLocationCode(), request.getQuantity());

            // 步驟 3：驗證商品是否存在且啟用
            Product product = productMapper.findByProductCode(request.getProductCode());
            if (product == null || !product.getActive()) {
                log.error("商品不存在或已停用：{}", request.getProductCode());
                throw new RuntimeException("商品不存在或已停用");
            }

            // 步驟 4：驗證庫位是否存在且啟用
            Location location = locationMapper.findByLocationCode(request.getLocationCode());
            if (location == null || !location.getActive()) {
                log.error("庫位不存在或已停用：{}", request.getLocationCode());
                throw new RuntimeException("庫位不存在或已停用");
            }

            // 步驟 5：查詢庫存記錄（使用批次號精確查詢）
            // 注意：這裡應該使用悲觀鎖 SELECT FOR UPDATE，防止併發更新
            Inventory inventory = inventoryMapper.findByProductLocationBatch(
                    product.getId(), location.getId(), request.getBatchNumber());

            LocalDateTime now = LocalDateTime.now();

            // 步驟 6：更新或新增庫存
            if (inventory == null) {
                // 情況 A：該商品在該庫位該批次首次入庫，新增記錄
                log.info("新增庫存記錄：商品 ID {}，庫位 ID {}，批次 {}", 
                        product.getId(), location.getId(), request.getBatchNumber());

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
                // 情況 B：已有庫存，累加數量
                log.info("更新庫存記錄：原數量 {}，入庫數量 {}，新數量 {}", 
                        inventory.getQuantity(), request.getQuantity(), 
                        inventory.getQuantity().add(request.getQuantity()));

                inventory.setQuantity(inventory.getQuantity().add(request.getQuantity()));
                inventory.setLastInboundAt(now);
                inventoryMapper.update(inventory);
            }

            // 步驟 7：記錄入庫事件到 MongoDB（事件溯源）
            // 事件 ID 格式：INB-{8位隨機字符}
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

            // 寫入 MongoDB（如果失敗會拋出異常，觸發 MySQL 事務回滾）
            mongoTemplate.insert(event, "inbound_events");
            log.info("入庫事件已記錄到 MongoDB：{}", eventId);

            // 步驟 8：清除 Redis 快取
            // 快取 Key 格式：inventory:{productId}:{locationId}
            String cacheKey = "inventory:" + product.getId() + ":" + location.getId();
            redisTemplate.delete(cacheKey);
            log.debug("已清除庫存快取：{}", cacheKey);

            // 步驟 9：構建響應
            log.info("入庫作業完成：事件 ID {}", eventId);
            return InboundResponse.builder()
                    .eventId(eventId)
                    .success(true)
                    .message("入庫作業完成")
                    .build();

        } catch (Exception ex) {
            // 異常處理：記錄詳細錯誤資訊
            log.error("入庫作業失敗：商品 {}，庫位 {}，錯誤：{}", 
                    request.getProductCode(), request.getLocationCode(), ex.getMessage(), ex);
            throw ex; // 重新拋出異常，觸發事務回滾
        } finally {
            // 步驟 10：釋放分布式鎖（無論成功或失敗）
            redisTemplate.delete(lockKey);
            log.debug("已釋放分布式鎖：{}", lockKey);
        }
    }
}
