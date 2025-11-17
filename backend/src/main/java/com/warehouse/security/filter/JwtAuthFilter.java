package com.warehouse.security.filter;

import com.warehouse.security.provider.JwtProvider;
import com.warehouse.security.service.CustomUserDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT 認證過濾器
 *
 * 功能說明：
 * 1. 攔截每個 HTTP 請求，從 Header 中提取 JWT Token
 * 2. 驗證 Token 的有效性（簽名、過期時間）
 * 3. 檢查 Token 是否在黑名單中（Redis）
 * 4. 解析 Token 獲取用戶資訊，加載用戶詳情和權限
 * 5. 將認證資訊設置到 Spring Security Context 中
 *
 * 技術重點：
 * - OncePerRequestFilter：保證每個請求只執行一次過濾
 * - Redis Token 黑名單：實現 Token 撤銷功能（登出、強制下線）
 * - 異常處理：過濾器異常不中斷請求鏈，由後續處理器處理未認證請求
 *
 * @author Warehouse Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    /** JWT 提供者，用於生成和驗證 Token */
    private final JwtProvider jwtProvider;

    /** 用戶詳情服務，用於加載用戶資訊和權限 */
    private final CustomUserDetailsService userDetailsService;

    /** Redis 模板，用於檢查 Token 黑名單 */
    private final RedisTemplate<String, Object> redisTemplate;

    /** Token 在 HTTP Header 中的欄位名稱（如：Authorization） */
    @Value("${jwt.header}")
    private String tokenHeader;

    /** Token 的前綴（如：Bearer ） */
    @Value("${jwt.prefix}")
    private String tokenPrefix;

    /**
     * 過濾器核心方法：處理每個 HTTP 請求的認證邏輯
     *
     * 執行流程：
     * 1. 從請求 Header 中提取 JWT Token
     * 2. 驗證 Token 格式和有效性
     * 3. 檢查 Token 是否在黑名單中（已登出或被撤銷）
     * 4. 從 Token 中解析用戶名
     * 5. 加載用戶詳情（包含角色和權限）
     * 6. 創建 Spring Security 認證對象
     * 7. 將認證資訊設置到 SecurityContext 中
     *
     * @param request  HTTP 請求對象
     * @param response HTTP 響應對象
     * @param filterChain 過濾器鏈，用於繼續執行後續過濾器
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            // 步驟 1：從請求中提取 JWT Token
            String jwt = getJwtFromRequest(request);

            // 步驟 2：驗證 Token 存在且有效
            if (StringUtils.hasText(jwt) && jwtProvider.validateToken(jwt)) {
                // 步驟 3：檢查 Token 是否在黑名單中（已登出的 Token）
                if (isTokenBlacklisted(jwt)) {
                    log.warn("嘗試使用已列入黑名單的 Token，拒絕訪問");
                    filterChain.doFilter(request, response);
                    return;
                }

                // 步驟 4：從 Token 中解析用戶名
                String username = jwtProvider.getUsernameFromToken(jwt);

                // 步驟 5：加載用戶詳情（從資料庫查詢用戶及其角色權限）
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                // 步驟 6：創建 Spring Security 認證對象
                // 參數：principal（用戶詳情）、credentials（憑證，此處為 null）、authorities（權限列表）
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

                // 設置請求詳情（IP 地址、Session ID 等）
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // 步驟 7：將認證資訊設置到 Spring Security Context 中
                // 後續的 Controller 方法可以通過 @AuthenticationPrincipal 獲取當前用戶
                SecurityContextHolder.getContext().setAuthentication(authentication);

                log.debug("用戶 {} 認證成功，權限：{}", username, userDetails.getAuthorities());
            }
        } catch (Exception ex) {
            // 異常處理：記錄錯誤但不中斷請求鏈
            // 讓未認證請求繼續傳遞，由 Spring Security 的其他機制處理（如返回 401）
            log.error("設置用戶認證時發生錯誤", ex);
        }

        // 繼續執行過濾器鏈（無論認證成功或失敗）
        filterChain.doFilter(request, response);
    }

    /**
     * 從 HTTP 請求中提取 JWT Token
     *
     * Token 格式：Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
     *
     * @param request HTTP 請求對象
     * @return JWT Token 字符串（去除 "Bearer " 前綴），如果不存在則返回 null
     */
    private String getJwtFromRequest(HttpServletRequest request) {
        // 從 Header 中獲取 Token（通常是 Authorization 欄位）
        String bearerToken = request.getHeader(tokenHeader);

        // 檢查 Token 是否存在且以指定前綴開頭
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(tokenPrefix)) {
            // 去除前綴，返回純 Token 字符串
            return bearerToken.substring(tokenPrefix.length());
        }
        return null;
    }

    /**
     * 檢查 Token 是否在黑名單中
     *
     * 使用場景：
     * 1. 用戶登出：將 Token 加入黑名單，使其立即失效
     * 2. 強制下線：管理員可將用戶的 Token 加入黑名單
     * 3. Token 洩露：發現安全問題時撤銷特定 Token
     *
     * 技術實現：
     * - Redis Key 格式：blacklist:token:{tokenValue}
     * - TTL 設置為 Token 的剩餘有效期，過期自動刪除
     * - 使用 Redis 的 O(1) 查詢性能，不影響請求速度
     *
     * @param token JWT Token 字符串
     * @return true 表示 Token 在黑名單中（已失效），false 表示 Token 有效
     */
    private boolean isTokenBlacklisted(String token) {
        String key = "blacklist:token:" + token;
        // 檢查 Redis 中是否存在該 Key
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}
