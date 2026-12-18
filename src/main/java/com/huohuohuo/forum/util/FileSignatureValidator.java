package com.huohuohuo.forum.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

public final class FileSignatureValidator {

    private FileSignatureValidator() {
    }

    public static boolean matches(MultipartFile file, String contentType) throws IOException {
        if (file == null || contentType == null) {
            return false;
        }
        String type = contentType.toLowerCase(Locale.ROOT);
        try (BufferedInputStream input = new BufferedInputStream(file.getInputStream())) {
            input.mark(16);
            byte[] header = input.readNBytes(16);
            input.reset();
            return switch (type) {
                case "image/jpeg" -> startsWith(header, 0xFF, 0xD8, 0xFF);
                case "image/png" -> startsWith(header, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
                case "image/gif" -> ascii(header, 0, "GIF87a") || ascii(header, 0, "GIF89a");
                case "image/webp" -> ascii(header, 0, "RIFF") && ascii(header, 8, "WEBP");
                case "video/mp4", "video/quicktime" -> ascii(header, 4, "ftyp");
                case "video/webm" -> startsWith(header, 0x1A, 0x45, 0xDF, 0xA3);
                default -> false;
            };
        }
    }

    private static boolean startsWith(byte[] source, int... expected) {
        if (source.length < expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((source[i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean ascii(byte[] source, int offset, String expected) {
        if (source.length < offset + expected.length()) {
            return false;
        }
        return new String(Arrays.copyOfRange(source, offset, offset + expected.length()),
                StandardCharsets.US_ASCII).equals(expected);
    }
}
