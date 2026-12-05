#!/usr/bin/env bash
# Publica la carpeta web/ (landing + sistema web) en GitHub Pages.
#
# Copia lo que hay en web/ a la rama gh-pages y la sube. No toca la rama
# en la que se esta trabajando ni los cambios sin confirmar.
#
# Uso, desde cualquier carpeta del repositorio (Git Bash en Windows):
#     bash web/publicar.sh
#     bash web/publicar.sh "Mensaje del commit"

set -euo pipefail

raiz="$(git rev-parse --show-toplevel)"
cd "$raiz"

mensaje="${1:-Publico la web ($(date '+%Y-%m-%d %H:%M'))}"
temporal="$(mktemp -d)"

limpiar() {
    git -C "$raiz" worktree remove --force "$temporal" 2>/dev/null || rm -rf "$temporal"
}
trap limpiar EXIT

# La rama gh-pages solo guarda el sitio publicado. La primera vez se crea
# vacia, sin la historia del proyecto
if git ls-remote --exit-code --heads origin gh-pages >/dev/null 2>&1; then
    git fetch --quiet origin gh-pages
    git worktree add --quiet -B gh-pages "$temporal" origin/gh-pages
else
    git worktree add --quiet --orphan -b gh-pages "$temporal"
fi

# Se reemplaza todo por la version actual de web/, sin las herramientas
find "$temporal" -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +
cp -R web/. "$temporal"/
rm -f "$temporal/DESPLIEGUE.md" "$temporal/generar-qr.py" "$temporal/publicar.sh"

# Sin esto GitHub pasa el sitio por Jekyll, que es mas lento y no hace falta
touch "$temporal/.nojekyll"

cd "$temporal"
git add --all

if git diff --cached --quiet; then
    echo "No hay cambios que publicar."
    exit 0
fi

git commit --quiet -m "$mensaje"
git push --quiet origin gh-pages

# https://github.com/usuario/repo(.git) -> https://usuario.github.io/repo/
remoto="$(git -C "$raiz" remote get-url origin)"
sitio="$(echo "$remoto" | sed -E 's#.*github\.com[:/]([^/]+)/([^/.]+)(\.git)?$#https://\1.github.io/\2/#')"

echo "Publicado. En uno o dos minutos estará en:"
echo "    Landing: $sitio"
echo "    Sistema: ${sitio}app/"
