package com.miyostore.notificationservice.service;

import com.miyostore.common.event.OrderPlacedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class EmailService {

    private static final String RESEND_API_URL = "https://api.resend.com/emails";
    private static final DecimalFormat CNY = new DecimalFormat("¥#,##0.00");

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${RESEND_API_KEY:}")
    private String resendApiKey;

    @Value("${app.email.from:noreply@miyostore.com}")
    private String fromAddress;

    @Value("${app.admin.email:admin@miyostore.com}")
    private String adminEmail;

    public void sendWelcomeEmail(String to, String username) {
        String subject = "欢迎加入 MiyoStore，" + username + "！";
        String body = "Hi " + username + "，\n\n"
                + "感谢您注册 MiyoStore！\n\n"
                + "立即前往 miyostore.com 开始购物吧 🛍️\n\n"
                + "MiyoStore 团队";
        send(to, subject, body);
    }

    public void sendOrderConfirmationEmail(String to, Long orderId, BigDecimal total,
                                           List<OrderPlacedEvent.OrderItemDetail> items,
                                           String shippingAddress, String contactName,
                                           String phoneCountryCode, String phoneNumber) {
        String subject = "您的 MiyoStore 订单 #" + orderId + " 已确认";
        StringBuilder body = new StringBuilder();
        body.append("感谢您的下单！\n\n");
        body.append("订单编号：#").append(orderId).append("\n\n");
        body.append("─────────────────────────\n");
        body.append("📦 收货信息\n");
        body.append("收件人：").append(contactName).append("\n");
        body.append("电话：").append(phoneCountryCode).append(" ").append(phoneNumber).append("\n");
        body.append("地址：").append(shippingAddress).append("\n");
        body.append("─────────────────────────\n");
        body.append(String.format("%-30s %5s  %12s\n", "商品", "数量", "小计"));
        body.append("─────────────────────────\n");
        if (items != null) {
            for (OrderPlacedEvent.OrderItemDetail item : items) {
                body.append(String.format("%-30s %5d  %12s\n",
                        truncate(item.getProductName(), 28),
                        item.getQuantity(),
                        CNY.format(item.getSubtotal())));
            }
        }
        body.append("─────────────────────────\n");
        body.append(String.format("%-30s %5s  %12s\n", "合计", "", CNY.format(total)));
        body.append("\n我们将在发货后第一时间通知您。\n\n");
        body.append("MiyoStore 团队");
        send(to, subject, body.toString());
    }

    public void sendAdminOrderNotification(Long orderId, String userEmail, BigDecimal total,
                                           List<OrderPlacedEvent.OrderItemDetail> items,
                                           String shippingAddress, String contactName,
                                           String phoneCountryCode, String phoneNumber) {
        String subject = "[MiyoStore 后台] 新订单 #" + orderId;
        StringBuilder body = new StringBuilder();
        body.append("收到新订单。\n\n");
        body.append("订单编号：#").append(orderId).append("\n");
        body.append("顾客邮箱：").append(userEmail).append("\n\n");
        body.append("─────────────────────────\n");
        body.append("📦 收货信息\n");
        body.append("收件人：").append(contactName).append("\n");
        body.append("电话：").append(phoneCountryCode).append(" ").append(phoneNumber).append("\n");
        body.append("地址：").append(shippingAddress).append("\n");
        body.append("─────────────────────────\n");
        body.append(String.format("%-30s %5s  %12s\n", "商品", "数量", "小计"));
        body.append("─────────────────────────\n");
        if (items != null) {
            for (OrderPlacedEvent.OrderItemDetail item : items) {
                body.append(String.format("%-30s %5d  %12s\n",
                        truncate(item.getProductName(), 28),
                        item.getQuantity(),
                        CNY.format(item.getSubtotal())));
            }
        }
        body.append("─────────────────────────\n");
        body.append(String.format("%-30s %5s  %12s\n", "合计", "", CNY.format(total)));
        body.append("\n请登录后台处理订单。\n\nMiyoStore 系统");
        send(adminEmail, subject, body.toString());
    }

    private void send(String to, String subject, String body) {
        try {
            Map<String, Object> payload = Map.of(
                    "from", fromAddress,
                    "to", List.of(to),
                    "subject", subject,
                    "text", body
            );
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(resendApiKey);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
            restTemplate.postForEntity(RESEND_API_URL, request, String.class);
            log.info("Email sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
