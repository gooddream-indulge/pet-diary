/*
package com.hmdp.utils;

import com.hmdp.dto.UserDTO;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

*/
/**
 * 压测模式专用拦截器：
 * 从请求头注入最小用户信息，避免每次请求访问 Redis 刷新 token。
 *//*

public class PerfUserInjectInterceptor implements HandlerInterceptor {

    private static final String USER_ID_HEADER = "x-user-id";
    private static final String NICK_NAME_HEADER = "x-user-nick";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String userIdText = request.getHeader(USER_ID_HEADER);
        if (userIdText == null || userIdText.trim().isEmpty()) {
            return true;
        }
        try {
            UserDTO userDTO = new UserDTO();
            userDTO.setId(Long.valueOf(userIdText.trim()));
            String nickName = request.getHeader(NICK_NAME_HEADER);
            userDTO.setNickName((nickName == null || nickName.trim().isEmpty()) ? "perf-user" : nickName.trim());
            UserHolder.saveUser(userDTO);
        } catch (NumberFormatException ignored) {
            // 非法 userId 交给 LoginInterceptor 返回 401，避免在压测时抛异常影响统计。
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserHolder.removeUser();
    }
}

*/
