# Integración no destructiva sobre los roadmaps existentes

## Autoridad

- Studio: `ROADMAP.md` sigue siendo la autoridad única R0–R6; este kit solo introduce **F0–F4 como subconjunto de cierre de integración Fabric**, no una segunda agenda R0–R6.
- Fabric: `ROADMAP.md` sigue siendo la autoridad J0–J8, B1… y prioriza Jenkins como primer consumidor. Los cambios F0/F1 se entregan como **extensiones de fiabilidad y admisión de J2** reutilizables por Jenkins, Studio y más tarde Backstage. No proclamar J3/J4/J8 completados ni adelantar B2.
- PipelineK: solo se modificará por incompatibilidad real, demostrada y abordable como API genérica. No introducir imports de Studio/Fabric en su core.
- Precedencia: código probado > recibo sobre ese mismo binario > documentos de estado. Los ADR propuestos solo se consideran aceptados cuando el operador/agente los ratifica en el repo propietario.

## Cómo usar el instalador

```sh
python3 tools/integrate.py --studio ~/src/pipelinek-studio --fabric ~/src/pipelinek-fabric
python3 tools/integrate.py --studio ~/src/pipelinek-studio --fabric ~/src/pipelinek-fabric --apply
# revisar después:
git -C ~/src/pipelinek-studio diff -- ROADMAP.md
git -C ~/src/pipelinek-fabric diff -- ROADMAP.md
```

`--apply` requiere árboles Git limpios, verifica la presencia de los roadmaps y de referencias documentales fundamentales, aborta si un fichero destino existe con contenido diferente, añade un solo enlace corto bajo la cabecera de cada `ROADMAP.md` y deja los demás capítulos intactos. No hace merge, commits, tags, push ni crea releases. En caso de colisión, integrar el fichero manualmente.

## Dependencias de ejecución

1. F0 garantiza que `StartRun` repetido **no vuelve a lanzar el trabajo** y que parámetros admitidos llegan al mecanismo de ejecución; la incorporación de contenido no puede construirse sobre una admisión insegura.
2. F1 añade incorporación sellada, catálogo dinámico/durable, atomicidad del contenido y vertical headless Studio con `FabricClient`.
3. F2 pasa web/CLI/MCP/VS Code al mismo gateway Fabric y sustituye el runner/readers locales.
4. F3 cierra vistas/steps/diagnósticos/interacción **solo con capacidades realmente publicadas** por Fabric; no inventar resultados.
5. F4 limpia el harness, retira código muerto, publica SDK/JAR y certifica consumos reales; la limpieza puede empezar antes, pero la retirada irreversible exige evidencia del replacement.

**Cada hito:** código integrado en `origin/main`, tag versionado nuevo, artefacto real publicado y reinstalado desde el remoto (si el gate falla, hito `BLOCKED`, sin publicar). Cambios en Fabric se liberan y verifican antes de pinnear Studio; no inventar release nuevo de PipelineK si la versión anterior es compatible. No utilizar las etiquetas históricas RC que ya existen.

## Checklist de adopción

- [ ] Leer diffs y ratificar ADR propuestos, sin sobreescribir ADR previos silenciosamente.
- [ ] Resolver autoridad de despliegue y autorización de `gh release create` establecida en Studio.
- [ ] Confirmar SDK Fabric real publicado en Maven y versión/digest PK sellada; en caso contrario F0 requiere publicar SDK/cliente.
- [ ] Registrar en SDDK central `CURRENT/STATE/JOURNAL` (fuera de repos); una sola agenda por repo.
- [ ] Crear rama corta por repo/hito, commits atómicos Conventional Commits, validar estado limpio antes de merge.
- [ ] Tras publicar, descargar el JAR/SDK/CLI/binario remoto; comparar hash y probar como consumidor limpio.
