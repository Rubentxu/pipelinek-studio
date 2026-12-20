# Fabric J2+/Studio consumer: delta de valor sin saltarse Jenkins

**Estado:** PROPOSAL. **Autoridad absoluta:** `../../ROADMAP.md` de Fabric. Jenkins sigue siendo primer control surface J0–J8; B1/B2 Backstage no se adelantan. La extensión **no abre un segundo motor**. Reutiliza los 7 RPC ya reales de J2 y corrige defectos existentes que también afectan a Jenkins.

| Trabajo | Sitio donde encaja en el roadmap existente | Resultado remoto consumible |
|---|---|---|
| F0: idempotencia del dispatch y parámetros reales | Correctivo J2/J3 necesario para cualquier consumidor, sin reclamar J3 completo | SDK/JAR cliente remoto y servidor Fabric publicados; start concurrente ejecuta una vez |
| F1: `PreparePipeline`/`PutSnapshot`, catálogo duradero | Extensión backward-compatible del northbound J2, condicionada a ratificación y compat con Jenkins | gRPC API y cliente versionados; snapshot exacto de Studio corre en worker |
| F2: observación realmente incremental y proyección | CRIC-M1/Event/Output + J2.7; respetar dependencias PK↔Fabric | Dos observadores concurrentes ven etapas antes de terminal, bytes íntegros |
| F3: capacidades/metadata e interacción efectiva | Decisión de API cuando consumidor real lo exija; sin B2 Backstage anticipado | catálogo efectivo y/o `UNSUPPORTED` justificado; respuesta human-in-the-loop E2E |
| F4: versionado SDK y smoke consumer | J8/distribución transversal sin presumir J8 final | consumidor Studio limpio resuelve Maven/JAR remoto, compat versionada |

## P0 real observado en el código

`RunRegistry.start` contiene lookup durable `commandId -> RunId` y lo devuelve si ya se admitió; pero `LocalRunControl.start` agenda incondicionalmente una cola nueva tras obtener ese id. **Necesitamos idempotencia del efecto**, no solo asignación del id. No romper firma pública `RunControl.start`: introducir un resultado interno atómico discriminado para `NewAdmission`/`ReplayedAdmission` y lanzar exactamente una vez por run, protegido por un claim durable/corrección de crash. En caso de respuesta perdida, devolver el mismo RunId sin lanzar otra vez. Ninguna excepción de transporte debe interpretarse como rechazo de negocio.

## Criterios de cierre en Fabric

- F0: 1 efecto real bajo 2 comandos concurrentes, bajo reintento después de timeout y tras reinicio servidor; parámetros llegan al runtime realmente.
- F1: bytes originales + SHA-256 enlazados a pipelineKey opaco, resolver después de reinicio y sin shared filesystem; mismo id de comando no cambia el contenido.
- F2: stages/facts observables antes de terminal, consola de dos consumidores sin cursores compartidos, fallo discriminante si upstream no da live.
- F3: sin conclusión inventada de interacción ni capacidad ausente; todo RPC nuevo documenta `NorthboundOperation`/codec/client/servidor + test ACL.
- F4: release de producto, Maven POM/metadata reales, descarga/instalación desde remoto y pin de consumidor.

## Referencias existentes

`ROADMAP.md` J2/J3/J4/J8, `docs/fabric-coordinated-evolution/coordination/INTERFACE_CONTRACT.md`, `PAIR_RELEASE_FLOW.md`, `MILESTONE_MATRIX.md`, `docs/fabric-coordinated-evolution/specifications/FAB-SPEC-10-PAIR-RELEASE-ADMISSION.md`, `docs/decisions/ADR-0011-fact-read-contract.md`, `ADR-0015-run-history-ownership.md`, `ADR-0016-run-outcome-is-one-concept.md`, `ADR-0017-terminal-outcome-is-not-a-worker-notice.md`, `ADR-0023-the-event-read-is-the-cursor-the-sdk-already-has.md`.
