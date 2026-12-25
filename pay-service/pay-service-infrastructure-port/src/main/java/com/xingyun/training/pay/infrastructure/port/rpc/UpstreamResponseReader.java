package com.xingyun.training.pay.infrastructure.port.rpc;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import feign.FeignException;
import feign.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.function.Supplier;

/**
 * 读取用户域和商品域的响应包装，保留 HTTP 错误中的上游业务码。
 * <p>W3 本轮第 8 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Component
@RequiredArgsConstructor
public class UpstreamResponseReader {

    /** 支付服务使用的 JSON 解码器。 */
    private final ObjectMapper objectMapper;

    /**
     * 重点方法：执行一次 Feign 调用，区分 HTTP 状态与响应体里的业务码。
     *
     * <ol>
     *   <li>调用方传入 {@code () -> products.getSku(skuId)} 这样的函数。这里调用一次
     *       {@code exchange.get()} 发出请求，并在退出时自动关闭响应。</li>
     *   <li>HTTP 2xx 和 4xx 的响应体都可能包含业务码。例如商品域用 HTTP 409
     *       返回 {@code {"code":4202}}，商品适配器仍需要拿到 4202 才能判断原因。</li>
     *   <li>解析包装里的整数 {@code code} 和原始 {@code data}。HTTP 4xx 搭配成功码、
     *       缺少响应体或业务码、上游 5xx 等情况按系统错误处理。</li>
     * </ol>
     *
     * <p>这里只检查响应包装。查询需要一个数据对象，扣库存需要布尔值 {@code true}，
     * 这两种数据分别由后续方法检查。
     *
     * @param exchange 一次 Feign 调用
     * @return 经过包装校验的业务码与数据
     * @throws BizException 连接失败、上游系统故障或响应无效时，错误码为 {@code INTERNAL_ERROR}
     */
    public Reply read(Supplier<Response> exchange) {
        try (Response response = exchange.get()) {
            HttpStatusCode status = HttpStatusCode.valueOf(response.status());
            if ((!status.is2xxSuccessful() && !status.is4xxClientError()) || response.body() == null) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            JsonNode body = objectMapper.readTree(response.body().asInputStream());
            JsonNode code = body == null ? null : body.path("code");
            if (code == null || !code.isIntegralNumber() || !code.canConvertToInt()) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            Reply reply = new Reply(code.intValue(), body.path("data"));
            if (reply.isSuccess() && !status.is2xxSuccessful()) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            return reply;
        } catch (IOException | FeignException exception) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * 将查询响应的 {@code data} 解码成买家、SKU 或商品等端口内部对象。
     * <p>查询数据必须是 JSON 对象，缺失、空值或布尔值都无法当成查询结果。
     * 金额按整数分传递，{@code 1000.5} 不会被静默截成 {@code 1000}。
     *
     * @param reply 已校验的响应
     * @param type 查询数据类型
     * @param <T> 端口内部数据类型
     * @return 解码后的数据对象
     * @throws BizException 数据缺失或无法解码时，错误码为 {@code INTERNAL_ERROR}
     */
    public <T> T requireObject(Reply reply, Class<T> type) {
        if (!reply.data().isObject()) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        try {
            return objectMapper.readerFor(type)
                    .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                    .readValue(reply.data());
        } catch (IOException exception) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * 端口内部的响应包装。
     *
     * @param code 上游业务码
     * @param data 上游数据节点
     */
    public record Reply(int code, JsonNode data) {

        /**
         * 判断上游业务是否返回成功码。
         *
         * @return 业务码为零时返回 true
         */
        public boolean isSuccess() {
            return code == ErrorCode.SUCCESS.getCode();
        }

        /**
         * 转换参数错误、未登录和无权限三种通用业务错误。
         * <p>例如商品域的 4202 由商品适配器单独处理。调用方没有识别的业务码最终按系统错误处理。
         *
         * @return 支付域的参数、鉴权或系统错误
         */
        public ErrorCode standardError() {
            if (code == ErrorCode.PARAM_ERROR.getCode()) {
                return ErrorCode.PARAM_ERROR;
            }
            if (code == ErrorCode.UNAUTHORIZED.getCode()) {
                return ErrorCode.UNAUTHORIZED;
            }
            if (code == ErrorCode.FORBIDDEN.getCode()) {
                return ErrorCode.FORBIDDEN;
            }
            return ErrorCode.INTERNAL_ERROR;
        }
    }
}
