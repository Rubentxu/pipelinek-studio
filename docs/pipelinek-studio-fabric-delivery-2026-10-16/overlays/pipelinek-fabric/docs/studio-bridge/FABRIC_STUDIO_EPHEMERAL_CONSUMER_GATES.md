# Fabric — ensayos de contrato mínimos del consumidor Studio

Los escenarios de aquí se ejecutan como **UAT/E2E/AAT efímeros de hito**, almacenados fuera de repo, y se eliminan al cerrar tras capturar evidencia. No confundir estas recetas con tests ejecutados. La suite permanente de Fabric conserva leyes críticas y contratos de gRPC/proyecciones existentes, no duplica un harness completo Studio.

| Riesgo | Prueba efímera discriminante | Contrato permanente si no está cubierto |
|---|---|---|
| Registry admite mismo commandId pero LocalRunControl relanza | Dos start gRPC concurrentes y marcador único con worker PK real; repetir tras restart | Test de decisión de dispatch durable y no relanzamiento |
| catálogo preparado vs snapshot Studio | PreparePipeline → StartRun en proceso distinto y recuperación exacta del mismo SHA | Ley CAS inmutable + ACL, resolución y restart |
| parámetros admitidos pero no entregados | Text/Flag/Choice→sintaxis PK compatible→salida real distinguible | Conformance pipeline parameters ↔ worker work |
| `ObserveRun` no es realmente live | Primer stage emitido antes del terminal y dos watchers concurrentes | Ley de entrega incremental/durable cursor |
| `ResolveInteraction` solo almacena en registry | PK espera pregunta real; gRPC resuelve; PK continúa | E2E de respuesta en capa worker si capacidad anunciada |
| `GetRunProjection`/capabilities incompletos | Cliente oficial conoce `Unstable` y `Lost`, step externo visible | Codec exhaustivo y versión soportada |
| TLS ACL con RPC nuevo | Bearer con/sin permiso PreparePipeline, CA válida/inválida | Test de autorización `NorthboundOperation` |

Iniciar cada hito con `delivery-first-testing` intent `feature`+`change-impact`, usar `ephemeral-uat`, cerrar con `regression-promotion`, después `merge`, `integration`, `release`. No ejecutar `historical-test-impact` o `cross-repo-consumer` como lentes ready: figuran `planned` en skill.

**Refs existentes:** `ROADMAP.md` J2/J3, `docs/fabric-coordinated-evolution/coordination/PAIR_RELEASE_FLOW.md`, `docs/fabric-coordinated-evolution/acceptance/{UAT,AAT,FITNESS}.md`, `docs/decisions/ADR-0011-fact-read-contract.md`.
