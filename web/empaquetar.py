"""
Mete el CSS y las imagenes DENTRO del index.html, para poder subir
un unico archivo a cualquier sitio y que funcione igual.

Uso:  python empaquetar.py
Sale: dist/index.html   (autocontenido, se puede subir solo)
"""

import base64
import pathlib
import re

AQUI = pathlib.Path(__file__).parent
DESTINO = AQUI / "dist"


def como_datos(ruta, tipo):
    """Convierte un archivo en una URL de datos base64."""
    crudo = (AQUI / ruta).read_bytes()
    return f"data:{tipo};base64," + base64.b64encode(crudo).decode()


def main():
    html = (AQUI / "index.html").read_text(encoding="utf-8")
    css = (AQUI / "styles.css").read_text(encoding="utf-8")

    # 1. El CSS pasa de enlace a bloque <style>
    html = html.replace(
        '<link rel="stylesheet" href="styles.css">',
        "<style>\n" + css + "\n</style>",
    )

    # 2. Las imagenes se incrustan como datos
    imagenes = {
        "logo-tukuman.png": "image/png",
        "qr-pedidos.svg": "image/svg+xml",
    }

    for nombre, tipo in imagenes.items():
        html = html.replace(f'"{nombre}"', f'"{como_datos(nombre, tipo)}"')

    # 3. Comprobar que no quede ninguna referencia externa suelta
    sueltas = [
        r for r in re.findall(r'(?:src|href)="([^"#][^"]*)"', html)
        if not r.startswith(("http", "data:", "mailto", "//"))
    ]

    DESTINO.mkdir(exist_ok=True)
    salida = DESTINO / "index.html"
    salida.write_text(html, encoding="utf-8")

    print("Generado:", salida)
    print("Tamano:  ", round(salida.stat().st_size / 1024), "KB")

    if sueltas:
        print("AVISO, quedan referencias externas:", sueltas)
    else:
        print("Sin referencias externas: se puede subir este archivo solo.")


if __name__ == "__main__":
    main()
