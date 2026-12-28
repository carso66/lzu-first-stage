package com.xingyun.training.pay.common.enums;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentChannelEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 枚举严格解析及既有业务数字契约验证。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
class PayEnumTest {

    @ParameterizedTest
    @EnumSource(OrderStatusEnum.class)
    void parsesEveryOrderStatus(OrderStatusEnum status) {
        assertSame(status, OrderStatusEnum.from(status.name()));
    }

    @ParameterizedTest
    @EnumSource(PaymentStatusEnum.class)
    void parsesEveryPaymentStatus(PaymentStatusEnum status) {
        assertSame(status, PaymentStatusEnum.from(status.name()));
    }

    @ParameterizedTest
    @EnumSource(PaymentChannelEnum.class)
    void parsesEveryChannel(PaymentChannelEnum channel) {
        assertSame(channel, PaymentChannelEnum.from(channel.name()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "unknown", "created", "mock", " INIT "})
    void rejectsMissingAndUnknownNamesWithoutFallback(String value) {
        BizException orderError = assertThrows(BizException.class, () -> OrderStatusEnum.from(value));
        BizException paymentError = assertThrows(BizException.class, () -> PaymentStatusEnum.from(value));
        BizException channelError = assertThrows(BizException.class, () -> PaymentChannelEnum.from(value));

        assertEquals(PayServiceErrorCode.PARAM_ERROR.getCode(), orderError.getCode());
        assertEquals(PayServiceErrorCode.PARAM_ERROR.getCode(), paymentError.getCode());
        assertEquals(PayServiceErrorCode.PARAM_ERROR.getCode(), channelError.getCode());
    }

    @Test
    void preservesUniquePublicErrorCodes() {
        Map<String, Integer> expected = Map.ofEntries(
                Map.entry("SUCCESS", 0), Map.entry("PARAM_ERROR", 400),
                Map.entry("UNAUTHORIZED", 401), Map.entry("FORBIDDEN", 403),
                Map.entry("NOT_FOUND", 404), Map.entry("CONFLICT", 409),
                Map.entry("INTERNAL_ERROR", 500), Map.entry("ORDER_NOT_FOUND", 5001),
                Map.entry("PAYMENT_NOT_FOUND", 5101), Map.entry("STOCK_NOT_ENOUGH", 5102),
                Map.entry("DUPLICATE_PAY", 5103), Map.entry("INVALID_STATUS", 5104));
        Map<String, Integer> actual = Arrays.stream(PayServiceErrorCode.values())
                .collect(Collectors.toMap(Enum::name, PayServiceErrorCode::getCode));

        assertEquals(expected, actual);
        assertEquals(actual.size(), actual.values().stream().distinct().count());
    }
}
