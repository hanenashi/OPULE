"""Generate small synthetic native-OPU test files locally; never upload anything.

Requires Pillow for image files. AVIF/WebP and ffmpeg availability are reported;
missing codecs/tools are not installed. Outputs stay under ignored .local/.
"""
from pathlib import Path
import os
import shutil
import subprocess
from zipfile import ZipFile

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / '.local' / 'staged-opuguts-fixtures'


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    alpha = Image.new('RGBA', (800, 600), (255, 0, 0, 0))
    ImageDraw.Draw(alpha).rectangle((200, 150, 600, 450), fill=(255, 0, 0, 128))
    alpha.save(OUTPUT / 'alpha.png')
    for extension, options in [('webp', {'lossless': True}), ('avif', {})]:
        try:
            alpha.save(OUTPUT / f'alpha.{extension}', **options)
            print(f'Prepared alpha.{extension}')
        except (KeyError, OSError):
            print(f'SKIP alpha.{extension}: codec unavailable')
    frames = [Image.new('RGB', (800, 600), color) for color in ('red', 'blue')]
    for extension in ('gif', 'webp'):
        try:
            frames[0].save(
                OUTPUT / f'animated.{extension}', save_all=True,
                append_images=frames[1:], duration=300, loop=0,
            )
            print(f'Prepared animated.{extension}')
        except (KeyError, OSError):
            print(f'SKIP animated.{extension}: codec unavailable')
    for directory, size, color in [('one', (80, 60), 'red'), ('two', (120, 90), 'blue')]:
        target = OUTPUT / directory
        target.mkdir(exist_ok=True)
        Image.new('RGB', size, color).save(target / 'same.png')
    (OUTPUT / 'corrupt.png').write_bytes(b'OPULE synthetic invalid PNG; not image data\n')
    (OUTPUT / 'vector.svg').write_text(
        '<svg xmlns="http://www.w3.org/2000/svg" width="100" height="60">'
        '<rect width="100" height="60" fill="blue"/></svg>', encoding='utf-8',
    )
    with ZipFile(OUTPUT / 'archive.zip', 'w') as archive:
        archive.writestr('OPULE-AUDIT.txt', 'Synthetic test fixture. No user data.\n')
    ffmpeg = shutil.which('ffmpeg')
    if ffmpeg:
        video = OUTPUT / 'video.mp4'
        if not video.exists():
            subprocess.run(
                [ffmpeg, '-hide_banner', '-loglevel', 'error', '-f', 'lavfi', '-i',
                 'color=c=blue:s=64x64:d=1', '-an', '-c:v', 'libx264', '-pix_fmt',
                 'yuv420p', '-movflags', '+faststart', '-n', str(video)],
                check=True,
                creationflags=subprocess.CREATE_NO_WINDOW if os.name == 'nt' else 0,
            )
        print('Prepared video.mp4')
    else:
        print('SKIP video.mp4: ffmpeg unavailable')
    print(f'Fixtures: {OUTPUT}')
    print('No network calls, uploads, credentials or application changes')


if __name__ == '__main__':
    main()
