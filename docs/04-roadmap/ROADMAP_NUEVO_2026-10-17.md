# ROADMAP NUEVO — PipelineK Studio · 2026-10-17

**Autoridad:** este documento es un *snapshot de sesión* que reconcilia
`ROADMAP.md` (R0–R6), `docs/04-roadmap/FABRIC_EXECUTION_DELTA_2026-10-16.md`
(F0–F4) y la memoria de Engram con el **código actual**. NO sustituye a
ROADMAP.md — es un complemento operacional para "qué hacer el próximo
turno".

**HEAD auditado:** `8472704 docs(odd): record T13-T14, the podman
deviation and remaining debt` (rama `main`).
**Plataforma:** linux 7.2.9-ogc3.1.fc44.x86_64 · OpenJDK 21.0.8 · Gradle
8.14.5 · Node 20.18.0.
**SDK PipelineK pin local:** `pipelinek.version=0.48.0-rc1`
(`gradle.properties`); PK upstream estable más reciente: `v0.61.0`.
**Versiones apps:** web/mcp/vscode `1.0.0`; OpenAPI `1.0.0`.
**ADRs:** 18 ratificados (001–018); 014 (Fabric único backend) y 018
(delivery-first ephemeral) PROPOSED/ACCEPTED este ciclo.
**Recibos históricos:** `docs/history/` contiene R0/R1/R2/R3/R4/R5
completos + el kit F-delta y los SFW H1..H6 chains.

---

## §1 — Estado verificado por código (octubre 2026)

| Bloque | Estado | Evidencia |
|---|---|---|
| **R0** cert + headless | **6/6 cert + R0.2 6/6 + R0.3 7/9** | `ROADMAP.md` §R0; `docs/history/R0_*_RECEIPT.md` (12 recibos); 4/5 BLOCKED por máquina kill-9 |
| **R1** consola interactiva | **PASS completo** | `R1_1/R1_2/R1_3_RELEASE_RECEIPT.md`; web 64/64 |
| **R2** Step & Plugin Lab | **11/11 PASS · `v1.0.0-rc.7` publicado** | `R2_CLOSURE_v1_0_0_rc_7.md`; 5 assets GitHub |
| **R3** diagnósticos + IR | **10/10 + LSP negativo** | `R3_*_RECEIPT.md`; `v1.0.0-rc.5` retroactiva |
| **R4** agent-first | **3/3 PASS · `v1.0.0-rc.6` publicado** | `R4_RELEASE_RECEIPT.md`; 5 assets GitHub |
| **R5** EVO-C VS Code | **implementación 8 commits · NO certificado** | `R5_VSCODE_COMPLETION_ACCEPTANCE.md` (L16 STOP); 1/12 final-artifact host/Studio UAT abierto |
| **R6** dist + cert integral | **0/3 abierto · UAT scripts mejorados** | `odd/tasks/r6-distribution.md`; debt carry-forward |
| **SFW H1** FabricContainerLauncher | **DONE · 1004 PASS** | 14 commits · `release-sfw-h1.sh` listo (operator-gated) |
| **SFW H3** fact stream | **H3.2+H3.3+H3.4+H3.5 32/32 PASS** | `LocalRunDbFactReadSource + FabricFactReadSource + SSE + retention-gap AAT` |
| **SFW H4** cancel+inspect+retry+reconcile+recovery | **H4.1..H4.8 38/38 PASS** | `cancel_selection_lookup` = follow-up end-to-end |
| **SFW H5** capacity + placement | **H5.1+H5.4+H5.5+H5.6 18/18 PASS** | `placement_audit` persist + lookup |
| **SFW H5.3** Podman runner + mTLS | **12 units chain DONE** | mTLS cierra H5.3+ 12º unit |
| **SFW H6** dedup | **H6.1+H6.2+H6.3+H6.4+H6.6++H6.7+ 35/35 PASS** | `ReleaseDedupKeyUseCase` source-of-truth |
| **Studio–Fabric P0** | **T1+T2+T3 DONE · P0-01/02/05 BLOCKED externo** | `c78cf18 + ba277d4 + a82d87c`; durable intent + cancel-by-binding + reserve-before-send fingerprint |
| **Storage → Fabric edge** | **DONE** (T8 `0a64ed6`) | `UpstreamRunIdLookup` port rompe dependencia invertida |
| **Verify harness** | **36/36 `UatVerdictTest` PASS** | `EXECUTION_BLOCKED` explícito para `studio-infra-fabric` cuando Maven Central 404 |
| **Detekt** | **0 findings** | inline `scripts/` input fix en `2dcfa21` |

---

## §2 — Bloqueadores duros (gating)

| ID | Bloqueador | Quién lo cierra | Afecta a |
|---|---|---|---|
| **G0** | Fabric contracts no publicados en Maven (`run-control/model/observation 0.5.0-R1-alpha.8` → 404). CI solo puede pasarlo con developer-local artifacts. | **operator + Fabric** | R5 cert, F1/F2/F3 reales, `:studio-infra-fabric:test` |
| **G1** | PipelineK SDK pin local `0.48.0-rc1`; PK upstream `v0.61.0`. Pin queda desincronizado. | **operator** (¿bump a `0.61.0`?) | `:studio-infra-sdk` probes, cert `studio-cert/` |
| **G2** | R5 final-artifact UAT (real Studio SSE+restart, VS Code 1.121 host, VSIX install) requiere **TLS trusted OR human HTTP-modal** + **real PipelineK SDK** classpath. | **operator** (entorno + decisión) | R5 release `v1.0.0-rc.7` certificada |
| **G3** | R0.3.4 + R0.3.5 (kill-9 smoke recovery) requieren **máquina con SDK subprocess vivo**. | **operator** (máquina) | `v1.0.0-rc.2` certificada |
| **G4** | ADR-014 + ADR-018 ratificados pero **ADRs 014-018 no commiteados al repo** (viven en `docs/03-adrs/` sin commit asociado en el árbol activo). | **Studio** (commit + cross-link) | Trazabilidad de F-delta |
| **G5** | P0-02 (FabricClient real + Studio→gRPC→Fabric→PipelineK traversal) y P0-05 (Fabric dispatch idempotency) son **Fabric-side**. | **Fabric** | F0/F1 cadena |

---

## §3 — Deuda técnica observada (carry-forward explícito)

| ID | Deuda | Origen | Coste si se ignora |
|---|---|---|---|
| **D1** | 9 scripts `uat-podman-*.sh` aún con `curl -k --http1.1` y pin `1.0.0-rc.11` (~70 shellcheck findings) | `odd/tasks/operational-verification.md` L18 | Bypass TLS silencioso; shells se quedan fuera de "PASS" |
| **D2** | `docker/README.md` enseña `curl -k` y stale `studio: 1.0.0-rc.7` | L18 | Operadores nuevos reproducen bypass |
| **D3** | 3 podman UAT assertions unexplained (empty run id, `INTERNAL` por SDK ausente, posible rate-limit 60/60) | L20 (accidental run) | Falso verde parcial |
| **D4** | `SnapshotRedactionTest` no discrimina AAT-SEC-007 intake redaction | L18 | Falso verde de seguridad |
| **D5** | `contracts/openapi.yaml` cubre 18 rutas; `StudioHttpModule` tiene ~26 (`/api/admin/lease`, `/api/admin/retention`, `/api/recovery`, `/api/static-analyze-capability`, `/api/metrics`, `/openapi.json`, `/steps`, `/steps/{stepId}`, `/runs/{id}/diagnostics`, `/runs/{id}/ir`, `GET /runs`) | Header de `openapi.yaml` (R0.6) | Generador TS no ve toda la superficie; cliente MCP divergente |
| **D6** | GitHub Releases en `origin`: solo `v0.1.0-alpha.1`, `v1.0.0-rc.5`, `v1.0.0-rc.6`, `v1.0.0-rc.7`. **rc.1, rc.2, rc.3, rc.4 NO publicadas**. | `R0_R6_STATUS_2026_10_11.md` §R6.3 | Tags huérfanos rompen cadena de auditoría |
| **D7** | Native assessment scope unresolved (untracked files) | `r5-vscode-completion.md` L16 + `studio-fabric-p0.md` L7-9 | Review de seguridad nunca inicia |
| **D8** | 4 commits de R5 (9651698/d39c728/4f7817a/cfacb58/c76995c/4486c05/4ac0222/835f8dc) totalizan ~7500 authored lines | L15 R5 | Riesgo de review para un solo PR; no se entrega como uno |
| **D9** | Tres scripts UAT/SDDK externos (worker scratch `/tmp/adapter-green.kt`, `/tmp/r5ver.vmrsMa`, `/tmp/base-inv.txt`, `/tmp/new-inv.txt`) | L13 R5 + L18 op-verify | Residuos fuera de repo no inspeccionados |

---

## §4 — Roadmap priorizado (8 carriles, gating G0→G5 manda)

### Carril A — Desbloquear el external (NO depende de Studio)

**A1 · Pedir al operador la publicación de Fabric contracts (`model`, `run-control`, `observation` 0.5.0-R1-alpha.8) en Maven Central.** Hasta que esto se publique, **NO se puede certificar** un solo hito que toque `studio-infra-fabric` end-to-end.
- **Por:** G0 (bloqueador duro).
- **Evidencia esperada:** `mvn dependency:get -Dartifact=io.jenkins.pipelinek.fabric:run-control:0.5.0-R1-alpha.8` exit 0 desde un clon limpio sin `~/.m2` pre-poblado.
- **Cierre:** CI `unit-tests` + `release-harness` pasan sin `publishFabricContractsLocal`.

**A2 · Pedir bump de PK SDK pin (operador decide).** Decidir entre:
- Bump `gradle.properties` a `v0.61.0` + actualizar `studio-infra-sdk/src/main/resources/sdk.lock.json`.
- Permanecer en `0.48.0-rc1` con recibo explícito "no-bump-by-decision".
- **Por:** G1.

### Carril B — Cerrar F-delta (Studio-side, depende de A1+A2+G5)

**B1 · P0-02 — Wirear `StudioFabricGatewayAdapter` como gateway único** (Studio → gRPC → Fabric → PipelineK). Eliminar el camino local `PipelineRunnerPort.submit` cuando `RuntimeBackendSelector` rota a Fabric.
- **Refs:** `odd/tasks/studio-fabric-p0.md` S3+T5; `ADR-014`; commits `5d2b48d` (gateway port) y `deebd48` (adapter).
- **Cierre:** UAT real contra Fabric publicado + demo: `POST /runs` → gRPC → Fabric → PK → observación vía `FabricRunReadPort`.
- **Bloquea:** F2 (consola real).

**B2 · F1 — Snapshot sellado y verificable end-to-end.** Proponer/enlazar `PutSnapshot`/`PreparePipeline` gRPC con digest + dedup + auth. Un `FabricRunnerPort.submit` real contra Fabric publicado.
- **Refs:** F1 del delta.
- **Cierre:** script Studio real (no script compartido con Fabric).

**B3 · F2 — Pasar todas las interfaces (web/CLI/MCP/VS Code) al gateway.** Retirar lectores ad hoc; separar SSE de cursores Fabric.
- **Refs:** F2; ADR-013.
- **Cierre:** ejecutar/cancelar/reconectar sesión real desde navegador/VS Code/CLI/MCP.

**B4 · F3 — Funcionalidades Studio sobre capacidades reales Fabric** (variantes, comparación, Plugin Lab sobre Fabric, detekt sobre artefactos sellados). Marcar `UNSUPPORTED` honesto donde Fabric no provea.

**B5 · F4 — Retirada de duplicación.** Borrar `PipelineKRunner`, `SyntheticRunEventWriter`, adapters regex/run.db. Limpiar harness, dividir gates (feature/merge/integration/release). Publicar binarios reales (no source.zip).
- **Refs:** F4 del delta; `RELEASE_AND_INTEGRATION_PROTOCOL`.
- **Cierre:** instalación limpia Studio+Fabric/PK certificados + recibo inventario remoto íntegro.

### Carril C — Operativo Studio (no depende de Fabric)

**C1 · R5 final-artifact cert** (8 commits ya integrados, pendiente host/Studio UAT).
- **Refs:** `r5-vscode-completion.md` L16; `docs/history/R5_VSCODE_COMPLETION_ACCEPTANCE.md`.
- **Pasos:** operador (a) levanta Studio con TLS real + engine SDK real, (b) lanza VS Code 1.121 con VSIX final `apps/vscode/dist/pipelinek-studio-1.0.0.vsix` (SHA actual `fdfbff28…d21ef00881d9…` del `835f8dc` post-corrección), (c) ejecuta run+cancel reales y graba evidencia.
- **Cierre:** receipt `R5_RELEASE_RECEIPT.md` con screenshot real.

**C2 · R5 publish `v1.0.0-rc.7` certificado** (el `rc.7` actual está ocupado por R2; crear tag fresco `v1.0.0-rc.7-vscode` o `v1.0.0-rc.7.5` con la cadena EVO-C certificada).
- **Por:** D6 (releases huérfanas) + cierre R5.

**C3 · R6.1 — Distribución real.** jlink JRE bundled + Node bundled en tar; certificar rutas (tar, asdf/mise, Homebrew, Scoop, Docker) en entornos limpios.
- **Refs:** `odd/tasks/b6-distribution.md` B6.0; `r6-distribution.md`.
- **Cierre:** install en Linux/macOS/Windows desde artefacto publicado + smoke completo.

**C4 · R6.2 — Operación y seguridad.** Backup/restore/upgrade/downgrade de `studio.db`; retención TTL con dry-run; cold/warm start medido; presupuesto de rendimiento.
- **Cierre:** `studio doctor` + scripts `studio-backup`/`studio-restore` certificados.

**C5 · R6.3 — Contratos de publicación.** OpenAPI completo (cerrar D5) + matriz compatibilidad PK/SDK/Kotlin/Java/OS + SBOM + checksums + build reproducible.
- **Cierre:** publicar `v1.0.0-rc.8` con artefactos y matriz.

### Carril D — Deuda técnica localizada (Studio-side, sin dependencias)

**D1 · Limpiar 9 scripts podman**: borrar `curl -k --http1.1` y pin `1.0.0-rc.11`, exportar cert del container, derivar `studio.version` desde `gradle.properties`, validar contra `apps/vscode` y el container-cert real.
- **Refs:** `operational-verification.md` L20 + T14 `4f4f588`.
- **Cierre:** `bash -n + shellcheck` exit 0 sobre los 9 scripts + 1 podman aggregator.

**D2 · `docker/README.md`**: borrar `curl -k` y el ejemplo stale `studio: 1.0.0-rc.7`.

**D3 · Diagnosticar 3 assertions podman** (L20): empty run id, `INTERNAL` por SDK ausente, rate-limit 60/60. Decidir `PROMOTE | REPLACE | RETIRE | DEFER` con evidencia.

**D4 · Cerrar `SnapshotRedactionTest`** para que pruebe AAT-SEC-007 intake redaction honestamente.

**D5 · Sincronizar OpenAPI ↔ StudioHttpModule** (commit R0.6). Generar cliente TS desde el OpenAPI reconciliado.

**D6 · Backfill de GitHub Releases para `rc.1`/`rc.2`/`rc.3`/`rc.4`** (decisión: backfillear vs documentar "no backfill" con recibo).

**D7 · Cerrar `scripts/vscode-package-check.sh`** que cuenta contributes.menus como duplicados falsos.

**D8 · ADR-014 + ADR-018 commit explícito** (los documentos existen pero falta el commit link en historial).

**D9 · Limpiar scratch externo** (`/tmp/adapter-green.kt`, `/tmp/r5ver.vmrsMa`, `/tmp/base-inv.txt`, `/tmp/new-inv.txt`) — solo con autorización explícita del operador (D-007).

### Carril E — Documentación viva

**E1 · Sincronizar `ROADMAP.md` §R5** (sigue declarando "abierto"; debe leer "implementación 8 commits · final-artifact UAT pendiente"). Cross-link con `R5_VSCODE_COMPLETION_ACCEPTANCE.md`.

**E2 · Sincronizar `ROADMAP.md` §R6** (sigue declarando "abierto"; UAT podman scripts mejorados y deuda `D1-D9` documentada). Cerrar D6 en este mismo carril.

**E3 · Reemplazar `docs/pipelinek-studio-fabric-delivery-2026-10-16/`** (kit propuesto, no aplicado) por un envelope "INTEGRATION_APPLIED_2026-10-17.md" o borrarlo si el operador nunca lo aplicará (es delta propuesto, no mergeado).

---

## §5 — Orden de ataque recomendado (próximos 1-3 turnos)

> Principio: cada turno abre UN solo carril, no entrelaza. Sin
> code-golf; commits atómicos por item; verificación focal durante
> edición, full suite solo en integración.

### Turno N+1 · Carril D (sin dependencias) — abrir deuda técnica

**Objetivo:** bajar 3 carry-forwards explícitos.
1. **D1** Limpiar 9 scripts podman (`curl -k` + pin stale + `/tmp`); commit único.
2. **D2** Arreglar `docker/README.md`; commit único.
3. **D3** Diagnosticar 3 assertions podman; commit único con `DEFER` razonado si no hay SDK local.

**Cierre del turno:** `bash -n + shellcheck` exit 0 sobre los 9 scripts; `git diff --check` limpio; commit mensajes Conventional Commits; **NO push** (D-007).

**Por qué primero:** carriles B (F-delta) y C1 (R5 cert) están **bloqueados** por externos (A1+A2+G5). No se gana nada re-entrando ahí sin un break externo. Carril D es la única zona donde Studio-side puede avanzar ahora y dejar artefactos verdes.

### Turno N+2 · Carril E (sin código, priorización del operador)

**Objetivo:** un snapshot actualizado y honesto.
1. **E1** Editar `ROADMAP.md` §R5 (8 commits implementados, cert pendiente) — sin reescribir historia.
2. **E2** Editar `ROADMAP.md` §R6 (deuda D1-D9 listada, scripts podman mejorados).
3. **E3** Marcar el kit F-delta con `STATUS: PROPOSED — NOT APPLIED — VERIFY BEFORE USE` o pedir al operador borrarlo.

**Cierre del turno:** 1 commit `docs(roadmap): sync R5/R6 status with code + list D1-D9`.

### Turno N+3 · Espera de externos (A1, A2, G5)

**Objetivo:** pedir cierres externos mientras D/E siguen aceptando parches.
- Push al operador: "publica `run-control/model/observation 0.5.0-R1-alpha.8` en Maven Central" (A1) + "decisión sobre PK pin bump" (A2) + "lanza R5 final-artifact host/Studio UAT con TLS real o HTTP-modal" (G2).
- Mientras tanto, **NO** intentar B1-B5 sin fuente Fabric publicada: cualquier "PASS" sin Fabric real es falso verde (D-007 + ADR-018).

### Turno N+4+ · Carril B y C1 (con externos listos)

**Objetivo:** ejecutar B1 (gateway real) + B2 (snapshot) cuando A1+A2+G5 cerrados.
- Re-lectura del F-delta al recibir Fabric publicado.
- B1 primero (más cercano al P0 cerrado); B2 después; C1 (R5 cert) puede correr en paralelo a B1 si el operador abre el host.

---

## §6 — Métricas de éxito (qué cuenta como DONE)

1. **Item PASS**: recibo en `docs/history/` + commit integrado + tag anotado inmutable + GitHub Release prerelease con artefactos reales + descarga e instalación limpia + smoke desde clon remoto. (Regla ROADMAP §R0 + §R4.)
2. **Item BLOCKED**: causa técnica concreta con SHA upstream o ticket. NO usar `UNKNOWN`.
3. **Item DONE sólo local**: explícitamente marcado como "Studio-side, no se certifica sin Fabric publicado" — nunca como cierre de release.

---

## §7 — Riesgos de regresión que este plan protege

| Riesgo | Cómo lo mitiga este roadmap |
|---|---|
| Reabrir funcionalidades cerradas (R0–R4) | Carril B trabaja contra F-delta, **no contra R0–R6**; cualquier item de B debe referenciar un ADR existente o crear uno nuevo (F0–F4 tienen ADR 014-018). |
| Reciclar tags publicados | §6 regla 1 obliga a tag nuevo por release real; no se reutiliza `rc.N` ya emitido. |
| Falso verde local | Carril E2 lista D1-D9; §3 explícita que "Studio-side PASS" no equivale a "release cert". |
| Reviews sobredimensionados | D8 mantiene R5 como cadena de 8 commits, no PR monolítica. |
| Pérdida de trazabilidad | D8 + E1 + E2 mantienen ROADMAP.md autoridad única y sincronizada. |

---

**Recibo generado por:** Agente (recuperación de contexto + investigación de docs + comparación con código + roadmap priorizado).
**SHA del audit:** `8472704`
**Próxima acción:** D1 (limpiar 9 scripts podman) — abrir sub-rama `fix/d1-podman-cleanup` desde `8472704`, scope atómico, sin push.