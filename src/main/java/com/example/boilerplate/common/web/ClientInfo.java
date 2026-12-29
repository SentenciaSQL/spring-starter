package com.example.boilerplate.common.web;

import com.example.boilerplate.common.util.Texts;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Network metadata of the calling client. The address comes from the servlet container;
 * configure {@code server.forward-headers-strategy} when running behind a trusted proxy.
 */
public record ClientInfo(String ipAddress, String userAgent) {

    private static final ClientInfo NONE = new ClientInfo(null, null);

    public static ClientInfo from(HttpServletRequest request) {
        return new ClientInfo(
                Texts.truncate(request.getRemoteAddr(), 45),
                Texts.truncate(request.getHeader(HttpHeaders.USER_AGENT), 512));
    }

    public static ClientInfo current() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? from(attributes.getRequest())
                : NONE;
    }
}
