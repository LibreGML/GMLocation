
# -*- coding: utf-8 -*-
"""生成 GMLocation 各密度启动图标（雾蓝渐变底 + 白色地图定位针 + 轨道弧）。"""
from PIL import Image, ImageDraw
import os, math

BASE = 'app/src/main/res'
S = 4096  # 超采样画布

def lerp(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

def make_gradient(size, diag=True):
    """135° 对角渐变：左上 #EBF1FE → 中 #CFDDFB → 右下 #4B67B4"""
    small = Image.new('RGB', (256, 256))
    d = ImageDraw.Draw(small)
    c0, c1, c2 = (0xEB,0xF1,0xFE), (0xCF,0xDD,0xFB), (0x4B,0x67,0xB4)
    # 逐行插值（对角：按 (x+y) 归一）
    px = small.load()
    for y in range(256):
        for x in range(256):
            t = ((x + y) / 2.0) / 255.0
            if t < 0.5:
                col = lerp(c0, c1, t * 2)
            else:
                col = lerp(c1, c2, (t - 0.5) * 2)
            px[x, y] = tuple(int(v) for v in col)
    return small.resize((size, size), Image.BICUBIC).convert('RGBA')

def pin_geometry(cx, cy, h):
    """标准地图针：圆头 + 收窄针尖。
    返回 (多边形点集, 针心中心, 针心半径, 针尖y)。"""
    r = h * 0.27                  # 圆头半径
    head_cy = cy - h * 0.30        # 圆头中心
    tip_y = cy + h * 0.47          # 针尖

    pts = []
    # 上半圆：0° → 180°（右 → 顶 → 左），y 向上为减
    for deg in range(0, 181, 4):
        a = math.radians(deg)
        pts.append((cx + r * math.cos(a), head_cy - r * math.sin(a)))
    # 左腰 → 针尖 →（闭合回右腰）
    pts.append((cx, tip_y))
    return pts, (cx, head_cy), r * 0.42, tip_y

def draw_pin(d, cx, cy, h, color=(255, 255, 255)):
    pts, (hx, hy), hole_r, tip = pin_geometry(cx, cy, h)
    d.polygon(pts, fill=color + (255,))
    d.ellipse([hx - hole_r, hy - hole_r, hx + hole_r, hy + hole_r], fill=(0x4B, 0x67, 0xB4, 255))

def render(size, safe=1.0, circle=False, shadow=True, ring=True):
    img = make_gradient(size)
    ov = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)

    cx, cy = size / 2, size / 2
    h = size * 0.50 * safe

    # 轨道椭圆（梭的意象），压在针后面
    if ring:
        rx, ry = h * 0.70, h * 0.30
        w = max(2, int(size * 0.011))
        d.ellipse([cx - rx, cy - ry * 0.15, cx + rx, cy + ry * 1.45],
                  outline=(255, 255, 255, 95), width=w)

    # 投影
    if shadow:
        d.ellipse([cx - h * 0.22, cy + h * 0.40, cx + h * 0.22, cy + h * 0.55],
                  fill=(11, 21, 45, 45))

    draw_pin(d, cx, cy, h)
    img = Image.alpha_composite(img, ov)

    if circle:
        mask = Image.new('L', (size, size), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, size - 1, size - 1], fill=255)
        img.putalpha(mask)
    return img

def render_foreground(size):
    """自适应图标前景：透明底，内容限制在 66/108 安全区。"""
    ov = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    cx, cy = size / 2, size / 2
    h = size * 0.50 * (66 / 108)

    rx, ry = h * 0.70, h * 0.30
    w = max(2, int(size * 0.010))
    d.ellipse([cx - rx, cy - ry * 0.15, cx + rx, cy + ry * 1.45],
              outline=(255, 255, 255, 90), width=w)

    draw_pin(d, cx, cy, h)
    return ov

densities = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}
for name, px in densities.items():
    out = os.path.join(BASE, 'mipmap-' + name)
    os.makedirs(out, exist_ok=True)
    render(S).resize((px, px), Image.LANCZOS).save(os.path.join(out, 'ic_launcher.png'))
    render(S, circle=True).resize((px, px), Image.LANCZOS).save(os.path.join(out, 'ic_launcher_round.png'))
    fg_px = int(px * 108 / 48)
    render_foreground(S).resize((fg_px, fg_px), Image.LANCZOS).save(
        os.path.join(out, 'ic_launcher_foreground.png'))

render(S).resize((512, 512), Image.LANCZOS).save(os.path.join(BASE, 'ic_launcher-playstore.png'))
print('generated')
