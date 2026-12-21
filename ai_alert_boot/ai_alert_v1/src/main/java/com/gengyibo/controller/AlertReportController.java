package com.gengyibo.controller;

import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.report.ReportGeneratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;

@Tag(name = "预警报告管理", description = "事件报告生成与下载")
@RestController
@RequestMapping("/api/alert/report")
@RequiredArgsConstructor
public class AlertReportController {

    private final ReportGeneratorService reportGeneratorService;

    @Operation(summary = "获取/生成事件报告")
    @GetMapping("/{eventId}")
    public ResponseEntity<Resource> getReport(@PathVariable Long eventId) {
        try {
            String filePath = reportGeneratorService.generateReport(eventId);
            if (filePath == null) {
                return ResponseEntity.notFound().build();
            }

            File file = new File(filePath);
            Resource resource = new FileSystemResource(file);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getName() + "\"")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
