package com.prmplatform.parqhub.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Every /admin address needs a signed-in admin, including the ones that only return or change data. */
@Configuration
public class AdminLoginCheck implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                var session = request.getSession(false);
                if (session != null && session.getAttribute("loggedInAdmin") != null) {
                    return true;
                }
                boolean page = "GET".equals(request.getMethod()) && !request.getRequestURI().contains("/api/");
                if (page) {
                    response.sendRedirect(request.getContextPath() + "/admin/login");
                } else {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                }
                return false;
            }
        }).addPathPatterns("/admin", "/admin/**").excludePathPatterns("/admin/login", "/admin/register", "/admin/logout");
    }
}
