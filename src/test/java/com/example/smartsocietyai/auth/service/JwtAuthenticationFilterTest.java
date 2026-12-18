package com.example.smartsocietyai.auth.service;

import com.example.smartsocietyai.security.CustomUserDetailsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private final JwtService jwtService = mock(JwtService.class);
    private final CustomUserDetailsService userDetailsService = mock(CustomUserDetailsService.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void continuesWhenAuthorizationHeaderIsAbsent() throws Exception {
        MockHttpServletRequest request = request();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertEquals(200, response.getStatus());
        verifyNoInteractions(jwtService, userDetailsService);
    }

    @Test
    void rejectsMalformedAuthorizationHeader() throws Exception {
        MockHttpServletRequest request = request();
        request.addHeader("Authorization", "Basic abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(401, response.getStatus());
        verifyNoInteractions(jwtService, userDetailsService);
    }

    @Test
    void rejectsInvalidBearerTokenInsteadOfContinuingAnonymously() throws Exception {
        MockHttpServletRequest request = request();
        request.addHeader("Authorization", "Bearer invalid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtService.extractEmail("invalid")).thenThrow(new IllegalArgumentException("bad token"));

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(401, response.getStatus());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void authenticatesEnabledUserWithValidToken() throws Exception {
        MockHttpServletRequest request = request();
        request.addHeader("Authorization", "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        UserDetails user = User.withUsername("resident@example.com").password("unused")
                .authorities("ROLE_USER").build();
        when(jwtService.extractEmail("valid-token")).thenReturn("resident@example.com");
        when(jwtService.isTokenValid("valid-token", "resident@example.com")).thenReturn(true);
        when(userDetailsService.loadUserByUsername("resident@example.com")).thenReturn(user);

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(200, response.getStatus());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        verify(userDetailsService).loadUserByUsername("resident@example.com");
    }

    @Test
    void rejectsDisabledUser() throws Exception {
        MockHttpServletRequest request = request();
        request.addHeader("Authorization", "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        UserDetails disabledUser = User.withUsername("resident@example.com").password("unused")
                .authorities("ROLE_USER").disabled(true).build();
        when(jwtService.extractEmail("valid-token")).thenReturn("resident@example.com");
        when(jwtService.isTokenValid("valid-token", "resident@example.com")).thenReturn(true);
        when(userDetailsService.loadUserByUsername("resident@example.com")).thenReturn(disabledUser);

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(401, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setServletPath("/api/private");
        return request;
    }
}
