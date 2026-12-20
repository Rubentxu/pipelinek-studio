# ADR-STUDIO-01 — Preparación de contenido sellado es capacidad northbound, no ejecución

**Estado:** PROPOSED. Fabric posee `PipelineCatalog` y admite runs por `pipelineKey`; Studio posee `SourceSnapshot` y no debe escribir archivos en Fabric ni compartir el host.

**Decisión:** incorporar `PreparePipeline` (o nombre consensuado) con digest servidor, autorización, cuota y CAS durable; devuelve clave opaca. `StartRun` permanece la única orden de ejecución. El catálogo que consulta `RunRegistry` debe compartir la misma autoridad dinámica que usa `LocalRunControl`; recuperar queued se vincula a digest original. Sin path/TOCTOU ni modificación del script bajo clave admitida.

**Alternativas descartadas:** RPC `StartRun(rawSource)` (mezcla upload con admisión y dificulta reintentos), carpeta compartida Studio–Fabric (acopla máquinas), clave construida desde una ruta elegida por Studio (traversal/privilegios), snapshot solo en RAM (rompe recovery).

**Leyes:** mismo digest+bytes → misma clave inmutable en scope autorizado; distinto digest → rechazo de integridad; cambio de bytes después de admisión imposible; dos usuarios no enumeran contenidos ajenos; recovery usa el mismo digest.

**Refs existentes:** Fabric `ROADMAP.md` J2/J3, `docs/decisions/ADR-0015-run-history-ownership.md`, `docs/fabric-coordinated-evolution/coordination/INTERFACE_CONTRACT.md`, `PipelineCatalog.kt`.
