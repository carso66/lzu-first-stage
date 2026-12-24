package com.xingyun.training.product.application.security;

import com.xingyun.training.product.common.model.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * <p> @description 内部接口角色拦截器：/internal/** 仅允许 BUYER 或 SELLER 角色访问。
 *
 * @author : 训练项目组
 * @date : 2026-12-24
 **/
@Component
public class InternalRoleInterceptor implements HandlerInterceptor {

    private static final String ROLE_BUYER = "BUYER";
    private static final String ROLE_SELLER = "SELLER";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        LoginUser loginUser = UserContext.get();
        String role = loginUser == null ? null : loginUser.getRole();
        if (ROLE_BUYER.equals(role) || ROLE_SELLER.equals(role)) {
            return true;
        }
        writeForbidden(response);
        return false;
    }

    private void writeForbidden(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":403,\"message\":\"无权限\",\"data\":null}");
    }
}
