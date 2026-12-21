# 青盾 AI 校园欺凌预警系统

面向校园场景的 AI 辅助预警与事件处置项目。设备上传音频后，通过语音识别和大模型分析疑似欺凌事件，结合视频分析、学生人脸匹配、实时通知与远程语音干预辅助工作人员处理。

## 主要功能

- 音频识别与语义分析：ASR 转写后，使用大模型分析疑似欺凌内容。
- 视频分析：通过 FFmpeg 提取关键帧，结合视觉模型进行辅助判断。
- 事件预警：预警分级、列表、详情、证据查看及处理记录。
- 实时通知与设备通信：WebSocket 推送预警、触发设备录制及播放干预音频。
- 学生人脸库：学生资料、人脸照片管理及匹配结果确认。
- 管理后台：监控看板、设备管理、用户角色、通知中心和事件报告。
- 设备模拟器：通过浏览器模拟设备交互。

## 技术栈与目录

- 后端：Java 21、Spring Boot 3.5、MyBatis-Plus、MySQL 8、Redis、WebSocket。
- 前端：Vue 3、Vite、Element Plus、Pinia、ECharts。
- AI 与媒体：阿里云 DashScope、语音识别、视觉模型、人脸检索、OSS、FFmpeg。

```text
ai_alert_boot/
  ai_alert_v1/       # Spring Boot 后端
  ai_alert_vue3/     # Vue 管理前端
项目文档/           # 架构和设计资料
商业计划书/         # 商业计划书与生成脚本
bp_assets/          # 商业计划书图表
```

## 本地运行

本仓库为当前项目文件的独立上传副本，不包含旧 Git 历史、上传素材、生成报告、依赖目录或编译产物。云服务凭据和本地密码已移除，原始本地项目不受影响。

1. 安装 Java 21、Maven、Node.js（版本以 `package.json` 为准）、MySQL 8、Redis 和 FFmpeg。
2. 阅读后端 `src/main/resources/db/init_database.sql` 后初始化开发数据库；已有数据库的增量变更参考 `database_changes.sql`。脚本含演示数据，请仅用于开发环境。
3. 为后端进程设置以下环境变量：

| 变量 | 用途 |
| --- | --- |
| `DB_USERNAME` | 数据库用户，默认 `root` |
| `DB_PASSWORD` | 数据库密码 |
| `DASHSCOPE_API_KEY` | DashScope API 密钥 |
| `ALIYUN_ACCESS_KEY_ID` | 阿里云 AccessKey ID |
| `ALIYUN_ACCESS_KEY_SECRET` | 阿里云 AccessKey Secret |
| `OSS_BUCKET_NAME` | OSS 存储桶名称 |
| `OSS_ENDPOINT` | OSS endpoint，默认上海区域 |
| `JWT_SECRET` | JWT 签名密钥，至少 32 字节的随机值 |
| `FFMPEG_PATH` | FFmpeg 可执行文件路径，默认 `ffmpeg` |

环境变量需要由操作系统或 IDE 注入；Spring Boot 不会自动加载根目录 `.env`。MySQL、Redis、云服务区域及人脸库名称等配置请按实际环境调整。

4. 在 `ai_alert_boot/ai_alert_v1/` 运行：

```bash
mvn spring-boot:run
```

后端默认端口为 8080，设备模拟器为 `http://localhost:8080/device-simulator.html`，API 文档为 `http://localhost:8080/doc.html`。

5. 在 `ai_alert_boot/ai_alert_vue3/` 运行：

```bash
npm ci
npm run dev
```

前端默认端口为 5174，通过开发代理访问后端。

## 实现说明

项目适合学习、课程设计和原型展示。AI 判断需要工作人员复核，不能替代人工处置。现有设计中用户密码以明文保存，生产部署前需要完善密码存储及相关防护。部分 AI 服务异常时会返回“未检测到霸凌”的结果，使用时需注意其可靠性边界。

本次上传未启动服务或验证云服务调用，运行效果取决于本地基础服务和云服务配置。
