package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.util.FileSignatureValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping("/upload")
@Slf4j
public class FileUploadController {

    // 上传目录
    private static final String UPLOAD_DIR = "uploads";

    // 扩展名由服务端按 Content-Type 决定，不信任客户端文件名，
    // 否则可上传 evil.html / evil.svg 并通过 /api/uploads/** 访问形成存储型 XSS
    private static final Map<String, String> IMAGE_EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/gif", ".gif",
            "image/webp", ".webp");

    private static final Map<String, String> VIDEO_EXTENSIONS = Map.of(
            "video/mp4", ".mp4",
            "video/webm", ".webm",
            "video/quicktime", ".mov");

    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !IMAGE_EXTENSIONS.containsKey(contentType)) {
                return Result.error("只支持JPG、PNG、GIF、WEBP格式的图片");
            }
            if (!FileSignatureValidator.matches(file, contentType)) {
                return Result.error("图片文件内容与格式不匹配");
            }

            // 验证文件大小（10MB）
            if (file.getSize() > 10 * 1024 * 1024) {
                return Result.error("图片大小不能超过10MB");
            }

            // 生成文件名
            String extension = IMAGE_EXTENSIONS.get(contentType);
            String newFilename = UUID.randomUUID().toString() + extension;

            // 创建目录结构: uploads/2024/01/
            String datePath = new SimpleDateFormat("yyyy/MM").format(new Date());
            String relativePath = datePath + "/" + newFilename;
            
            // 获取项目根目录的绝对路径，避免Tomcat使用临时目录作为相对路径的起点
            String userDir = System.getProperty("user.dir");
            Path path = Paths.get(userDir, UPLOAD_DIR, relativePath).toAbsolutePath();
            
            Files.createDirectories(path.getParent());
            try (BufferedInputStream input = new BufferedInputStream(file.getInputStream())) {
                Files.copy(input, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            // 返回访问URL
            Map<String, String> result = new HashMap<>();
            result.put("url", "/api/uploads/" + relativePath);
            result.put("filename", newFilename);

            return Result.success(result);

        } catch (IOException e) {
            log.error("文件上传失败", e);
            return Result.error("图片上传失败");
        }
    }

    @PostMapping("/video")
    public Result<Map<String, String>> uploadVideo(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !VIDEO_EXTENSIONS.containsKey(contentType)) {
                return Result.error("只支持MP4、WEBM等格式的视频");
            }
            if (!FileSignatureValidator.matches(file, contentType)) {
                return Result.error("视频文件内容与格式不匹配");
            }

            // 验证文件大小（100MB）
            if (file.getSize() > 100 * 1024 * 1024) {
                return Result.error("视频大小不能超过100MB");
            }

            // 生成文件名
            String extension = VIDEO_EXTENSIONS.get(contentType);
            String newFilename = UUID.randomUUID().toString() + extension;

            // 创建目录结构: uploads/2024/01/
            String datePath = new SimpleDateFormat("yyyy/MM").format(new Date());
            String relativePath = datePath + "/video_" + newFilename;
            
            // 获取项目根目录的绝对路径，避免Tomcat使用临时目录作为相对路径的起点
            String userDir = System.getProperty("user.dir");
            Path path = Paths.get(userDir, UPLOAD_DIR, relativePath).toAbsolutePath();
            
            Files.createDirectories(path.getParent());
            try (BufferedInputStream input = new BufferedInputStream(file.getInputStream())) {
                Files.copy(input, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            // 返回访问URL
            Map<String, String> result = new HashMap<>();
            result.put("url", "/api/uploads/" + relativePath);
            result.put("filename", newFilename);

            return Result.success(result);

        } catch (IOException e) {
            log.error("视频上传失败", e);
            return Result.error("视频上传失败");
        }
    }

    @PostMapping("/avatar")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");

            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !IMAGE_EXTENSIONS.containsKey(contentType)) {
                return Result.error("只支持JPG、PNG、GIF、WEBP格式的图片");
            }
            if (!FileSignatureValidator.matches(file, contentType)) {
                return Result.error("图片文件内容与格式不匹配");
            }

            // 验证文件大小（5MB）
            if (file.getSize() > 5 * 1024 * 1024) {
                return Result.error("头像大小不能超过5MB");
            }

            // 生成文件名
            String newFilename = "avatar_" + userId + "_" + System.currentTimeMillis() + IMAGE_EXTENSIONS.get(contentType);

            // 创建目录
            String relativePath = "avatars/" + newFilename;
            
            // 获取项目根目录的绝对路径，避免Tomcat使用临时目录作为相对路径的起点
            String userDir = System.getProperty("user.dir");
            Path path = Paths.get(userDir, UPLOAD_DIR, relativePath).toAbsolutePath();
            
            Files.createDirectories(path.getParent());
            try (BufferedInputStream input = new BufferedInputStream(file.getInputStream())) {
                Files.copy(input, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            // 返回访问URL
            Map<String, String> result = new HashMap<>();
            result.put("url", "/api/uploads/" + relativePath);

            return Result.success(result);

        } catch (IOException e) {
            log.error("头像上传失败", e);
            return Result.error("头像上传失败");
        }
    }
}
