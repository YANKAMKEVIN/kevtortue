#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Lagune de la tortue, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Kémi, la tortue marine mascotte, en gros plan (mêmes couleurs que
ui/components/Mascot.kt) : pas de texte, lisible à 48 px. `--saison` ajoute la variante de fin d'année
(un foulard de pagne et une guirlande).
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#4A2B1A"
SKIN = "#7CC7A4"
SKIN_DARK = "#3F8F70"
SHELL = "#B07A3B"
SHELL_DARK = "#6E4620"
PLATE = "#E0AE62"
CHEEK = "#F28B78"
WATER = "#2C86BE"
WATER_DEEP = "#1B5F8E"
WATER_LIGHT = "#5BB4E0"
SAND = "#FBF1DE"


def kemi(saison: bool = False) -> str:
    """Le visage de Kémi dans un repère de 100 x 100 : la tête ronde, le haut de la carapace dessous."""
    shell = (
        f'<ellipse cx="50" cy="104" rx="46" ry="26" fill="{SHELL_DARK}"/>'
        f'<ellipse cx="50" cy="105" rx="42" ry="23" fill="{SHELL}"/>'
        f'<path d="M38 86L50 80L62 86L62 98H38Z" fill="{PLATE}" stroke="{SHELL_DARK}" stroke-width="1.600"/>'
        f'<circle cx="22" cy="94" r="7" fill="{PLATE}" stroke="{SHELL_DARK}" stroke-width="1.400"/>'
        f'<circle cx="78" cy="94" r="7" fill="{PLATE}" stroke="{SHELL_DARK}" stroke-width="1.400"/>'
    )
    head = (
        f'<circle cx="50" cy="50" r="36" fill="{SKIN_DARK}"/>'
        f'<circle cx="50" cy="50" r="33" fill="{SKIN}"/>'
        f'<circle cx="34" cy="27" r="3.600" fill="{SKIN_DARK}" opacity=".35"/>'
        f'<circle cx="63" cy="24" r="2.600" fill="{SKIN_DARK}" opacity=".35"/>'
        f'<circle cx="71" cy="33" r="2" fill="{SKIN_DARK}" opacity=".35"/>'
    )
    eyes = "".join(
        f'<circle cx="{x}" cy="46" r="10.500" fill="#fff"/><circle cx="{x}" cy="47" r="6.200" fill="{INK}"/>'
        f'<circle cx="{x - 2}" cy="44.600" r="2.100" fill="#fff"/>'
        f'<ellipse cx="{x + (x - 50) * 0.25}" cy="60" rx="6.500" ry="3.400" fill="{CHEEK}" opacity=".55"/>'
        for x in (35, 65)
    )
    mouth = f'<path d="M41 63Q50 73 59 63" stroke="{INK}" stroke-width="3.400" fill="none" stroke-linecap="round"/>'
    extra = ""
    if saison:
        extra = (
            '<path d="M16 34Q50 2 84 34L80 40Q50 18 20 40Z" fill="#C0263E"/>'
            '<path d="M22 34Q50 12 78 34" stroke="#FFC53D" stroke-width="2.400" fill="none" stroke-dasharray="4 4"/>'
            '<path d="M76 30Q92 22 88 10Q82 20 72 24Z" fill="#2F8A4C"/>'
            + "".join(
                f'<circle cx="{20 + i * 8.5}" cy="{80 + (2 if i % 2 else 0)}" r="2" fill="{c}"/>'
                for i, c in enumerate(("#FFC53D", "#C0263E", "#FFFBF3", "#2F8A4C", "#FFC53D", "#C0263E", "#FFFBF3", "#2F8A4C"))
            )
        )
    return shell + head + eyes + mouth + extra


def fond(shape: str) -> str:
    """Fond bleu lagune en dégradé, avec un halo clair derrière Kémi."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{WATER_LIGHT}"/><stop offset="1" stop-color="{WATER_DEEP}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Kémi centrée, à l'échelle [scale] du canevas (la carapace est coupée par le bord du cadre)."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{kemi(saison)}</g>'


def icone(saison: bool = False) -> str:
    clip = '<clipPath id="c"><rect width="100" height="100" rx="22"/></clipPath>'
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + clip + f'<g clip-path="url(#c)">{pose(0.86, saison, 6)}</g>')


def premier_plan() -> str:
    """Icône adaptative : Kémi dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Kémi seule, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein(inner_scale: float = 0.86) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    clip = '<clipPath id="c"><rect width="100" height="100"/></clipPath>'
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + clip + f'<g clip-path="url(#c)">{pose(inner_scale, dy=6)}</g>')


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, WATER)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((premier_plan(), round(108 * k), RES / f"mipmap-{name}/ic_launcher_foreground.webp"))
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    jobs.append((plein(), 1024, IOS / "AppIcon.appiconset/AppIcon-512@2x.png"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    jobs.append((icone(), 512, VITRINE / "icone-512.png"))
    jobs.append((icone(), 48, VITRINE / "icone-48.png"))
    jobs.append((icone(saison=True), 512, VITRINE / "icone-saison-512.png"))
    jobs.append((icone(saison=True), 48, VITRINE / "icone-saison-48.png"))
    rendre(jobs)
    print(f"{len(jobs)} images écrites")
