package com.xingyun.training.pay.infrastructure.port.rpc;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import feign.Response;

import java.io.IOException;
import java.io.InputStream;
import java.util.function.IntFunction;

/**
 * 跨域响应公共解析：统一限制正文大小并严格校验 JSON，不依赖上游 DTO。
 * 只提供协议层工具，不判断买家、SKU 等业务资格。
 */
public final class UpstreamResponseSupport {

    /** 严格解析专用 mapper，不修改全局 Jackson 配置；拒绝重复键与尾随 token。 */
    private static final ObjectMapper STRICT_MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);

    private UpstreamResponseSupport() {
    }

    /** 仅读取上限内的正文；无正文、读取异常或超限都由调用方视为依赖故障。 */
    public static byte[] readBody(Response response, int maxBytes) throws IOException {
        if (response == null || response.body() == null) {
            throw new IOException("missing upstream response body");
        }
        try (InputStream input = response.body().asInputStream()) {
            byte[] bytes = input.readNBytes(maxBytes + 1);
            if (bytes.length > maxBytes) {
                throw new IOException("upstream response body too large");
            }
            return bytes;
        }
    }

    /** 响应必须是单个 JSON 对象；截断、非对象、重复键或尾随内容都拒绝。 */
    public static JsonNode parseObject(byte[] body) throws IOException {
        JsonNode root = STRICT_MAPPER.readTree(body);
        if (root == null || !root.isObject()) {
            throw new IOException("upstream response is not a JSON object");
        }
        return root;
    }

    /** 读取统一信封中的整型 code，不默认缺失或非整数值为 0。 */
    public static int requireIntCode(JsonNode root) throws IOException {
        JsonNode code = root.path("code");
        if (!code.isIntegralNumber() || !code.canConvertToInt()) {
            throw new IOException("invalid upstream response code");
        }
        return code.intValue();
    }

    /** 只接受可精确表达的正 Long，拒绝字符串、小数、布尔及溢出值。 */
    public static boolean isPositiveLong(JsonNode node) {
        return node != null && node.isIntegralNumber() && node.canConvertToLong() && node.longValue() > 0;
    }

    /** 只接受可精确表达的非负 Long，允许价格为 0。 */
    public static boolean isNonNegativeLong(JsonNode node) {
        return node != null && node.isIntegralNumber() && node.canConvertToLong() && node.longValue() >= 0;
    }

    /** 只接受可精确表达的非负 Integer，拒绝超出 int 范围的值。 */
    public static boolean isNonNegativeInt(JsonNode node) {
        return node != null && node.isIntegralNumber() && node.canConvertToInt() && node.intValue() >= 0;
    }

    /** 只接受可精确表达且在指定闭区间内的整数。 */
    public static boolean isIntInRange(JsonNode node, int min, int max) {
        return node != null && node.isIntegralNumber() && node.canConvertToInt()
                && node.intValue() >= min && node.intValue() <= max;
    }

    /**
     * 合并 HTTP 状态与统一业务码的失败语义。
     * 401 永远优先保留认证语义。除 HTTP 200 包络外，只接受各能力明确映射的 HTTP 状态：
     * 其他状态（如 400/409/429/5xx）一律按依赖故障处理，不依据其中的业务码猜测失败原因。
     * 状态与业务码均已识别但指向不同失败语义时，也按依赖故障处理。
     */
    public static Failure classify(int httpStatus, int code,
                                   IntFunction<Failure> statusRule,
                                   IntFunction<Failure> codeRule) {
        if (httpStatus == 401 || code == 401) {
            return Failure.UNAUTHORIZED;
        }
        // 非成功响应却携带成功业务码，属于互相冲突的信号。
        if (code == 0) {
            return Failure.DEPENDENCY_UNAVAILABLE;
        }
        Failure byStatus = statusRule.apply(httpStatus);
        // 未映射的非 200 状态不能退回到业务码：例如 HTTP 500 中的 2001 不足以断言买家不存在。
        if (httpStatus != 200 && byStatus == null) {
            return Failure.DEPENDENCY_UNAVAILABLE;
        }
        Failure byCode = codeRule.apply(code);
        if (byStatus != null && byCode != null) {
            return byStatus == byCode ? byStatus : Failure.DEPENDENCY_UNAVAILABLE;
        }
        if (byStatus != null) {
            return byStatus;
        }
        return byCode != null ? byCode : Failure.DEPENDENCY_UNAVAILABLE;
    }

    /** 把内部失败类别转换成支付域固定异常，不携带上游 message、响应体或 cause。 */
    public static BizException toException(Failure failure) {
        return switch (failure) {
            case UNAUTHORIZED -> new BizException(ErrorCode.UNAUTHORIZED);
            case FORBIDDEN -> new BizException(ErrorCode.FORBIDDEN);
            case PARAM_ERROR -> new BizException(ErrorCode.PARAM_ERROR);
            case STOCK_NOT_ENOUGH -> new BizException(ErrorCode.STOCK_NOT_ENOUGH);
            case DEPENDENCY_UNAVAILABLE -> new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        };
    }

    /** 跨域失败在支付域内的统一语义。 */
    public enum Failure {
        UNAUTHORIZED,
        FORBIDDEN,
        PARAM_ERROR,
        STOCK_NOT_ENOUGH,
        DEPENDENCY_UNAVAILABLE
    }
}
