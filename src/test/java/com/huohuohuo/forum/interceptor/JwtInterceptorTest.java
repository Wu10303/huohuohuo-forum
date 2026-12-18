package com.huohuohuo.forum.interceptor;

import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.service.UserPresenceService;
import com.huohuohuo.forum.util.JwtUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtInterceptorTest {

    @Mock
    private UserPresenceService userPresenceService;

    @Mock
    private UserMapper userMapper;

    @BeforeAll
    static void configureJwt() {
        System.setProperty("forum.jwt.secret", "a".repeat(64));
    }

    @Test
    void disabledUserIsRejectedEvenWithValidToken() throws Exception {
        User user = new User().setId(1L).setStatus(0);
        when(userMapper.findById(1L)).thenReturn(user);
        JwtInterceptor interceptor = new JwtInterceptor(userPresenceService, userMapper);
        MockHttpServletRequest request = protectedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean result = interceptor.preHandle(request, response, new Object());

        assertFalse(result);
        assertEquals(401, response.getStatus());
    }

    @Test
    void activeUserIsAccepted() throws Exception {
        User user = new User().setId(1L).setStatus(1);
        when(userMapper.findById(1L)).thenReturn(user);
        JwtInterceptor interceptor = new JwtInterceptor(userPresenceService, userMapper);
        MockHttpServletRequest request = protectedRequest();

        boolean result = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertTrue(result);
        assertEquals(1L, request.getAttribute("userId"));
    }

    private MockHttpServletRequest protectedRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/notification/list");
        request.addHeader("Authorization", "Bearer " + JwtUtil.generateToken(1L, "alice"));
        return request;
    }
}
