# ADR-STUDIO-03 — Fabric ofrece proyección y capacidad, no fuerza a Studio a reconstruirlas

**Estado:** PROPOSED.

**Decisión:** reusar `RunIndex`, `ProjectionSource`, `ConsoleSource`, `InteractionControl` del core Fabric. Si la UI requiere árbol completo, RPC de lectura derivado de la proyección que **ya** pliega Fabric, no un segundo fold. Versión y capacidades SDK/runtime obtenidas del worker que ejecuta, no del classpath del cliente. Lectura incrementable y cierre de hechos deben declararse con semántica real: upstream log al final no es LIVE.

**Alternativas descartadas:** parsear logs/strings para inferir stages/resultados, clase `PipelineKRunner` en Studio, estado `UNKNOWN` como `FAILURE` y respuestas de input desde UI que el worker nunca recibe.

**Leyes:** observación incompleta no se presenta como completa, fact cursor y byte-offset separados, `Unstable` diferenciado, interacción effective solo si worker continúa realmente.

**Refs:** `docs/decisions/ADR-0011-fact-read-contract.md`, `ADR-0023-the-event-read-is-the-cursor-the-sdk-already-has.md`, `ReadModels.kt`, `FabricClient.kt`, `WorkerRun.kt`.
