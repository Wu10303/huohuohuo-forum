package com.huohuohuo.forum.service;

import com.huohuohuo.forum.dto.LoginRequest;
import com.huohuohuo.forum.dto.RegisterRequest;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.SensitiveWordFilter;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private SensitiveWordFilter sensitiveWordFilter;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeAll
    static void configureJwt() {
        System.setProperty("forum.jwt.secret", "a".repeat(64));
    }

    @BeforeEach
    void setUp() {
        authService = new AuthService(userMapper, sensitiveWordFilter, passwordEncoder);
    }

    @Test
    void registerUsesBcrypt() {
        RegisterRequest request = registerRequest();
        when(userMapper.findByUsername(request.getUsername())).thenReturn(null);
        when(sensitiveWordFilter.mask(request.getNickname())).thenReturn(request.getNickname());

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertTrue(passwordEncoder.matches(request.getPassword(), captor.getValue().getPassword()));
        assertEquals("", captor.getValue().getSalt());
    }

    @Test
    void legacyPasswordIsUpgradedAfterSuccessfulLogin() {
        User user = activeUser();
        user.setSalt("legacy");
        user.setPassword(DigestUtils.md5Hex("StrongPass1" + user.getSalt()));
        when(userMapper.findByUsername("alice")).thenReturn(user);

        authService.login(loginRequest());

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userMapper).updatePassword(eq(user.getId()), hash.capture(), eq(""));
        assertTrue(passwordEncoder.matches("StrongPass1", hash.getValue()));
    }

    @Test
    void wrongPasswordIsRejected() {
        User user = activeUser();
        user.setPassword(passwordEncoder.encode("StrongPass1"));
        when(userMapper.findByUsername("alice")).thenReturn(user);

        LoginRequest request = loginRequest();
        request.setPassword("WrongPass1");
        assertThrows(RuntimeException.class, () -> authService.login(request));
    }

    @Test
    void weakNewPasswordIsRejected() {
        assertThrows(RuntimeException.class,
                () -> authService.updatePassword(1L, "StrongPass1", "123456"));
    }

    private RegisterRequest registerRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice");
        request.setPassword("StrongPass1");
        request.setNickname("Alice");
        return request;
    }

    private LoginRequest loginRequest() {
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("StrongPass1");
        return request;
    }

    private User activeUser() {
        return new User()
                .setId(1L)
                .setUsername("alice")
                .setStatus(1);
    }
}
