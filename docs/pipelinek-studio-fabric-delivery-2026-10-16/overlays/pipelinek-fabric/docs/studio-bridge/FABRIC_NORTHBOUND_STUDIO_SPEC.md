# Fabric Studio Consumer — especificación de contratos y leyes

**PROPOSAL**, a ratificar en Fabric; no alterar el vocabulario existente de siete RPC sin compatibilidad por consumidor. PK no importa Fabric. Studio no importa worker adapter. **Fuentes reales:** `adapters/control-api/proto/src/main/proto/fabric_control.proto`, `client/FabricClient.kt`, `RunControl.kt`, `PipelineCatalog.kt`, `LocalRunControl.kt`, `WorkerWork.kt` y `FabricServerApplication.kt`.

## F0: resolver la doble admisión como doble efecto

Separar la identidad del comando, la identidad del run y el permiso de lanzamiento:

```kotlin
sealed interface AdmissionDecision {
    data class New(val runId: RunId) : AdmissionDecision
    data class Existing(val runId: RunId) : AdmissionDecision
    data class Refused(val reason: Rejection) : AdmissionDecision
}
sealed interface DispatchDecision {
    data class Claimed(val runId: RunId) : DispatchDecision
    data class AlreadyClaimed(val runId: RunId) : DispatchDecision
    data class Refused(val reason: DispatchRefusal) : DispatchDecision
}
```

*Pseudotipo interno; mantener el contrato público `CommandResult<RunId>` de `RunControl.start()`.*

- Punto lineal de admisión único, persistido: `(StartRunId, canonicalAdmissionDigest)` → `FabricRunId`; misma petición, misma respuesta; distinta petición, `Conflict`.
- **Antes** de ejecutar o reprogramar: claim de dispatch durable/único por `FabricRunId` y `generation/fencing` cuando aplique; reenviar `Existing` jamás lanza nuevamente.
- Matar proceso entre admisión, claim, apertura de worker y ack: no afirmar exactamente-once de efectos externos si el worker remoto puede haber ejecutado sin ACK; modelar `UnknownExecution`, `Lost` o reconciliación explícita fail-closed, nunca auto-rerun si hay incertidumbre.
- `resumeQueued()` no programa un run ya asignado/aceptado. Reconciliar claims y leases desde authority de Fabric antes del socket. Efectos externos no se garantizan exactly-once solo por el almacén de Fabric: especificar garantías realistas de *at-most-one dispatch con fencing* en un momento dado, idempotencia de aceptación y recuperación honesta.
- Si `RunRegistry.start()` ya está admitido, la semántica de `LocalRunControl` no vuelve a ejecutar `executor.execute`. Repetir tras TERMINAL devuelve `RunId` anterior sin crear proceso.
- `RunParameters` se convierten a `WorkerWork` o un contexto tipado de runtime; verificar datos Text/Flag/Choice y credential handle end-to-end. Nunca almacenar secretos reutilizables en `RunAdmission` ni loggear valores sensibles.

**Leyes puras:** `admit(admit(S,c),c) = admit(S,c)`, `admit(S,c').conflict` para mismo id/distinto digest, `dispatch(dispatch(S,r),r)` tiene exactamente un claim, `Terminal` es absorbente y `Unknown` no implica `Failure`.

## F1: incorporación inmutable de contenidos

**Defecto existente:** `StartRunRequest` no transporta script. `DirectoryPipelineCatalog` resuelve paths; `FabricServerApplication.declaredKeys` inicializa `RunRegistry` con claves fijas; no sirve solo añadir un nuevo RPC. Propuesta de **un solo RPC** versionado, no un nuevo ejecutor:

```proto
// DELTA PROPUESTO, NO PRESENTE EN EL SCHEMA ACTUAL.
rpc PreparePipeline(PreparePipelineRequest) returns (PreparePipelineReply);
message PreparePipelineRequest {
  bytes source_utf8 = 1;
  string sha256_hex = 2;
  string file_name = 3;
  string client_request_id = 4;
}
message PreparePipelineReply {
  oneof result {
    PreparedPipeline prepared = 1;
    PreparePipelineRejected refused = 2;
  }
}
message PreparedPipeline {
  string pipeline_key = 1;
  string sha256_hex = 2;
}
```

Fijar semántica y límites antes de congelar protobuf: `maxBytes` acotado, abortar archivos grandes, rate limiting, authz por caller/tenant; digest calculado por servidor en bytes exactos (si difiere, rechazo); `pipelineKey` opaco sin path ni acceso cruzado; storage durable atómico con archivo temporal fsync + rename o blob duradero, immutable y checked-on-read; referencias y GC tras retención/pins; no almacenamiento implícito en Git ni en cwd de Studio. Contenido de snapshot no es secreto por sí solo pero podría contener credenciales; no imprimir ni exportar sin permiso.

**Mejor encaje de core:** `PipelineCatalog` evoluciona de `resolve(key): Path` hacia contenido/handle preparado que permita `ResolvedScript(name,bytes,digest)`; alternativa compatible inicial: almacén CAS servido con paths solo INTERNOS de Fabric, con declaración de keys dinámica + atomicidad. Elegir mediante ensayo real y no romper el catálogo de Jenkins. A largo plazo trabajar con `PipelineSourceRef` tipado, no mezclar key con ruta.

**Importante**: el registry actual toma `knownPipelines` en constructor; inyección del catálogo después del arranque obliga refactor a política `PipelineAdmissionCatalog` compartida, no `Set<String>` snapshot. `LocalRunControl.resumeQueued` y `RunAdmission` deben preservar digest/identidad exacta. Si el RPC `PreparePipeline` termina y `StartRun` falla, el snapshot preparado no cuenta como run y se retiene/GC por política.

**Riesgos:** symlink/path traversal, TOCTOU, overwrite CAS, versiones de formato, dedupe multi-tenant, observación de SHA ajeno, insuficiencia de cuota, caída durante escritura. Rechazos tipados sin transformar errores de red en `NotFound`.

## F2: observación y consola

- Reutilizar `ObserveRun` (`ProjectionSource.readAfter`) y `ReadConsole` (`ConsoleSource.read`) existentes; dos cursors distintos, uno por stream/fuente.
- La composición productiva `WorkerRun.facts()` se bloquea hasta final y `LocalRunControl.tail()` publica después de `facts()`: **no prometer observación live** sin cambiar ese camino (un `LiveRunObserver`/fact sink duradero incremental o mecanismo SDK). Al publicar por lotes conservar cursor productor `sourceCursor`, cursor durable `durablyAcceptedCursor` y `deliveredSequence`; persistir antes de avanzar ACK.
- Si se pide stage tree completo, proponer `GetRunProjection(runId)` desde el **único** fold existente (`LiveProjectionReader`/`RunProjection`) y versión de esquema; no duplicar reducers en Studio. `GetRun` seguirá devolviendo el resumen ligero.
- Consola `ConsoleRef` vinculada a `FabricRunId` + byteOffset, nunca `readAllBytes` de log completo ni compensación basada en `text.length` (UTF-8).
- El estado `RunState.Lost` y los refusals `UnmappedEvent`, `EventVersionTooNew`, `UnknownRun` siempre visibles.

## F3: interacciones, capacidades y metadatos

- `ResolveInteraction` ya existe y `RunRegistry.resolve()` persiste respuesta, pero no hay entrega al worker evidenciada por el puerto `WorkerSession`. Construir un **E2E contra PipelineK real** que emite input, espera, acepta respuesta y continúa. Si no pasa, capability `interaction.resolve.effective = false` y no exponer affordance de responder como efectiva.
- `GetRuntimeCapabilities`/`GetExecutionEnvironment` (nombre no fijado) es candidato solo si se implementa contra runtime real: versión digest, API range, plugin digests, lista steps, sandbox, inspección/analysis, capacidades de observación/cancelación/interacción. No inferir disponibilidad desde ZIP filenames.
- Nuevos RPC: `NorthboundOperation` cerrado, `PeerAuthenticator`, client + server + codec + proto, ACL y error transport tipados, compat N/N-1, feature negotiation.

## Normas de distribución y contrato

Publicar `FabricClient` + contratos de dominio + codec/proto requeridos mediante coordenadas JVM resolubles para consumer Studio, sin acoplarlo a servidor/worker; POM y dependencias transitivas reales. Elegir Maven Central público si cumple la política y permisos, o Nexus/GitHub Packages como canal explícitamente configurado; certificar resolución *remota* (`mavenLocal` excluido). La versión PK sellada es una dependencia de Fabric, no SDK incorporado a Studio para lanzar.

## No objetivos

No añadir gRPC a PipelineK core, no convertir Studio en broker de workers, no introducir ejecución dinámica sin authz ni escribir un sistema de scheduling nuevo. No abrir Backstage B2 ni J4 worker carrier para probar el camino Studio→Fabric; servidor actual local permite vertical real sin esos saltos.
