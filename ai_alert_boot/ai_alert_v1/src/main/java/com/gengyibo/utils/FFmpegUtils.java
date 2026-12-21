package com.gengyibo.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * FFmpeg 工具类
 * 用于视频关键帧提取
 */
@Component
@Slf4j
public class FFmpegUtils {

    @Value("${ffmpeg.path:ffmpeg}")
    private String ffmpegPath;

    private boolean ffmpegAvailable = false;

    /**
     * 启动时检查 FFmpeg 是否可用
     */
    @PostConstruct
    public void checkFFmpeg() {
        try {
            ProcessBuilder pb = new ProcessBuilder(ffmpegPath, "-version");
            Process process = pb.start();
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                ffmpegAvailable = true;
                log.info("✅ FFmpeg 可用: {}", ffmpegPath);
                
                // 读取版本信息
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String versionLine = reader.readLine();
                if (versionLine != null) {
                    log.info("FFmpeg 版本: {}", versionLine);
                }
                reader.close();
            } else {
                log.error("❌ FFmpeg 不可用，请安装 FFmpeg 或配置 ffmpeg.path");
                log.error("Windows 用户请下载: https://ffmpeg.org/download.html");
                log.error("安装后将 ffmpeg.exe 添加到 PATH 或在 application.yaml 中配置完整路径");
            }
        } catch (Exception e) {
            log.error(" FFmpeg 检查失败: {}", e.getMessage());
            log.error("请确保 FFmpeg 已安装并配置正确");
        }
    }

    /**
     * 从视频中提取关键帧
     * 
     * @param videoFilePath 视频文件路径
     * @param outputDir 输出目录
     * @param maxFrames 最大帧数（默认10帧）
     * @return 提取的关键帧文件路径列表
     */
    public List<String> extractKeyFrames(String videoFilePath, String outputDir, int maxFrames) throws Exception {
        if (!ffmpegAvailable) {
            throw new RuntimeException("FFmpeg 不可用，请先安装 FFmpeg");
        }

        // 验证视频文件存在
        File videoFile = new File(videoFilePath);
        if (!videoFile.exists()) {
            throw new RuntimeException("视频文件不存在: " + videoFilePath);
        }

        // 创建输出目录
        File dir = new File(outputDir);
        if (!dir.exists()) {
            dir.mkdirs();
            log.info("创建输出目录: {}", outputDir);
        }

        // 生成输出文件名模板
        String outputPattern = Paths.get(outputDir, "frame_%03d.jpg").toString();

        // 计算 fps 参数：根据视频时长和最大帧数动态调整
        // 策略：均匀采样，确保覆盖整个视频
        double duration = getVideoDuration(videoFilePath);
        double fps = duration > 0 ? Math.min(maxFrames / duration, 1.0) : 1.0;

        log.info("开始提取关键帧 - 视频: {}, 时长: {}秒, FPS: {}, 最大帧数: {}", 
                videoFilePath, duration, fps, maxFrames);

        // 构建 FFmpeg 命令
        // -i: 输入文件
        // -vf fps=X: 每秒提取X帧
        // -vframes N: 最多提取N帧
        // -q:v 2: 图片质量（2为高质量，范围1-31）
        ProcessBuilder processBuilder = new ProcessBuilder(
                ffmpegPath,
                "-i", videoFilePath,
                "-vf", "fps=" + fps,
                "-vframes", String.valueOf(maxFrames),
                "-q:v", "2",
                "-y",  // 覆盖已存在的文件
                outputPattern
        );

        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();

        // 读取 FFmpeg 输出日志
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String line;
        StringBuilder output = new StringBuilder();
        while ((line = reader.readLine()) != null) {
            output.append(line).append("\n");
            log.debug("FFmpeg: {}", line);
        }
        reader.close();

        // 等待 FFmpeg 完成
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            log.error("FFmpeg 执行失败，退出码: {}", exitCode);
            log.error("FFmpeg 输出:\n{}", output.toString());
            throw new RuntimeException("FFmpeg 提取关键帧失败，退出码: " + exitCode);
        }

        // 收集生成的图片文件
        List<String> framePaths = new ArrayList<>();
        File[] jpgFiles = dir.listFiles((d, name) -> name.startsWith("frame_") && name.endsWith(".jpg"));
        if (jpgFiles != null) {
            for (File jpg : jpgFiles) {
                framePaths.add(jpg.getAbsolutePath());
            }
            // 按文件名排序
            framePaths.sort(String::compareTo);
        }

        log.info("✅ 成功提取 {} 个关键帧", framePaths.size());
        for (String framePath : framePaths) {
            log.debug("  - {}", framePath);
        }

        return framePaths;
    }

    /**
     * 从视频中提取关键帧（使用默认参数）
     * 
     * @param videoFilePath 视频文件路径
     * @param outputDir 输出目录
     * @return 提取的关键帧文件路径列表
     */
    public List<String> extractKeyFrames(String videoFilePath, String outputDir) throws Exception {
        return extractKeyFrames(videoFilePath, outputDir, 10);
    }

    /**
     * 获取视频时长（秒）
     */
    private double getVideoDuration(String videoFilePath) {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    ffmpegPath,
                    "-i", videoFilePath
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                // 查找 Duration: 00:00:30.50 格式
                if (line.contains("Duration:")) {
                    int start = line.indexOf("Duration:") + 10;
                    int end = line.indexOf(",", start);
                    if (end > start) {
                        String durationStr = line.substring(start, end).trim();
                        return parseDuration(durationStr);
                    }
                }
            }
            reader.close();
            process.waitFor();
        } catch (Exception e) {
            log.warn("获取视频时长失败: {}", e.getMessage());
        }
        return 0;
    }

    /**
     * 解析时长字符串 (HH:MM:SS.ms) 为秒数
     */
    private double parseDuration(String durationStr) {
        try {
            String[] parts = durationStr.split(":");
            if (parts.length == 3) {
                double hours = Double.parseDouble(parts[0]);
                double minutes = Double.parseDouble(parts[1]);
                double seconds = Double.parseDouble(parts[2]);
                return hours * 3600 + minutes * 60 + seconds;
            }
        } catch (Exception e) {
            log.warn("解析时长失败: {}", durationStr);
        }
        return 0;
    }

    /**
     * 删除临时关键帧文件
     */
    public void cleanupFrames(List<String> framePaths) {
        if (framePaths == null || framePaths.isEmpty()) {
            return;
        }

        for (String framePath : framePaths) {
            try {
                File file = new File(framePath);
                if (file.exists()) {
                    Files.delete(file.toPath());
                    log.debug("已删除临时文件: {}", framePath);
                }
            } catch (Exception e) {
                log.warn("删除临时文件失败: {}", framePath, e);
            }
        }
    }

    /**
     * 检查 FFmpeg 是否可用
     */
    public boolean isAvailable() {
        return ffmpegAvailable;
    }
    
    /**
     * 将视频转换为 mp4 格式
     * 
     * @param inputFilePath 输入视频文件路径
     * @param outputFilePath 输出视频文件路径
     * @return 转换后的视频文件路径
     */
    public String convertToMp4(String inputFilePath, String outputFilePath) throws Exception {
        if (!ffmpegAvailable) {
            throw new RuntimeException("FFmpeg 不可用，请先安装 FFmpeg");
        }
        
        File inputFile = new File(inputFilePath);
        if (!inputFile.exists()) {
            throw new RuntimeException("输入视频文件不存在: " + inputFilePath);
        }
        
        log.info("开始转换视频格式: {} -> {}", inputFilePath, outputFilePath);
        
        // 构建 FFmpeg 命令
        // -i: 输入文件
        // -c:v libx264: 使用 H.264 编码
        // -c:a aac: 使用 AAC 音频编码
        // -strict experimental: 允许实验性编码器
        // -y: 覆盖已存在的文件
        ProcessBuilder processBuilder = new ProcessBuilder(
                ffmpegPath,
                "-i", inputFilePath,
                "-c:v", "libx264",
                "-c:a", "aac",
                "-strict", "experimental",
                "-y",
                outputFilePath
        );
        
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();
        
        // 读取 FFmpeg 输出日志
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String line;
        StringBuilder output = new StringBuilder();
        while ((line = reader.readLine()) != null) {
            output.append(line).append("\n");
            log.debug("FFmpeg: {}", line);
        }
        reader.close();
        
        // 等待 FFmpeg 完成
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            log.error("FFmpeg 转换失败，退出码: {}", exitCode);
            log.error("FFmpeg 输出:\n{}", output.toString());
            throw new RuntimeException("FFmpeg 视频格式转换失败，退出码: " + exitCode);
        }
        
        // 验证输出文件
        File outputFile = new File(outputFilePath);
        if (!outputFile.exists() || outputFile.length() == 0) {
            throw new RuntimeException("视频格式转换失败，输出文件不存在或为空");
        }
        
        log.info("✅ 视频格式转换成功: {}", outputFilePath);
        return outputFilePath;
    }
    
    /**
     * 将视频转换为 mp4 格式（自动生成输出路径）
     * 
     * @param inputFilePath 输入视频文件路径
     * @return 转换后的视频文件路径
     */
    public String convertToMp4(String inputFilePath) throws Exception {
        // 自动生成输出路径：将扩展名改为 .mp4
        String outputFilePath = inputFilePath.replaceAll("\\.[^.]+$", ".mp4");
        return convertToMp4(inputFilePath, outputFilePath);
    }
}
