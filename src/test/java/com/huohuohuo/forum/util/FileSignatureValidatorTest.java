package com.huohuohuo.forum.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSignatureValidatorTest {

    @Test
    void acceptsMatchingPngSignature() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});

        assertTrue(FileSignatureValidator.matches(file, "image/png"));
    }

    @Test
    void rejectsSpoofedImageContentType() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "payload.png", "image/png",
                "<script>alert(1)</script>".getBytes());

        assertFalse(FileSignatureValidator.matches(file, "image/png"));
    }
}
