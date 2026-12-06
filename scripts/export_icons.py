"""Export the owner-approved icon sizes; requires Pillow only for regeneration."""
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[1]
destination = root / "assets" / "icons" / "exported"
destination.mkdir(parents=True, exist_ok=True)
for name, sizes in (("extension", (16, 32, 48, 128, 320)), ("favicon", (16, 32, 48))):
    with Image.open(root / "assets" / "icons" / f"{name}.png") as source:
        image = source.convert("RGBA")
        for size in sizes:
            target = destination / f"{name}-{size}.png"
            image.resize((size, size), Image.Resampling.LANCZOS).save(target, optimize=True)
            print(f"{target.relative_to(root)}: {target.stat().st_size} bytes")
