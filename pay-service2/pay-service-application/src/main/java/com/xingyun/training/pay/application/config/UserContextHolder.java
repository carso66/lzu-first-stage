package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;

/**
 * <p> @description 通过 ThreadLocal 保存当前请求的领域登录上下文。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public final class UserContextHolder {

    private static final String BUYER_ROLE = "BUYER";

    /** 当前线程的登录上下文 */
    private static final ThreadLocal<UserContext> HOLDER = new ThreadLocal<>();

    private UserContextHolder() {
    }

    /** 写入当前请求的登录上下文。 */
    public static void set(UserContext context) {
        HOLDER.set(context);
    }

    /** 读取当前请求的登录上下文。 */
    public static UserContext get() {
        return HOLDER.get();
    }

    /** 读取当前买家的登录上下文，区分未登录与角色不符。 */
    public static UserContext requireBuyer() {
        UserContext context = get();
        if (context == null || context.getAccountId() == null || context.getAccountId() <= 0) {
            throw new BizException(PayServiceErrorCode.UNAUTHORIZED);
        }
        if (!BUYER_ROLE.equals(context.getRole())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        return context;
    }

    /** 在请求完成后清理当前线程，防止身份串用。 */
    public static void clear() {
        HOLDER.remove();
    }
}
