package com.huohuohuo.forum.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class UserSerializationTest {

    @Test
    void contactDetailsAreNotSerialized() throws Exception {
        User user = new User()
                .setId(1L)
                .setUsername("alice")
                .setEmail("alice@example.com")
                .setPhone("13800000000")
                .setPassword("secret")
                .setSalt("secret");

        String json = new ObjectMapper().writeValueAsString(user);

        assertFalse(json.contains("alice@example.com"));
        assertFalse(json.contains("13800000000"));
        assertFalse(json.contains("secret"));
    }
}
