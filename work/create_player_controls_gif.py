from math import cos, exp, pi, sin, sqrt
from pathlib import Path

from PIL import Image, ImageDraw


WIDTH, HEIGHT, SCALE = 960, 300, 3
FRAME_COUNT, FRAME_MS = 96, 40
BACKGROUND = (32, 44, 54)
WHITE = (255, 255, 255)
OUTPUT = Path(__file__).with_name("iride-player-controls.gif")

PLAY_TO_PAUSE = [
    (
        [(0.20, 0.13), (0.53, 0.315), (0.53, 0.685), (0.20, 0.87)],
        [(0.21, 0.14), (0.39, 0.14), (0.39, 0.86), (0.21, 0.86)],
    ),
    (
        [(0.53, 0.315), (0.86, 0.5), (0.86, 0.5), (0.53, 0.685)],
        [(0.61, 0.14), (0.79, 0.14), (0.79, 0.86), (0.61, 0.86)],
    ),
]


def smooth(value):
    value = max(0.0, min(1.0, value))
    return value * value * (3.0 - 2.0 * value)


def spring_response(value):
    value = max(0.0, min(1.0, value))
    damping = 0.62
    frequency = sqrt(420.0)
    damped_frequency = frequency * sqrt(1.0 - damping * damping)
    time = value * 0.48
    response = 1.0 - exp(-damping * frequency * time) * (
        cos(damped_frequency * time)
        + damping / sqrt(1.0 - damping * damping) * sin(damped_frequency * time)
    )
    return response


def morph_progress(frame):
    if 12 <= frame < 24:
        return spring_response((frame - 12) / 12)
    if 72 <= frame < 84:
        return 1.0 - spring_response((frame - 72) / 12)
    return 1.0 if 24 <= frame < 72 else 0.0


def skip_progress(frame, start):
    if start <= frame < start + 12:
        return smooth((frame - start) / 12)
    return 1.0 if frame == start + 12 else 0.0


def draw_play_pause(draw, center, size, progress):
    cx, cy = center
    side = size * SCALE
    left = cx * SCALE - side / 2
    top = cy * SCALE - side / 2
    shape = max(0.0, min(1.0, progress))
    overshoot = 1.0 + 0.6 * abs(progress - shape)
    glyph_scale = (1.0 - 0.07 * sin(pi * shape)) * overshoot
    for start, end in PLAY_TO_PAUSE:
        points = []
        for (x0, y0), (x1, y1) in zip(start, end):
            x = x0 + (x1 - x0) * shape
            y = y0 + (y1 - y0) * shape
            points.append((cx * SCALE + (x - 0.5) * side * glyph_scale,
                           cy * SCALE + (y - 0.5) * side * glyph_scale))
        draw.polygon(points, fill=WHITE)


def draw_skip(draw, center, width, progress, reverse=False, lean=0.0, press=0.0):
    cx, cy = center
    canvas_width = width * SCALE
    canvas_height = canvas_width / 1.3
    glyph = Image.new("RGBA", (round(canvas_width), round(canvas_height)), (0, 0, 0, 0))
    glyph_draw = ImageDraw.Draw(glyph)
    head = 0.42 * canvas_width
    height = 0.6 * canvas_width
    start = (canvas_width - 2 * head) / 2
    shift = progress * head

    def arrow(left, scale, opacity):
        if scale <= 0.01 or opacity <= 0.01:
            return
        arrow_width = head * scale
        arrow_height = height * scale
        points = [
            (left, canvas_height / 2 - arrow_height / 2),
            (left + arrow_width, canvas_height / 2),
            (left, canvas_height / 2 + arrow_height / 2),
        ]
        glyph_draw.polygon(points, fill=(*WHITE, round(255 * opacity)))

    arrow(start, progress, progress)
    arrow(start + shift, 1.0, 1.0)
    arrow(start + head + shift, 1.0 - progress, 1.0 - progress)

    direction = -1 if reverse else 1
    if reverse:
        glyph = glyph.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    glyph = glyph.rotate(direction * 14.0 * lean, resample=Image.Resampling.BICUBIC)
    scale = 1.0 - 0.1 * press
    if scale != 1.0:
        glyph = glyph.resize((round(glyph.width * scale), round(glyph.height * scale)), Image.Resampling.LANCZOS)
    x = round(cx * SCALE - glyph.width / 2 + direction * 6.0 * SCALE * lean)
    y = round(cy * SCALE - glyph.height / 2)
    draw._image.alpha_composite(glyph, (x, y))


def skip_lean(frame, start):
    elapsed = frame - start
    if elapsed < 0 or elapsed >= 12:
        return 0.0, 0.0
    lean = exp(-0.45 * elapsed) * cos(1.05 * elapsed)
    press = exp(-0.7 * elapsed)
    return lean, press


frames = []
for index in range(FRAME_COUNT):
    canvas = Image.new("RGBA", (WIDTH * SCALE, HEIGHT * SCALE), (*BACKGROUND, 255))
    draw = ImageDraw.Draw(canvas, "RGBA")
    previous_lean, previous_press = skip_lean(index, 56)
    next_lean, next_press = skip_lean(index, 40)
    draw_skip(draw, (165, HEIGHT / 2), 128, skip_progress(index, 56), reverse=True,
              lean=previous_lean, press=previous_press)
    draw_play_pause(draw, (WIDTH / 2, HEIGHT / 2), 156, morph_progress(index))
    draw_skip(draw, (WIDTH - 165, HEIGHT / 2), 128, skip_progress(index, 40),
              lean=next_lean, press=next_press)
    canvas = canvas.resize((WIDTH, HEIGHT), Image.Resampling.LANCZOS)
    frames.append(canvas.convert("P", palette=Image.Palette.ADAPTIVE, colors=32))

frames[0].save(
    OUTPUT,
    save_all=True,
    append_images=frames[1:],
    duration=FRAME_MS,
    loop=0,
    disposal=2,
    optimize=True,
)
print(f"{OUTPUT} ({OUTPUT.stat().st_size} bytes, {FRAME_COUNT} frames)")
