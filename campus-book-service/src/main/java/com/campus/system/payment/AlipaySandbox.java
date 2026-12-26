package com.campus.system.payment;

import com.alipay.api.*;
import com.alipay.api.domain.AlipayTradePagePayModel;
import com.alipay.api.domain.AlipayTradeQueryModel;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.campus.system.mapper.OrderMapper.Bill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Component
public class AlipaySandbox {
    static final String GATEWAY = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
    private final String appId, sellerId, publicKey, notifyUrl;
    private final AlipayClient client;

    public AlipaySandbox(@Value("${payment.mode:mock}") String mode,
                         @Value("${payment.app-id:}") String appId,
                         @Value("${payment.seller-id:}") String sellerId,
                         @Value("${payment.private-key:}") String privateKey,
                         @Value("${payment.public-key:}") String publicKey,
                         @Value("${payment.notify-url:}") String notifyUrl) throws AlipayApiException {
        this.appId = appId;
        this.sellerId = sellerId;
        this.publicKey = publicKey;
        this.notifyUrl = notifyUrl;
        if ("mock".equals(mode)) {
            client = null;
            return;
        }
        if (!"sandbox".equals(mode) || !appId.matches("[0-9]+") || !sellerId.matches("[0-9]+")
                || privateKey.isBlank() || publicKey.isBlank() || !notifyUrl.startsWith("https://")
                || !notifyUrl.endsWith("/system/order/alipay/notify")) {
            throw new IllegalStateException("请检查支付模式和支付宝沙箱参数");
        }
        AlipayConfig config = new AlipayConfig();
        config.setServerUrl(GATEWAY);
        config.setAppId(appId);
        config.setPrivateKey(privateKey);
        config.setAlipayPublicKey(publicKey);
        config.setSignType("RSA2");
        config.setCharset("UTF-8");
        config.setFormat("json");
        config.setConnectTimeout(2500);
        config.setReadTimeout(4000);
        client = new DefaultAlipayClient(config);
    }

    public boolean enabled() {
        return client != null;
    }

    public void requireMock() {
        if (enabled()) throw new IllegalStateException("该订单不支持此付款方式");
    }

    String page(Bill bill) {
        var model = new AlipayTradePagePayModel();
        model.setOutTradeNo(bill.paymentNo());
        model.setTotalAmount(bill.amount().toPlainString());
        model.setSubject("校园图书订单（沙箱）");
        model.setProductCode("FAST_INSTANT_TRADE_PAY");
        model.setTimeExpire(bill.expiresAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        var request = new AlipayTradePagePayRequest();
        request.setBizModel(model);
        request.setNotifyUrl(notifyUrl);
        try {
            // GET 只在本地签出跳转链接。前端无需执行服务端返回的 HTML。
            String url = client.pageExecute(request, "GET").getBody();
            if (url != null && url.startsWith(GATEWAY + "?")) return url;
        } catch (AlipayApiException ignored) {
            // SDK 异常可能含请求参数，不透传给浏览器。
        }
        throw new IllegalStateException("支付宝暂时不可用，请稍后重试");
    }

    public record Receipt(String no, String trade, BigDecimal amount) {}

    public Receipt verify(Map<String, String> params) throws AlipayApiException {
        if (!enabled() || !"RSA2".equals(params.get("sign_type"))
                || !AlipaySignature.rsaCheckV1(new HashMap<>(params), publicKey, "UTF-8", "RSA2")
                || !appId.equals(params.get("app_id")) || !sellerId.equals(params.get("seller_id"))
                || !paid(params.get("trade_status"))) {
            throw new IllegalArgumentException("无效支付通知");
        }
        return new Receipt(params.get("out_trade_no"), params.get("trade_no"),
                new BigDecimal(params.get("total_amount")));
    }

    private boolean paid(String status) {
        return "TRADE_SUCCESS".equals(status) || "TRADE_FINISHED".equals(status);
    }

    // 仅对已过期的支付单查账。网络异常、等待付款等不确定状态留到下次再查。
    public Receipt reconcile(String no) throws AlipayApiException {
        var model = new AlipayTradeQueryModel();
        model.setOutTradeNo(no);
        var request = new AlipayTradeQueryRequest();
        request.setBizModel(model);
        var result = client.execute(request);
        if (!result.isSuccess() && "ACQ.TRADE_NOT_EXIST".equals(result.getSubCode())) return null;
        if (result.isSuccess() && no.equals(result.getOutTradeNo())) {
            if ("TRADE_CLOSED".equals(result.getTradeStatus())) return null;
            if (paid(result.getTradeStatus())) {
                return new Receipt(no, result.getTradeNo(), new BigDecimal(result.getTotalAmount()));
            }
        }
        throw new IllegalStateException("交易状态待确认");
    }
}
