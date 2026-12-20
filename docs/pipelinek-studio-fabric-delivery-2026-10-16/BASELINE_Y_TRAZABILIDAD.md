# Baseline de código, riesgos y referencias existentes

**Lectura estática de código en los SHAs del README; NO se ejecutaron aquí compilaciones, UAT ni E2E.** Confirmar HEAD/ref, release y dependencias antes de implementar. Los números de release actuales pueden cambiar.

## Hechos que motivan el delta

| Código real observado | Riesgo / trabajo |
|---|---|
| Fabric `control-plane/runs/.../RunRegistry.kt::start()` retorna `RunId` ya existente al repetir `StartRunId` | Correcta idempotencia de **registro** |
| Fabric `control-plane/application/.../LocalRunControl.kt::start()` (líneas ~191–241) agenda `executor.execute` incluso si `RunRegistry.start()` devolvió un `RunId` existente | **P0:** posible doble ejecución del mismo `StartRunId`; probar concurrencia y reinicio |
| Fabric `StartRunRequest` solo lleva `commandId, pipelineKey, displayName, parameters, correlation` | No puede entregar bytes sellados Studio directamente |
| Fabric `PipelineCatalog.resolve` devuelve `Path`; `FabricServerApplication` fija `declaredKeys` al iniciar y construye `RunRegistry(declaredKeys, …)` | Incorporación debe modificar catálogo, admisión y recuperación, no únicamente añadir RPC |
| Fabric `WorkerWork` lleva `pipelineKey, scriptName, scriptSource`; `LocalRunControl` lo construye sin parámetros | Semántica de `RunParameters` desde gRPC hacia PipelineK por verificar/arreglar |
| Fabric `WorkerRun.facts()` bloquea hasta final en worker; `LocalRunControl.tail()` publica facts después | **P1**: gRPC ObserveRun puede carecer de eventos de stages realmente vivos; investigar before/after y no prometer live falsamente |
| Fabric `WorkerSession` ofrece `start(work)` y `close(reason)`; `RunRegistry.resolve()` persiste la decisión | `ResolveInteraction` no garantiza por sí solo que una entrada desbloquee PipelineK |
| Fabric `FabricClient` implementa `RunControl, InteractionControl, RunIndex, ProjectionSource, ConsoleSource` | Reutilizarlo, no generar otro cliente manual |
| Fabric `RunProjection` contiene stages, steps, interactions y artifacts; el RPC GetRun devuelve solo `RunSummary` | `GetRunProjection` opcional justificado para Studio, sin duplicar fold |
| Fabric servidor productivo usa `LocalPipelineKExecutionStrategy` y executor de un hilo | Studio remoto viable ya, pero paralelismo y scheduling multiworker no asumibles |
| Studio `StartRunUseCase` sigue creando `ExecutionProfile.TrustedLocal` y `PipelineRunnerPort.submit`; `RunBinding` conserva `runDbRef/controlRootRef` | Reemplazar por gateway gRPC y migración versionada |
| Studio `studio-infra-sdk/.../PipelineKRunner.kt` lanza PK, cancela procesos, escribe evento sintético en `run.db` | Eliminar tras sustituir todas las rutas productivas |
| Studio runtime lock conserva versiones SDK antiguas | Consumo de capacidad debe basarse en runtime del worker seleccionado, no JAR local |

## Documentos normativos existentes que se deben respetar (rutas verificadas)

### Studio

- `ROADMAP.md` (única secuenciación R0–R6).
- `docs/01-architecture/ARCHITECTURE.md`.
- `docs/02-specifications/INTEROPERABILITY_AND_VERSIONING.md`.
- `docs/02-specifications/RUNNER_COMPILER_AND_SECURITY.md`.
- `docs/02-specifications/HTTP_AND_STREAMING_API.md`.
- `docs/02-specifications/MCP_AND_AGENT_PROTOCOL.md`.
- `docs/02-specifications/STEP_PLUGIN_LAB.md`.
- `docs/02-specifications/UX_AND_OBSERVABILITY.md`.
- `docs/03-adrs/ADR-002-single-runtime-runner.md` (nuevo ADR-014 precisa su topología).
- `docs/03-adrs/ADR-003-sqlite-output-authorities.md` (nuevo ADR-015 precisa lectores remotos).
- `docs/03-adrs/ADR-005-snapshots-idempotency.md` (nuevo ADR-016 precisa tres identidades).
- `docs/03-adrs/ADR-013-sse-tree-events.md` (nuevo ADR-017 condiciona resume a persistencia real).
- `docs/05-testing/AAT_AND_FITNESS.md`, `docs/05-testing/UAT_CATALOG.md`.
- `docs/06-operations/RELEASE_AND_INTEGRATION_PROTOCOL.md`.
- `docs/06-operations/RELEASE_RUNBOOK.md`.
- `docs/08-agent/AGENT_HANDOFF.md`.

### Fabric

- `ROADMAP.md` (Jenkins primero, J2 gRPC cerrado, no reabrirlo nominalmente).
- `docs/fabric-coordinated-evolution/coordination/INTERFACE_CONTRACT.md`.
- `docs/fabric-coordinated-evolution/coordination/PAIR_RELEASE_FLOW.md`.
- `docs/fabric-coordinated-evolution/coordination/MILESTONE_MATRIX.md`.
- `docs/fabric-coordinated-evolution/reference/contracts/CONTRACTS.md`.
- `docs/fabric-coordinated-evolution/specifications/FAB-SPEC-10-PAIR-RELEASE-ADMISSION.md`.
- `docs/decisions/ADR-0011-fact-read-contract.md`.
- `docs/decisions/ADR-0015-run-history-ownership.md`.
- `docs/decisions/ADR-0016-run-outcome-is-one-concept.md`.
- `docs/decisions/ADR-0017-terminal-outcome-is-not-a-worker-notice.md`.
- `docs/decisions/ADR-0023-the-event-read-is-the-cursor-the-sdk-already-has.md`.
- `adapters/control-api/proto/src/main/proto/fabric_control.proto` (siete RPC reales).

### PipelineK (solo si exige cambio upstream)

- `docs/pipelinek-coordinated-evolution/coordination/INTERFACE_CONTRACT.md`.
- `docs/pipelinek-coordinated-evolution/specifications/PK-SPEC-02-RUNTIME-OBSERVATION.md`.
- `docs/pipelinek-coordinated-evolution/coordination/PAIR_RELEASE_FLOW.md`.
- `AGENTS.md`.

### Skills instalables en el repo de usuario

- `Rubentxu/agent-skill/skills/delivery-first-testing/SKILL.md`.
- `skills/delivery-first-testing/references/navigation.md` y `lens-registry.json`.
- `skills/delivery-first-testing/references/lenses/{change-impact,ephemeral-uat,regression-promotion,merge-assurance,integration-assurance,release-assurance,harness-economics,failure-triage}.md`.
- `skills/distribution-first-release/SKILL.md`.

## Precedencia y avisos

- Descripciones y recibos de etapas antiguas en Studio S0–S5 no son identidad de lo actualmente desplegado.
- Un gRPC verde contra un Stub `RunControl` no equivale a PipelineK real.
- Un tag existente, un build verde, un archivo `SHA256SUMS` o un script que imprime `PASS` no prueban consumo del conjunto completo de productos publicados.
