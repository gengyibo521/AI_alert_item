package com.gengyibo.controller;

import com.gengyibo.dao.entity.AlertEvidence;
import com.gengyibo.mapper.AlertEvidenceMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;

/**
 * 文件管理控制器
 */
@Tag(name = "文件管理", description = "文件预览和下载接口")
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final AlertEvidenceMapper alertEvidenceMapper;

    @Operation(summary = "预览证据文件")
    @GetMapping("/preview/{evidenceId}")
    public ResponseEntity<Resource> previewEvidence(@PathVariable Long evidenceId) {
        try {
            AlertEvidence evidence = alertEvidenceMapper.selectById(evidenceId);
            if (evidence == null) {
                log.warn("证据不存在，ID: {}", evidenceId);
                return ResponseEntity.notFound().build();
            }

            String filePath = evidence.getFilePath();
            log.info("预览文件，证据ID: {}, 数据库路径: {}", evidenceId, filePath);
            
            // 转换为绝对路径
            File file;
            if (filePath.startsWith("/uploads/")) {
                // 相对路径，转换为绝对路径
                String absolutePath = System.getProperty("user.dir") + filePath;
                file = new File(absolutePath);
                log.info("转换为绝对路径: {}", absolutePath);
            } else if (filePath.startsWith(".")) {
                // 以.开头的相对路径
                file = new File(filePath).getAbsoluteFile();
                log.info("转换为绝对路径: {}", file.getAbsolutePath());
            } else {
                // 已经是绝对路径
                file = new File(filePath);
            }
            
            if (!file.exists()) {
                log.error("文件不存在: {}, 绝对路径: {}", filePath, file.getAbsolutePath());
                return ResponseEntity.notFound().build();
            }

            Resource resource = new FileSystemResource(file);

            // 根据文件类型设置Content-Type
            MediaType mediaType = getMediaTypeByEvidenceType(evidence.getEvidenceType());
            
            // 根据文件扩展名设置更准确的MediaType
            String fileName = file.getName().toLowerCase();
            if (fileName.endsWith(".webm") || fileName.endsWith(".ogg")) {
                if (evidence.getEvidenceType() == 1) {
                    mediaType = MediaType.parseMediaType("audio/webm");
                } else {
                    mediaType = MediaType.parseMediaType("video/webm");
                }
            } else if (fileName.endsWith(".m4a")) {
                mediaType = MediaType.parseMediaType("audio/mp4");
            }

            log.info("文件预览成功: {}, 类型: {}", file.getName(), mediaType);
            
            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getName() + "\"")
                    .header(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*")
                    .body(resource);
        } catch (Exception e) {
            log.error("预览文件失败，证据ID: {}", evidenceId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据证据类型获取MediaType
     */
    private MediaType getMediaTypeByEvidenceType(Integer evidenceType) {
        if (evidenceType == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        
        switch (evidenceType) {
            case 1: // 音频
                return MediaType.parseMediaType("audio/mpeg");
            case 2: // 视频
                return MediaType.parseMediaType("video/mp4");
            case 3: // 图片
                return MediaType.IMAGE_JPEG;
            default:
                return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
