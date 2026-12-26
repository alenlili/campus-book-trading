package com.campus.system.payment;

import com.campus.system.entity.Order;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.OrderMapper.Bill;
import com.campus.system.service.IChatMessageService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    private final OrderMapper mapper = mock(OrderMapper.class);
    private final AlipaySandbox gateway = mock(AlipaySandbox.class);
    private final PaymentService payments = new PaymentService(mapper, gateway, mock(IChatMessageService.class));
    private static final String NO = "CB" + "a".repeat(32);

    @Test
    void orderCountdownHonorsCombinedBillAndStopsAfterPayment() {
        Order order = pending(8L, "15.00");
        long remaining = payments.remainingMs(order);
        assertTrue(remaining > 840_000 && remaining <= 900_000);
        when(mapper.billExpiry(8L)).thenReturn(LocalDateTime.now().plusSeconds(40));
        remaining = payments.remainingMs(order);
        assertTrue(remaining > 0 && remaining <= 40_000);
        when(mapper.billExpiry(8L)).thenReturn(LocalDateTime.now().minusSeconds(1));
        assertEquals(0, payments.remainingMs(order));
        order.setPayStatus((byte) 1);
        when(mapper.billExpiry(8L)).thenReturn(LocalDateTime.now().plusMinutes(1));
        assertEquals(0, payments.remainingMs(order));
    }

    private Order pending(long id, String amount) {
        var order = new Order();
        order.setId(id);
        order.setBuyerId(5L);
        order.setPayStatus((byte) 0);
        order.setOrderStatus((byte) 0);
        order.setDeliveryMethod((byte) 0);
        order.setCreateTime(LocalDateTime.now());
        order.setTotalAmount(new BigDecimal(amount));
        when(mapper.lockById(id)).thenReturn(order);
        return order;
    }

    @Test
    void checkoutUsesStoredPricesAndRejectsDuplicateOrForeignOrders() {
        pending(1, "0.10");
        pending(2, "12.23");
        assertEquals(new BigDecimal("12.33"), payments.checkout(List.of(2L, 1L), 5L, false).amount());
        assertThrows(IllegalArgumentException.class, () -> payments.mock(List.of(1L, 1L), 5L, null));
        assertThrows(IllegalStateException.class, () -> payments.mock(List.of(1L), 6L, null));
        verify(mapper, never()).updateById(any(Order.class));
    }

    @Test
    void expiredOrderCannotPayAndBoundOrderWaitsForReconciliation() {
        var order = pending(1, "3.00");
        order.setCreateTime(LocalDateTime.now().minusMinutes(16));
        assertThrows(IllegalStateException.class, () -> payments.mock(List.of(1L), 5L, null));
        when(mapper.paymentNo(1L)).thenReturn(NO);
        payments.expire(1L);
        verify(mapper, never()).restoreStock(1L);
        when(mapper.paymentNo(1L)).thenReturn(null);
        when(mapper.updateById(order)).thenReturn(1);
        payments.expire(1L);
        payments.expire(1L);
        verify(mapper).restoreStock(1L);
    }

    @Test
    void callbackChecksAmountAndSettlesBatchOnce() {
        var physical = pending(1, "2.00");
        var ebook = pending(2, "3.00");
        ebook.setDeliveryMethod((byte) 2);
        var amount = new BigDecimal("5.00");
        var end = LocalDateTime.now().plusMinutes(2);
        var pending = new Bill(NO, 5L, amount, 2, end, null, false);
        var paid = new Bill(NO, 5L, amount, 2, end, "789", false);
        when(gateway.enabled()).thenReturn(true);
        when(mapper.paymentIds(NO)).thenReturn(List.of(1L, 2L));
        when(mapper.lockBill(NO)).thenReturn(pending, pending, paid, paid);
        when(mapper.markPaid(NO, "789")).thenReturn(1);
        when(mapper.updateById(any(Order.class))).thenReturn(1);
        assertThrows(IllegalStateException.class, () ->
                payments.accept(new AlipaySandbox.Receipt(NO, "789", BigDecimal.ONE), null));
        var receipt = new AlipaySandbox.Receipt(NO, "789", amount);
        payments.accept(receipt, null);
        payments.accept(receipt, null);
        assertThrows(IllegalStateException.class, () ->
                payments.accept(new AlipaySandbox.Receipt(NO, "999", amount), null));
        assertEquals(1, physical.getPayStatus().intValue());
        assertEquals(0, physical.getOrderStatus().intValue());
        assertEquals(2, ebook.getOrderStatus().intValue());
        verify(mapper).updateById(physical);
        verify(mapper).updateById(ebook);
    }

    @Test
    void offlineSdkSignsSandboxPageAndVerifiesOnlyExpectedMerchant() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var keys = generator.generateKeyPair();
        var encoder = Base64.getEncoder();
        String privateKey = encoder.encodeToString(keys.getPrivate().getEncoded());
        String publicKey = encoder.encodeToString(keys.getPublic().getEncoded());
        var sandbox = new AlipaySandbox("sandbox", "123", "456", privateKey, publicKey,
                "https://example.invalid/system/order/alipay/notify");
        assertThrows(IllegalStateException.class, sandbox::requireMock);
        String page = sandbox.page(new Bill(NO, 5L, BigDecimal.TEN, 1, LocalDateTime.now().plusMinutes(5), null, false));
        assertTrue(page.startsWith(AlipaySandbox.GATEWAY + "?"));
        assertFalse(page.contains(privateKey));
        var params = new TreeMap<>(Map.of("app_id", "123", "seller_id", "456", "out_trade_no", NO,
                "trade_no", "789", "trade_status", "TRADE_SUCCESS", "total_amount", "10.00"));
        // 本地临时密钥模拟平台签名，无网络请求或沙箱凭据。
        String content = params.entrySet().stream().map(e -> e.getKey()+"="+e.getValue()).collect(Collectors.joining("&"));
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(keys.getPrivate());
        signer.update(content.getBytes(UTF_8));
        params.put("sign_type", "RSA2");
        params.put("sign", encoder.encodeToString(signer.sign()));
        assertEquals("789", sandbox.verify(params).trade());
        var other = new AlipaySandbox("sandbox", "123", "999", privateKey, publicKey,
                "https://example.invalid/system/order/alipay/notify");
        assertThrows(IllegalArgumentException.class, () -> other.verify(params));
        params.put("total_amount", "1.00");
        assertThrows(IllegalArgumentException.class, () -> sandbox.verify(params));
    }
}
