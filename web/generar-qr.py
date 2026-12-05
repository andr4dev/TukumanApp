"""
Genera el QR de pedidos del Tukuman Resto-Bar.

IMPORTANTE: el QR codifica una URL fija. Si cambia el dominio hay que volver
a generarlo, porque los codigos impresos en las mesas dejarian de servir.

Uso:
    python generar-qr.py                          # usa la URL por defecto
    python generar-qr.py https://mi-dominio.com   # usa otra URL

Requiere: pip install segno
"""

import sys
import segno

# Direccion publicada en GitHub Pages. Si el sitio se muda a otro dominio,
# cambiarla aqui y volver a imprimir los codigos de las mesas
URL_POR_DEFECTO = "https://andr4dev.github.io/TukumanApp/#pedidos"

# Naranja del logo del local
NARANJA = "#F36B21"


def main():
    url = sys.argv[1] if len(sys.argv) > 1 else URL_POR_DEFECTO

    # error='h' corrige hasta el 30% del codigo: aguanta que la mesa se raye,
    # se moje o le caiga salsa encima, que es lo que va a pasar
    qr = segno.make(url, error="h")

    # SVG para la web: pesa poco y no se pixela al ampliarlo
    qr.save("qr-pedidos.svg", scale=10, border=2, dark=NARANJA, light=None)

    # PNG grande para mandar a imprimir los codigos de las mesas
    qr.save("qr-pedidos-impresion.png", scale=40, border=4, dark="#000000", light="#FFFFFF")

    print("QR generado para:", url)
    print("  qr-pedidos.svg            -> para la pagina web")
    print("  qr-pedidos-impresion.png  -> para imprimir y pegar en las mesas")


if __name__ == "__main__":
    main()
