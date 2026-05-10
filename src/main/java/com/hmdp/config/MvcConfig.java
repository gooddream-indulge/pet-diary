package com.hmdp.config;

import com.hmdp.utils.LoginInterceptor;
import com.hmdp.utils.RefreshTokenInterceptor;
import com.hmdp.utils.UserHolder;
import com.hmdp.dto.UserDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Configuration
@EnableAspectJAutoProxy(exposeProxy = true)
public class MvcConfig implements WebMvcConfigurer {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Value("${hmdp.perf.skip-token-refresh:false}")
    private boolean skipTokenRefresh;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        /*// perf-a 场景：用请求头注入用户，避免每次请求都访问 Redis 刷新 token。
        if (skipTokenRefresh) {
            registry.addInterceptor(new PerfUserInjectInterceptor()).addPathPatterns("/**").order(0);
        } else {
            // 生产默认：基于 token 从 Redis 读取用户并续期。
            registry.addInterceptor(new RefreshTokenInterceptor(stringRedisTemplate)).addPathPatterns("/**").order(0);
        }*/

        registry.addInterceptor(new RefreshTokenInterceptor(stringRedisTemplate)).addPathPatterns("/**").order(0);

        // 登录拦截器
        registry.addInterceptor(new LoginInterceptor())
                .excludePathPatterns(
                        "/shop/**",
                        "/voucher/**",
                        "/shop-type/**",
                        "/upload/**",
                        "/blog/hot",
                        "/user/code",
                        "/user/login"
                ).order(1);
    }


    //压测时用的拦截器，直接从请求头注入用户信息，避免每次请求都访问 Redis 刷新 token。
    private static class PerfUserInjectInterceptor implements HandlerInterceptor {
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
                // 非法 userId 交给 LoginInterceptor 返回 401。
            }
            return true;
        }

        @Override
        public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
            UserHolder.removeUser();
        }
    }
}
