package com.gengyibo.service.report;

import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.entity.AlertEvidence;
import com.gengyibo.mapper.AlertEventMapper;
import com.gengyibo.mapper.AlertEvidenceMapper;
import com.lowagie.text.*;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportGeneratorService {

    private final AlertEventMapper eventMapper;
    private final AlertEvidenceMapper evidenceMapper;

    /**
     * 生成事件 PDF 报告并返回文件路径
     */
    public String generateReport(Long eventId) {
        try {
            AlertEvent event = eventMapper.selectById(eventId);
            if (event == null) return null;

            // 确保目录存在
            String dirPath = "./uploads/reports/" + event.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            Files.createDirectories(Paths.get(dirPath));
            
            String filePath = dirPath + "/" + event.getEventNo() + ".pdf";
            
            // 创建文档并设置边距（左、右、上、下）
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, new FileOutputStream(filePath));
            document.open();

            // 设置中文字体
            BaseFont bfChinese = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
            Font titleFont = new Font(bfChinese, 18, Font.BOLD);
            Font contentFont = new Font(bfChinese, 12, Font.NORMAL);
            Font labelFont = new Font(bfChinese, 12, Font.BOLD);

            // 标题
            Paragraph title = new Paragraph("校园安全预警事件报告", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            // 基本信息
            addSection(document, "基本信息", labelFont, contentFont, 
                    "事件编号: " + event.getEventNo(),
                    "发生时间: " + event.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    "事发地点: " + event.getLocation(),
                    "设备名称: " + event.getDeviceCode(),
                    "严重等级: " + getLevelText(event.getSeverityLevel())
            );

            // AI 分析
            addSection(document, "AI 分析报告", labelFont, contentFont,
                    "事件类型: " + getEventTypeText(event.getEventType()),
                    "AI 置信度: " + event.getAiConfidence(),
                    "分级原因: " + (event.getGradingReason() != null ? event.getGradingReason() : "无"),
                    "详细分析: " + event.getAiAnalysis()
            );

            // 涉事学生
            if (event.getInvolvedStudents() != null) {
                addSection(document, "涉事学生信息", labelFont, contentFont,
                        "识别详情: " + event.getInvolvedStudents()
                );
            }

            // 证据列表
            List<AlertEvidence> evidences = evidenceMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AlertEvidence>()
                            .eq(AlertEvidence::getEventId, eventId)
            );
            
            StringBuilder evidenceStr = new StringBuilder();
            for (AlertEvidence e : evidences) {
                evidenceStr.append(String.format("- 类型:%s, 路径:%s\n", 
                        getEvidenceTypeText(e.getEvidenceType()), e.getFilePath()));
            }
            addSection(document, "证据链索引", labelFont, contentFont, evidenceStr.toString());

            document.close();
            
            // 更新数据库中的报告路径
            event.setReportPath(filePath);
            eventMapper.updateById(event);
            
            log.info("PDF 报告生成成功: {}", filePath);
            return filePath;

        } catch (Exception e) {
            log.error("生成 PDF 报告失败", e);
            throw new RuntimeException("报告生成失败");
        }
    }

    private void addSection(Document doc, String title, Font labelFont, Font contentFont, String... contents) throws DocumentException {
        Paragraph p = new Paragraph(title, labelFont);
        p.setSpacingBefore(15);
        p.setSpacingAfter(5);
        doc.add(p);
        
        for (String c : contents) {
            doc.add(new Paragraph(c, contentFont));
        }
    }

    private String getLevelText(Integer level) {
        return switch (level) {
            case 1 -> "低";
            case 2 -> "中";
            case 3 -> "高";
            default -> "未知";
        };
    }

    private String getEventTypeText(Integer type) {
        return switch (type) {
            case 1 -> "语音霸凌";
            case 2 -> "肢体冲突";
            default -> "其他异常";
        };
    }

    private String getEvidenceTypeText(Integer type) {
        return switch (type) {
            case 1 -> "音频";
            case 2 -> "视频";
            case 3 -> "截图";
            default -> "未知";
        };
    }
}
