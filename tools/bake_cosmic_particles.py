#!/usr/bin/env python3
"""Bakes the starfield into the cosmic particle textures, for when the custom end-portal shader can't run.

The cosmic particles normally draw with a custom shader (assets/arbalests/shaders/core/rendertype_end_cutout.fsh)
that fills every exactly-black pixel of the particle texture with a layered starfield. Shader packs (Iris) replace
that shader, and some Minecraft versions can't use it at all, so the mod can switch those particles to baked copies:
the same textures with the starfield painted into the black pixels, using the same layers and colours as the shader.

The originals stay where they are (they are still the masks the shader reads); the baked copies are written to
textures/particle/baked/<name>.png. Run this again after editing a cosmic texture:

    python3 tools/bake_cosmic_particles.py

Needs Pillow (pip install pillow).
"""
import json
import math
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/arbalests"
PARTICLE_TEXTURES = ASSETS / "textures/particle"
BAKED = PARTICLE_TEXTURES / "baked"
ITEM_TEXTURES = ASSETS / "textures/item"

# Item textures drawn with the cosmic shader (their baked copies go to textures/item/baked)
COSMIC_ITEMS = [
    "cosmic_disc",
]

# Particle definitions whose particles are "cosmic" (ArbParticle#isCosmic returns true for them)
COSMIC_PARTICLES = [
    "cosmic_angular_boom",
    "cosmic_boom",
    "cosmic_disc_trail",
    "cosmic_expanding_boom",
    "cosmic_resting_ring",
    "cosmic_ring",
    "cosmic_spark",
    "cosmic_resting_spark",
    "cosmic_mark",
    "cosmic_strike",
    "return_cosmic_flash",
    "ender_gust",
    "ender_trail",
    "small_cosmic_boom",
]

# Same palette as COLORS in rendertype_end_cutout.fsh
COLORS = [
    (0.022087, 0.098399, 0.110818),
    (0.011892, 0.095924, 0.089485),
    (0.027636, 0.101689, 0.100326),
    (0.046564, 0.109883, 0.114838),
    (0.064901, 0.117696, 0.097189),
    (0.063761, 0.086895, 0.123646),
    (0.084817, 0.111994, 0.166380),
    (0.097489, 0.154120, 0.091064),
    (0.0, 0.921568, 0.811764),  # water light green
    (0.106152, 0.131144, 0.195191),
    (0.878431, 0.0, 0.690196),  # pink
    (0.097721, 0.110188, 0.187229),
    (0.572549, 0.039215, 1.0),  # purple
    (0.133516, 0.138278, 0.148582),
    (0.458823, 0.921568, 0.0),  # light green
    (0.196766, 0.142899, 0.214696),
]
LAYERS = 15  # EndPortalLayers

# The shader's first layer is vanilla's end_sky texture times COLORS[0]. That texture belongs to Mojang, so it is
# not baked in; its average colour times COLORS[0] is used as a flat base instead (it is nearly black either way).
BASE = (2.55 / 255, 8.63 / 255, 17.27 / 255)

# How many starfield units one texture pixel covers: keeps the star density the same on 32 and 64 pixel textures.
UNITS_PER_PIXEL = 0.35 / 64


def is_mask(pixel):
    """Pixels the shader replaces: visible and (almost exactly) black, as in the shader's 0.01 threshold."""
    r, g, b, a = pixel
    return a > 0 and r < 0.01 * 255 and g < 0.01 * 255 and b < 0.01 * 255


def layer_uv(u, v, layer):
    """end_portal_layer() from the shader at GameTime 0: scale/translate, offset, rotate, scale."""
    u, v = u * 0.5 + 0.25, v * 0.5 + 0.25
    u += 17.0 / layer
    v += 0.0  # (2 + layer / 1.5) * GameTime * 1.5 with GameTime = 0
    angle = math.radians((layer * layer * 4321.0 + layer * 9.0) * 2.0)
    c, s = math.cos(angle), math.sin(angle)
    scale = (4.5 - layer / 4.0) * 2.0
    return scale * (c * u - s * v), scale * (s * u + c * v)


def sample(image, u, v):
    w, h = image.size
    return image.getpixel((int(math.floor(u * w)) % w, int(math.floor(v * h)) % h))


def bake(texture, stars):
    out = texture.copy()
    for y in range(texture.height):
        for x in range(texture.width):
            pixel = texture.getpixel((x, y))
            if not is_mask(pixel):
                continue
            u, v = x * UNITS_PER_PIXEL, y * UNITS_PER_PIXEL
            color = list(BASE)
            for i in range(LAYERS):
                star = sample(stars, *layer_uv(u, v, i + 1))
                for k in range(3):
                    color[k] += star[k] / 255 * COLORS[i][k]
            out.putpixel((x, y), tuple(min(255, round(c * 255)) for c in color) + (pixel[3],))
    return out


def main():
    stars = Image.open(PARTICLE_TEXTURES / "white_stars.png").convert("RGBA")
    BAKED.mkdir(exist_ok=True)
    names = []
    for particle in COSMIC_PARTICLES:
        definition = json.loads((ASSETS / "particles" / f"{particle}.json").read_text())
        names += [t.split(":", 1)[-1] for t in definition["textures"]]
    for name in sorted(set(names)):
        source = PARTICLE_TEXTURES / f"{name}.png"
        bake(Image.open(source).convert("RGBA"), stars).save(BAKED / f"{name}.png")
        print(f"baked {source.relative_to(ASSETS)}")
    (ITEM_TEXTURES / "baked").mkdir(exist_ok=True)
    for name in COSMIC_ITEMS:
        source = ITEM_TEXTURES / f"{name}.png"
        bake(Image.open(source).convert("RGBA"), stars).save(ITEM_TEXTURES / "baked" / f"{name}.png")
        print(f"baked {source.relative_to(ASSETS)}")


if __name__ == "__main__":
    main()
