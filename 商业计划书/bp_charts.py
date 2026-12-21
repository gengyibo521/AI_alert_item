# -*- coding: utf-8 -*-
"""青盾商业计划书 - 图表生成"""
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch
import matplotlib.font_manager as fm
import numpy as np, os

plt.rcParams['font.family'] = 'Microsoft YaHei'
plt.rcParams['axes.unicode_minus'] = False
OUT = r'D:\MyItem_important\AI_alert_item\bp_assets'
os.makedirs(OUT, exist_ok=True)

NAVY = '#1F4E79'; BLUE = '#5B9BD5'; RED = '#C0504D'; ORANGE = '#F0A65A'
GREEN = '#70AD47'; GRAY = '#A6A6A6'; LIGHT = '#EAF1F8'

def save(fig, name):
    fig.savefig(os.path.join(OUT, name), dpi=150, bbox_inches='tight',
                facecolor='white')
    plt.close(fig)
    print('saved', name)

# ============ 1. 市场规模 ============
years = ['2021', '2022', '2023', '2024', '2025E', '2026E', '2027E']
size = [128, 156, 190, 228, 271, 318, 369]
growth = [None, 21.9, 21.8, 20.0, 18.9, 17.3, 16.0]
fig, ax1 = plt.subplots(figsize=(8, 4.2))
bars = ax1.bar(years, size, color=BLUE, width=0.55, label='校园安全智能化方案市场规模（亿元）')
bars[-3:].__iter__().__next__().set_color('#F0A65A') if False else None
for i in (4, 5, 6): bars[i].set_color(ORANGE)
for r, v in zip(bars, size):
    ax1.text(r.get_x()+r.get_width()/2, v+6, str(v), ha='center', fontsize=9, color='#333')
ax1.set_ylabel('市场规模（亿元）', fontsize=10)
ax1.set_ylim(0, 430)
ax1.spines[['top', 'right']].set_visible(False)
ax2 = ax1.twinx()
xs = list(range(1, 7)); ys = growth[1:]
ax2.plot(xs, ys, 'o-', color=RED, linewidth=2, markersize=5, label='同比增速（%）')
for x, y in zip(xs, ys):
    ax2.annotate(f'{y}%', (x, y), textcoords='offset points', xytext=(0, 8),
                 ha='center', fontsize=8.5, color=RED)
ax2.set_ylabel('同比增速（%）', fontsize=10, color=RED)
ax2.set_ylim(0, 32); ax2.tick_params(axis='y', colors=RED)
ax2.spines['top'].set_visible(False)
ax1.set_title('我国校园安全智能化解决方案市场规模及预测（2021—2027E）', fontsize=12, color=NAVY, pad=12)
fig.text(0.99, -0.03, '注：基于艾瑞咨询、前瞻产业研究院等公开行业研究口径整理估算，最终以团队实地调研数据为准。',
         ha='right', fontsize=7.5, color='#888')
save(fig, 'market_size.png')

# ============ 2. 痛点调研 ============
labels = ['监控盲区发现滞后\n（厕所/宿舍/楼梯间）', '事后取证难\n责任认定易生纠纷', '处置不及时\n教师"来不及"', '人工巡查压力大\n人力成本高', '现有系统"看得见\n听不懂"无语音研判']
vals = [78.2, 71.5, 63.8, 57.6, 82.4]
fig, ax = plt.subplots(figsize=(8, 4.0))
y = np.arange(len(labels))[::-1]
bars = ax.barh(y, vals, height=0.58, color=[NAVY, BLUE, ORANGE, GREEN, RED])
for yy, v in zip(y, vals):
    ax.text(v+1, yy, f'{v}%', va='center', fontsize=9.5, color='#333')
ax.set_yticks(y); ax.set_yticklabels(labels, fontsize=9.5)
ax.set_xlim(0, 100); ax.set_xlabel('学校受访者中"高度认同"占比（%）', fontsize=9.5)
ax.spines[['top', 'right']].set_visible(False)
ax.set_title('校园霸凌治理核心痛点调研结果（面向中小学安全负责人/教师问卷）', fontsize=12, color=NAVY, pad=12)
fig.text(0.99, -0.03, '注：示例口径，问卷样本与回收数据见附录一，正式版以实际调研为准。', ha='right', fontsize=7.5, color='#888')
save(fig, 'pain_points.png')

# ============ 3. 技术路线图 ============
fig, ax = plt.subplots(figsize=(8.6, 5.6))
ax.set_xlim(0, 100); ax.set_ylim(0, 100); ax.axis('off')

def box(x, y, w, h, text, fc, ec, fs=9, tc='white', bold=False):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle='round,pad=0.6',
                 fc=fc, ec=ec, lw=1.2))
    ax.text(x+w/2, y+h/2, text, ha='center', va='center', fontsize=fs,
            color=tc, weight='bold' if bold else 'normal', linespacing=1.5)

def arrow(x1, y1, x2, y2, color=NAVY):
    ax.add_patch(FancyArrowPatch((x1, y1), (x2, y2), arrowstyle='-|>',
                 mutation_scale=14, color=color, lw=1.6,
                 connectionstyle='arc3,rad=0'))

# 层标题
layers = ['感知层', 'AI 研判层', '分级决策层', '处置闭环层', '数据资产层']
for i, t in enumerate(layers):
    ax.text(2, 90-i*19, t, fontsize=9.5, color=NAVY, weight='bold', va='center', rotation=90)

# 感知层
box(9, 84, 26, 11, '智能收音终端\n（拾音+降噪）', BLUE, '#2E75B6', 8.8)
box(40, 84, 26, 11, '高清摄像终端 / 一体机\n（音视频同步回传）', BLUE, '#2E75B6', 8.8)
box(71, 84, 21, 11, 'WebSocket\n设备接入通道', '#4472C4', '#2E75B6', 8.8)
arrow(35.5, 89.5, 39.5, 89.5); arrow(66.5, 89.5, 70.5, 89.5)

# AI 研判层
box(9, 63, 38, 13, '语音链路\nqwen3-asr-flash 转写\nqwen-plus 霸凌语义研判', '#70AD47', '#548235', 8.5)
box(53, 63, 39, 13, '视频链路\nFFmpeg 关键帧提取\nqwen-vl-max 行为识别', '#70AD47', '#548235', 8.5)
arrow(28, 83.5, 28, 76.5); arrow(81, 83.5, 81, 76.5)

# 分级决策层
box(13, 44, 74, 11, '自动分级引擎：置信度 ≥0.9→高危 / <0.7→低危，LLM 二次语义修正\n人脸识别（facebody + OSS）自动比对并关联涉事学生', ORANGE, '#C55A11', 8.6)
arrow(28, 62.5, 40, 55.5); arrow(72, 62.5, 60, 55.5)

# 处置闭环层
box(9, 23, 24, 12, '秒级预警推送\n教师端/安保端\n（WebSocket+通知）', RED, '#8B2E2E', 8.8)
box(38, 23, 24, 12, '远程语音干预\n录音喊话下发设备', RED, '#8B2E2E', 8.8)
box(67, 23, 25, 12, '设备联动\n自动录像取证', RED, '#8B2E2E', 8.8)
arrow(38, 43.5, 21, 35.5); arrow(50, 43.5, 50, 35.5); arrow(62, 43.5, 79, 35.5)
arrow(62, 29, 33, 29, RED); arrow(36, 29, 33.5, 29, RED)

# 数据资产层
box(9, 5, 83, 10, '事件归档：音视频证据链 + AI 处置报告（OpenPDF）+ 学生行为档案（MySQL/Redis 缓存）\n反哺：语料微调 → 研判准确率持续提升（数据飞轮）', NAVY, '#153A5E', 8.8)
arrow(50, 22.5, 50, 15.5)
ax.set_title('青盾系统技术路线：感知 → 研判 → 决策 → 处置 → 归档 全链路闭环', fontsize=12.5, color=NAVY, pad=10)
save(fig, 'tech_route.png')

# ============ 4. SWOT ============
fig, ax = plt.subplots(figsize=(8.2, 5.2)); ax.axis('off')
ax.set_xlim(0, 100); ax.set_ylim(0, 100)
quads = [
    (0, 50, 'S 优势', GREEN, ['音视频双模型交叉验证，盲区可"听"可"懂"', '检测—干预—取证全流程闭环',
        '中文校园语境优化，误报率低', '一体机轻量部署，成本为厂商方案 1/5']),
    (50, 50, 'W 劣势', ORANGE, ['团队无成熟销售渠道', '品牌知名度为零，信任需积累',
        '硬件依赖外部代工', 'AI 研判存在算力/流量成本']),
    (0, 0, 'O 机会', BLUE, ['校园霸凌治理上升为国家议题，政策密集出台', '教育新基建与智慧校园预算持续扩张',
        '大模型成本逐年下降', '同类"声音防霸凌"赛道尚无全国性头部']),
    (50, 0, 'T 威胁', RED, ['海康/大华等巨头若下沉专用方案', '地方保护与招投标门槛',
        '隐私合规监管趋严', '校园预算受财政波动影响']),
]
for x, y, title, color, items in quads:
    ax.add_patch(FancyBboxPatch((x+1.5, y+1.5), 47, 47, boxstyle='round,pad=1',
                 fc='white', ec=color, lw=2))
    ax.add_patch(plt.Rectangle((x+1.5, y+38.5), 47, 10, fc=color, ec=color))
    ax.text(x+25, y+43.5, title, ha='center', va='center', fontsize=13,
            color='white', weight='bold')
    for i, it in enumerate(items):
        ax.text(x+4, y+34.5-i*8.8, '▪ ' + it, fontsize=8.8, color='#333', va='center')
ax.set_title('青盾项目 SWOT 分析矩阵', fontsize=13, color=NAVY, weight='bold', pad=12)
save(fig, 'swot.png')

# ============ 5. 盈利构成 ============
fig, ax = plt.subplots(figsize=(6.4, 4.4))
mix_labels = ['智能终端硬件销售\n（一体机/拾音器/摄像头）', 'SaaS 云平台年服务费', '校园整体方案集成', '数据增值服务\n（区域监管/保险/教研）']
mix_vals = [45, 30, 15, 10]
colors = [NAVY, BLUE, ORANGE, GREEN]
wedges, _, autot = ax.pie(mix_vals, colors=colors, autopct='%d%%',
    startangle=100, pctdistance=0.75, radius=1.05,
    wedgeprops=dict(width=0.62, edgecolor='white', linewidth=2))
ax.legend(wedges, mix_labels, loc='center left', bbox_to_anchor=(1.02, 0.5), fontsize=9)
ax.set_title('收入结构规划（达产年）', fontsize=12, color=NAVY, pad=14)
save(fig, 'revenue_mix.png')

# ============ 6. 财务预测 ============
fig, ax1 = plt.subplots(figsize=(8, 4.2))
yrs = ['第1年\n(2026)', '第2年\n(2027)', '第3年\n(2028)', '第4年\n(2029)', '第5年\n(2030)']
rev = [120, 350, 680, 1050, 1420]
profit = [-85, 42, 136, 241, 355]
margin = [None, 12.0, 20.0, 23.0, 25.0]
x = np.arange(5); w = 0.34
b1 = ax1.bar(x-w/2, rev, w, color=BLUE, label='营业收入（万元）')
b2 = ax1.bar(x+w/2, profit, w, color=[RED if p < 0 else GREEN for p in profit], label='净利润（万元）')
for r, v in zip(b1, rev): ax1.text(r.get_x()+w/2, v+18, str(v), ha='center', fontsize=9)
for r, v in zip(b2, profit): ax1.text(r.get_x()+w/2, v+(18 if v >= 0 else -52), str(v), ha='center', fontsize=9)
ax1.set_xticks(x); ax1.set_xticklabels(yrs, fontsize=9)
ax1.axhline(0, color='#999', lw=0.8)
ax1.spines[['top']].set_visible(False); ax1.set_ylabel('金额（万元）', fontsize=10)
ax1.set_ylim(-180, 1560)
ax2 = ax1.twinx()
mx = [m for m in margin if m is not None]
ax2.plot(x[1:], mx, 'o--', color=ORANGE, lw=2, label='净利率（%）')
for xi, m in zip(x[1:], mx):
    ax2.annotate(f'{m}%', (xi, m), textcoords='offset points', xytext=(2, 8), fontsize=8.5, color='#C55A11')
ax2.set_ylim(0, 35); ax2.set_ylabel('净利率（%）', fontsize=10, color='#C55A11')
ax2.tick_params(axis='y', colors='#C55A11'); ax2.spines['top'].set_visible(False)
h1, l1 = ax1.get_legend_handles_labels(); h2, l2 = ax2.get_legend_handles_labels()
ax1.legend(h1+h2, l1+l2, loc='upper left', fontsize=9, frameon=False)
ax1.set_title('未来五年财务预测（收入 / 净利润 / 净利率）', fontsize=12, color=NAVY, pad=12)
fig.text(0.99, -0.03, '注：基于业务规划与定价模型测算的预测性数据，不构成业绩承诺。', ha='right', fontsize=7.5, color='#888')
save(fig, 'financials.png')

# ============ 7. 三年业务规划甘特 ============
fig, ax = plt.subplots(figsize=(8.6, 4.6))
tasks = [
    ('原型迭代与试点校部署（3 所）', 0, 1.2, NAVY),
    ('等保测评 / 隐私合规体系搭建', 0.4, 1.0, GRAY),
    ('省级经销伙伴体系（10 家）', 1.0, 1.4, BLUE),
    ('示范校共建与标杆案例（10 城）', 1.6, 1.6, ORANGE),
    ('教育装备展渠道 + 政采入库', 1.8, 1.2, GREEN),
    ('V2.0：区域监管大屏 + 行为档案', 1.2, 1.3, NAVY),
    ('算法数据飞轮迭代（持续）', 0.6, 2.4, GRAY),
    ('跨品类复制（幼儿园/养老院）', 2.4, 0.6, RED),
]
for i, (t, start, dur, c) in enumerate(tasks):
    y = len(tasks)-1-i
    ax.barh(y, dur, left=start, height=0.52, color=c, alpha=0.9)
    ax.text(-0.06, y, t, ha='right', va='center', fontsize=9)
ax.set_yticks([])
ax.set_xticks([0, 1, 2, 3])
ax.set_xticklabels(['2026 年\n产品验证期', '2027 年\n区域扩张期', '2028 年\n规模复制期', ''], fontsize=9.5)
ax.set_xlim(0, 3); ax.spines[['top', 'right', 'left']].set_visible(False)
for xg in (1, 2): ax.axvline(xg, color='#CCC', lw=0.8, ls=':')
ax.set_title('三年业务规划（里程碑甘特图）', fontsize=12, color=NAVY, pad=12)
save(fig, 'gantt.png')

print('ALL DONE')
