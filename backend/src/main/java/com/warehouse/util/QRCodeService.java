package com.warehouse.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * QR Code 生成與解析服務
 *
 * 功能說明：
 * 1. 生成 QR Code 圖片（Base64 編碼）
 * 2. 解析 QR Code 掃描數據
 * 3. 支援自定義尺寸和容錯級別
 *
 * 技術重點：
 * - 使用 Google ZXing 庫
 * - 容錯級別 H（最高）：即使 30% 損壞仍可識別
 * - Base64 編碼：方便前端直接顯示（<img src="data:image/png;base64,..." />）
 * - 自定義數據格式：INBOUND|PROD-001|100|BATCH-001
 *
 * 使用場景：
 * 1. 入庫：生成包含商品、數量、批次的 QR Code
 * 2. 出庫：掃描 QR Code 快速識別商品和庫位
 * 3. 盤點：掃描 QR Code 自動填寫商品資訊
 *
 * @author Warehouse Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class QRCodeService {

    /** QR Code 圖片寬度（像素） */
    @Value("${qrcode.width:300}")
    private int width;

    /** QR Code 圖片高度（像素） */
    @Value("${qrcode.height:300}")
    private int height;

    /**
     * 生成 QR Code 圖片（Base64 編碼）
     *
     * 技術實現：
     * 1. 使用 ZXing 的 MultiFormatWriter 編碼數據
     * 2. 設置容錯級別為 H（最高，30% 容錯率）
     * 3. 設置邊距為 1（減少白邊）
     * 4. 轉換為 BufferedImage
     * 5. 編碼為 PNG 格式
     * 6. Base64 編碼方便前端使用
     *
     * @param data 要編碼的數據（如：INBOUND|PROD-001|100|BATCH-001）
     * @return Base64 編碼的 PNG 圖片字符串
     * @throws RuntimeException 生成失敗時拋出異常
     */
    public String generateQRCodeBase64(String data) {
        try {
            log.debug("開始生成 QR Code，數據：{}", data);

            // 配置 QR Code 參數
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H); // 最高容錯級別
            hints.put(EncodeHintType.MARGIN, 1); // 邊距設置為 1，減少白邊

            // 生成 QR Code 矩陣
            BitMatrix bitMatrix = new MultiFormatWriter()
                    .encode(data, BarcodeFormat.QR_CODE, width, height, hints);

            // 轉換為圖片
            BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);

            // 轉換為 PNG 字節數組
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", baos);
            byte[] imageBytes = baos.toByteArray();

            // Base64 編碼
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            log.debug("QR Code 生成成功，大小：{} bytes", imageBytes.length);

            return base64Image;
        } catch (Exception e) {
            log.error("生成 QR Code 失敗，數據：{}", data, e);
            throw new RuntimeException("生成 QR Code 失敗", e);
        }
    }

    /**
     * 解析 QR Code 掃描數據
     *
     * 數據格式：INBOUND|PROD-001|100|BATCH-001
     * - 欄位 0：操作類型（INBOUND/OUTBOUND/STOCKTAKING）
     * - 欄位 1：商品編號
     * - 欄位 2：數量
     * - 欄位 3：批次號
     *
     * @param rawData QR Code 原始字符串
     * @return 解析後的數據 Map（action, productCode, quantity, batchNumber）
     */
    public Map<String, Object> decodeQRData(String rawData) {
        log.debug("開始解析 QR Code 數據：{}", rawData);

        // 使用 | 分隔符切割字符串
        String[] parts = rawData.split("\\|");
        Map<String, Object> decoded = new HashMap<>();

        if (parts.length >= 4) {
            decoded.put("action", parts[0]);        // 操作類型
            decoded.put("productCode", parts[1]);   // 商品編號
            decoded.put("quantity", parts[2]);      // 數量
            decoded.put("batchNumber", parts[3]);   // 批次號

            log.debug("QR Code 解析成功：{}", decoded);
        } else {
            log.warn("QR Code 格式不正確，預期至少 4 個欄位，實際：{}", parts.length);
        }

        return decoded;
    }

    /**
     * 生成入庫 QR Code
     *
     * @param productCode 商品編號
     * @param quantity 數量
     * @param batchNumber 批次號
     * @return Base64 編碼的 QR Code 圖片
     */
    public String generateInboundQRCode(String productCode, String quantity, String batchNumber) {
        String data = String.format("INBOUND|%s|%s|%s", productCode, quantity, batchNumber);
        return generateQRCodeBase64(data);
    }

    /**
     * 生成出庫 QR Code
     *
     * @param productCode 商品編號
     * @param quantity 數量
     * @param batchNumber 批次號
     * @return Base64 編碼的 QR Code 圖片
     */
    public String generateOutboundQRCode(String productCode, String quantity, String batchNumber) {
        String data = String.format("OUTBOUND|%s|%s|%s", productCode, quantity, batchNumber);
        return generateQRCodeBase64(data);
    }
}
