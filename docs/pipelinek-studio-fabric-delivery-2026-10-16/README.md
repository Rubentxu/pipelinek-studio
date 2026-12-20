# PipelineK Studio ↔ Fabric — delivery-first integration kit

**Baseline (observada mediante código remoto el 16-10-2026; verificar de nuevo antes de tocar archivos):**

| Repositorio | `main` observado |
|---|---|
| `Rubentxu/pipelinek-studio` | `e67fda06b0feef511ae0740177c53379e9e60618` |
| `Rubentxu/pipelinek-fabric` | `2555e988c8929fd783e70a64c225f7e1061cba11` |
| `Rubentxu/pipeline-kotlin` | `f9b6c2926ca59e8e1f808930c2f3c10f8407a0cb` |
| `Rubentxu/agent-skill` | `e77e6376515f6c1d97a1b1a01f1a6d9b487e3af3` |

**Este ZIP no cambia GitHub ni contiene código ya implementado.** Es un conjunto de decisiones **propuestas**, especificaciones, roadmaps delta y guías operativas para ejecutar los cambios. No certificar como PASS nada antes de correrlo contra binarios reales.

## Regla fundamental

**Studio → Fabric `FabricClient` → API northbound gRPC → Fabric → PipelineK.** Studio jamás levanta un `pipelinek` propio, reescribe `run.db`, deduce resultados desde stdout o implementa un segundo scheduler. El runtime real y los workers pertenecen a Fabric. PipelineK permanece independiente de Fabric y Studio.

## Empezar

1. Leer `INTEGRACION.md` y `BASELINE_Y_TRAZABILIDAD.md`.
2. Previsualizar: `python3 tools/integrate.py --studio /ruta/pipelinek-studio --fabric /ruta/pipelinek-fabric`.
3. Integrar solo después de inspeccionar el diff y el estado de cada repo: mismo comando con `--apply`. No hace push, commits ni releases.
4. Abrir `pipelinek-studio/docs/08-agent/FABRIC_INTEGRATION_AGENT_MANDATE.md`, ahora copiado a `docs/08-agent/` de Studio. Entregar al agente ese mandato más `ROADMAP.md`.
5. Seguir en orden **F0 → F1 → F2 → F3 → F4**, cada hito con valor real, merge remoto y release. Si bloqueado, no adelantar el estado ni fabricar un release.

## Qué contiene

- `overlays/pipelinek-studio/`: roadmap delta F0–F4, especificaciones, cinco ADR, aceptación efímera, instrucciones para agent teams y distribución.
- `overlays/pipelinek-fabric/`: delta compatible con roadmap Fabric J0–J8/B1, contratos para snapshots y admisión, ADR de autoridad e idempotencia, aceptación del consumidor.
- `tools/integrate.py`: instala únicamente archivos nuevos y enlaza cada delta desde el `ROADMAP.md` existente; detecta colisiones y no sobrescribe archivos antiguos.
- `BASELINE_Y_TRAZABILIDAD.md`: referencias precisas a documentos y código ya existentes. **No sustituye** ADR ni roadmap original.

## Invariantes

- Dos identidades nunca se confunden: StudioRunId, StartRunId, FabricRunId y ProducerRunId.
- `StartRun` admitido no equivale a arrancado; `CancelRun` no equivale a terminal.
- `TransportFailure` no se convierte en rechazo de negocio.
- Observación parcial, `Lost` o stream vacío no equivalen a éxito.
- Código sellado: mismo SHA-256 exactamente, incluida recuperación/reintentos, sin TOCTOU ni shared filesystem.
- Credenciales no viajan al read-model ni se imprimen en recibos de release.
- Ninguna prueba de integridad, seguridad, persistencia o concurrencia se borra antes de reemplazar su garantía por otra igual o mejor.

## Skill obligatoria para el agente

`Rubentxu/agent-skill/skills/delivery-first-testing/SKILL.md` con router `references/navigation.md` y lentes `ready` (`change-impact`, `ephemeral-uat`, `regression-promotion`, `merge-assurance`, `integration-assurance`, `release-assurance`, `failure-triage`, `harness-economics`). Las lentes `planned` no cuentan como herramientas disponibles. Para binarios: skill `distribution-first-release`.
