package com.xingyun.training.product.application.config;

import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;

/**
 * <p> @description 登录上下文持有器：只负责 ThreadLocal 存取，UserContext 本身是 account 值对象。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public final class UserContextHolder {

    /** 当前线程登录上下文 */
    private static final ThreadLocal<UserContext> HOLDER = new ThreadLocal<>();

    private UserContextHolder() {
    }

    /**
     * 写入当前线程登录上下文。
     */
    public static void set(UserContext userContext) {
        HOLDER.set(userContext);
    }

    /**
     * 读取当前线程登录上下文。
     */
    public static UserContext get() {
        return HOLDER.get();
    }

    /**
     * 清理当前线程登录上下文，避免线程复用串号。
     */
    public static void clear() {
        HOLDER.remove();
    }
}
