// Graficos del inicio y de los reportes, hechos con HTML y CSS en vez de
// una libreria: son dos formas sencillas y asi no se carga nada extra.
//
// Una sola serie por grafico, en el naranja de la marca. Cada barra
// muestra su valor al pasar el mouse o al llegar con el teclado, y debajo
// va una tabla oculta para lectores de pantalla

import { esc, soles } from "./ui.js";

// Redondea el maximo hacia arriba a un numero "limpio" (1, 2, 2.5, 5, 10...)
// para que las guias del eje caigan en valores faciles de leer
function techo(maximo) {

    if (maximo <= 0) return 1;

    const potencia = Math.pow(10, Math.floor(Math.log10(maximo)));
    const fraccion = maximo / potencia;

    const paso = fraccion <= 1 ? 1
        : fraccion <= 2 ? 2
            : fraccion <= 2.5 ? 2.5
                : fraccion <= 5 ? 5
                    : 10;

    return paso * potencia;
}

function montoCorto(valor) {
    if (valor >= 1000) {
        const miles = valor / 1000;
        return `S/ ${Number.isInteger(miles) ? miles : miles.toFixed(1)}k`;
    }
    return `S/ ${Math.round(valor)}`;
}

// datos: [{ etiqueta, sub, valor, detalle, destacar }]
export function barrasVerticales(datos, { titulo, formato = soles, eje = montoCorto } = {}) {

    const maximo = techo(Math.max(0, ...datos.map((d) => d.valor)));

    const columnas = datos.map((d) => {

        const alto = d.valor > 0 ? Math.max(1.5, (d.valor / maximo) * 100) : 0;
        const descripcion = `${d.etiqueta} ${d.sub || ""}: ${formato(d.valor)}${d.detalle ? ", " + d.detalle : ""}`;

        return `
            <div class="gb-col ${d.destacar ? "destacada" : ""}" tabindex="0"
                 data-tip="${esc(descripcion)}" aria-label="${esc(descripcion)}">
                ${d.destacar && d.valor > 0
                    ? `<span class="gb-directo" style="bottom:calc(${alto}% + 6px)">${esc(formato(d.valor))}</span>`
                    : ""}
                <span class="gb-barra" style="height:${alto}%"></span>
            </div>`;
    }).join("");

    const etiquetas = datos.map((d) =>
        `<span class="${d.destacar ? "destacada" : ""}">${esc(d.etiqueta)}${d.sub ? `<small>${esc(d.sub)}</small>` : ""}</span>`,
    ).join("");

    const filas = datos.map((d) =>
        `<tr><th scope="row">${esc(d.etiqueta)} ${esc(d.sub || "")}</th><td>${esc(formato(d.valor))}</td><td>${esc(d.detalle || "")}</td></tr>`,
    ).join("");

    return `
        <figure class="grafico-barras">
            <div class="gb-area">
                <div class="gb-guias" aria-hidden="true">
                    <span style="bottom:100%"><em>${esc(eje(maximo))}</em></span>
                    <span style="bottom:50%"><em>${esc(eje(maximo / 2))}</em></span>
                    <span style="bottom:0"><em>${esc(eje(0))}</em></span>
                </div>
                <div class="gb-columnas">${columnas}</div>
            </div>
            <div class="gb-etiquetas" aria-hidden="true">${etiquetas}</div>
            <div class="gb-tip" role="tooltip" hidden></div>
            <table class="sr-only">
                <caption>${esc(titulo || "")}</caption>
                <tbody>${filas}</tbody>
            </table>
        </figure>`;
}

// Activa el globo con el valor. Se llama despues de insertar el HTML
export function activarGlobos(contenedor) {

    contenedor.querySelectorAll(".grafico-barras").forEach((figura) => {

        const globo = figura.querySelector(".gb-tip");

        function mostrar(columna) {

            const barra = columna.querySelector(".gb-barra");
            const caja = figura.getBoundingClientRect();
            const rect = (barra.offsetHeight > 0 ? barra : columna).getBoundingClientRect();

            globo.textContent = columna.dataset.tip;
            globo.hidden = false;

            const izquierda = rect.left + rect.width / 2 - caja.left;
            const mitad = globo.offsetWidth / 2;

            // Que no se salga por los costados del grafico
            globo.style.left = `${Math.min(Math.max(izquierda, mitad), caja.width - mitad)}px`;
            globo.style.top = `${(barra.offsetHeight > 0 ? rect.top : rect.bottom) - caja.top - 10}px`;
        }

        function ocultar() {
            globo.hidden = true;
        }

        figura.querySelectorAll(".gb-col").forEach((columna) => {
            columna.addEventListener("pointerenter", () => mostrar(columna));
            columna.addEventListener("focus", () => mostrar(columna));
            columna.addEventListener("pointerleave", ocultar);
            columna.addEventListener("blur", ocultar);
        });
    });
}

// Ranking: la barra da la proporcion y el numero va escrito al lado
// datos: [{ etiqueta, valor, texto }]
export function ranking(datos) {

    const maximo = Math.max(1, ...datos.map((d) => d.valor));

    return `
        <ol class="ranking">
            ${datos.map((d) => `
                <li>
                    <span class="rk-nombre" title="${esc(d.etiqueta)}">${esc(d.etiqueta)}</span>
                    <span class="rk-pista"><span class="rk-barra" style="width:${(d.valor / maximo) * 100}%"></span></span>
                    <span class="rk-valor">${esc(d.texto ?? d.valor)}</span>
                </li>`).join("")}
        </ol>`;
}
