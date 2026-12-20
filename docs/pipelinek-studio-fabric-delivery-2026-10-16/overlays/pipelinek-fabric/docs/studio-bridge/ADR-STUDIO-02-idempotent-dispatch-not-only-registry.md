# ADR-STUDIO-02 — La idempotencia cubre dispatch, no solo registro

**Estado:** PROPOSED. `RunRegistry.start` detecta `commandId` repetido y devuelve `RunId` existente; `LocalRunControl.start` crea `sink` y programa `executor.execute` para toda aceptación. El identificador idempotente no garantiza que los efectos lo sean.

**Decisión:** introducir una decisión atómica de admisión `New | Existing | Refused` y claim de trabajo durable por RunId, sin cambiar API northbound estable `StartRun -> CommandResult<RunId>`. Solamente `New` que posee claim puede programar. Durante recuperación, si el estado externo no es observable, fail-closed con estado `Lost/Unobservable`; no declarar exactamente-once de side effects externos sin mecanismo de idempotencia del runtime.

**Leyes:** `retry(c) -> same RunId`; `count(physicalDispatches(c)) == 1` en duplicados concurrentes/calls repetidas/reinicio seguro; mismo id distinto contenido -> conflicto; ningún terminal vuelve a cola. **Contraejemplo obligatorio:** bloquear el primer `executor.execute` y enviar 2 `StartRun` simultáneos, probar con efecto visible real.

**Refs existentes:** Fabric `RunRegistry.kt`, `RunAdmission.kt`, `LocalRunControl.kt`, `docs/decisions/ADR-0016-run-outcome-is-one-concept.md`, `ROADMAP.md` J1/J2.
