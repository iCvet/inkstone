"""生成演示占位图（D-Q3，T-003）。

种子 db/seed/demo/R__demo_02_product.sql 中 sys_file 的 24 张商品图（public/demo/pXXX-N.jpg，1600×1200）
及其缩略图（public/demo/thumb/pXXX-N_800.jpg、_400.jpg，api/system.md 4.4 的 800px / 400px 宽 JPEG 缩略图：铺白、不放大、质量 0.82）。

图片为程序生成的抽象石纹底色 + 「演示占位图」字样，不含任何第三方作品（C-05：虚构 / 自有版权）。
固定随机种子，重复运行得到相同的画面；文件 sha256 由部署时的 install.sh 按实际内容回填数据库，
因此不同机器上字体或编码器差异导致的字节差别不影响部署。

用法（仓库根目录，需要 Pillow）：python deploy/demo-assets/tools/generate_placeholders.py
"""

from __future__ import annotations

import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT_DIR = Path(__file__).resolve().parent.parent / "public" / "demo"
WIDTH, HEIGHT = 1600, 1200
THUMB_WIDTHS = (800, 400)

# 与种子 sys_file 的存储键一一对应：商品编号 → 图片张数，以及画面上显示的品类（不写具体商品名，避免与种子文案耦合）
PRODUCTS: dict[int, tuple[int, str]] = {
    101: (3, "砚"),
    102: (3, "砚"),
    103: (3, "砚"),
    104: (3, "摆件"),
    105: (3, "摆件"),
    106: (3, "摆件"),
    107: (1, "砚"),
    201: (1, "砚"),
    202: (1, "茶盘"),
    203: (3, "茶盘"),
}

# 石色调色板（端石紫、歙石青黑、乌金石黑）
PALETTES = [
    ((74, 52, 66), (112, 84, 98)),
    ((46, 54, 60), (88, 100, 106)),
    ((30, 30, 34), (70, 70, 76)),
]

FONT_CANDIDATES = [
    "C:/Windows/Fonts/msyh.ttc",
    "C:/Windows/Fonts/simhei.ttf",
    "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
]


def load_font(size: int) -> ImageFont.ImageFont:
    for path in FONT_CANDIDATES:
        if Path(path).exists():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def stone_background(rng: random.Random, palette: tuple[tuple[int, int, int], tuple[int, int, int]]) -> Image.Image:
    """低频噪声放大 + 模糊，得到类似石材的柔和纹理（压缩后体积小）。"""
    dark, light = palette
    small = Image.new("L", (32, 24))
    small.putdata([rng.randint(0, 255) for _ in range(32 * 24)])
    mask = small.resize((WIDTH, HEIGHT), Image.Resampling.BICUBIC).filter(ImageFilter.GaussianBlur(40))
    return Image.composite(Image.new("RGB", (WIDTH, HEIGHT), light), Image.new("RGB", (WIDTH, HEIGHT), dark), mask)


def draw_label(img: Image.Image, code: str, category: str, index: int, total: int) -> None:
    draw = ImageDraw.Draw(img)
    # 中央一块浅色「砚面 / 盘面」示意
    draw.rounded_rectangle((360, 260, 1240, 940), radius=120, outline=(214, 200, 176), width=6)
    title = load_font(96)
    sub = load_font(48)
    small = load_font(36)
    draw.text((WIDTH / 2, 520), "演示占位图", font=title, fill=(236, 228, 212), anchor="mm")
    draw.text((WIDTH / 2, 640), f"{category} · {code}（{index}/{total}）", font=sub, fill=(214, 200, 176), anchor="mm")
    draw.text(
        (WIDTH / 2, 1100),
        "INKSTONE MALL DEMO · 非实物照片 · 仅供演示",
        font=small,
        fill=(190, 180, 166),
        anchor="mm",
    )


def main() -> None:
    (OUT_DIR / "thumb").mkdir(parents=True, exist_ok=True)
    count = 0
    for product_id, (total, category) in PRODUCTS.items():
        for index in range(1, total + 1):
            name = f"p{product_id}-{index}"
            rng = random.Random(product_id * 10 + index)
            img = stone_background(rng, PALETTES[(product_id + index) % len(PALETTES)])
            draw_label(img, f"p{product_id}", category, index, total)
            img.save(OUT_DIR / f"{name}.jpg", "JPEG", quality=82, optimize=True, progressive=True)
            for width in THUMB_WIDTHS:
                thumb = img.resize((width, width * HEIGHT // WIDTH), Image.Resampling.LANCZOS)
                canvas = Image.new("RGB", thumb.size, (255, 255, 255))  # 铺白（原图无透明通道，保持与服务端一致）
                canvas.paste(thumb)
                canvas.save(OUT_DIR / "thumb" / f"{name}_{width}.jpg", "JPEG", quality=82, optimize=True)
            count += 1
    print(f"generated {count} images into {OUT_DIR}")


if __name__ == "__main__":
    main()
