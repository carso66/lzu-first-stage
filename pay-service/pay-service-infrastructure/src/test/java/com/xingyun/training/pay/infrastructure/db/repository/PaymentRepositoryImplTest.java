package com.xingyun.training.pay.infrastructure.db.repository;

import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 支付单仓储集成测试（H2 内存库 + MyBatis-Plus，不 Mock 数据库）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootTest(classes = RepositoryTestConfiguration.class)
@Transactional
class PaymentRepositoryImplTest {

    @Autowired
    private PaymentRepository paymentRepository;

    private Payment newPayment(String paymentNo, String orderNo) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setAmount(5000L);
        payment.setStatus(PaymentStatus.INIT);
        payment.setIdempotentKey("key-" + paymentNo);
        return payment;
    }

    @Test
    void save_shouldInsertPayment() {
        Payment saved = paymentRepository.save(newPayment("P001", "O001"));

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
    }

    @Test
    void findByPaymentNo_shouldReturnPayment() {
        paymentRepository.save(newPayment("P002", "O002"));

        Optional<Payment> found = paymentRepository.findByPaymentNo("P002");

        assertTrue(found.isPresent());
        assertEquals("O002", found.get().getOrderNo());
        assertEquals(PaymentStatus.INIT, found.get().getStatus());
    }

    @Test
    void findByPaymentNo_shouldReturnEmptyWhenNotFound() {
        assertTrue(paymentRepository.findByPaymentNo("NOPE").isEmpty());
    }

    @Test
    void findByOrderNo_shouldReturnPayment() {
        paymentRepository.save(newPayment("P003", "O003"));

        Optional<Payment> found = paymentRepository.findByOrderNo("O003");

        assertTrue(found.isPresent());
        assertEquals("P003", found.get().getPaymentNo());
    }

    @Test
    void updateStatus_shouldReturnTrueWhenFromMatches() {
        paymentRepository.save(newPayment("P004", "O004"));

        boolean updated = paymentRepository.updateStatus("P004", PaymentStatus.INIT, PaymentStatus.SUCCESS);

        assertTrue(updated);
        assertEquals(PaymentStatus.SUCCESS, paymentRepository.findByPaymentNo("P004").get().getStatus());
    }

    @Test
    void updateStatus_shouldReturnFalseWhenFromMismatches() {
        paymentRepository.save(newPayment("P005", "O005"));

        boolean updated = paymentRepository.updateStatus("P005", PaymentStatus.SUCCESS, PaymentStatus.FAILED);

        assertFalse(updated);
    }
}
