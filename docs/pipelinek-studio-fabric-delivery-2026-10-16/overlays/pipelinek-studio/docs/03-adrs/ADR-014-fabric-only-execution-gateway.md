# ADR-014 — Fabric es el único backend de ejecución de Studio

**Estado:** PROPOSED — ratificar y registrar transición de ADR-002. **Fecha:** 2026-10-16.

## Contexto

`ADR-002-single-runtime-runner.md` protege la unicidad de PipelineK, pero permite que Studio lance un proceso aislado. Ya existe `FabricClient` gRPC con start/cancel/read/watch y el motor/worker Fabric. Mantener los dos ejecutores permitiría deriva de semántica, dobles escritores y duplicación de recovery, credenciales y logs.

## Decisión

Studio conserva editor/experimentos/snapshots/escenarios/clientes. **Fabric** es propietario de admisión, agenda de ejecución, workers, recuperación, hechos, consola y resultado; **PipelineK** es propietario del runtime y su semántica. En producción Studio no crea procesos PipelineK ni escribe `run.db`. Un `StudioFabricGateway` aplicación no importa gRPC; el adapter `FabricClient` es su única implementación productiva. Fabric inaccesible = indisponibilidad explícita. No fallback local.

## Alternativas rechazadas

1. Dos backends local/Fabric intercambiables en Studio: duplica oráculos y topologías, crea divergencia.
2. Cliente generado Protobuf en cada interfaz: filtra infraestructura a UI y duplica codecs.
3. Mover lógica de Studio a Fabric: acopla plataforma a casos de UX, invierte ownership.

## Consecuencias y migración

- Sustituir gradualmente `PipelineRunnerPort`, `PipelineKRunReadPort`, `PipelineKOutputReadPort` por gateway, y retirar antiguos cuando no tengan consumidores.
- Mantener lectura legacy de metadatos históricos solamente si tiene uso probado.
- Coordinar nuevos RPC con Fabric y su roadmap; tests legales de arquitectura deben impedir `ProcessBuilder`/escritura en `run.db` bajo paquetes Studio.

## Leyes

A. Un evento final solo procede de observación Fabric. B. Fallo TLS no activa runner local. C. No aparece ninguna dependencia de Fabric en `studio-domain`. D. Un run real muestra el mismo `FabricRunId` vía Web/CLI/MCP.

**Referencias:** `../../ROADMAP.md`, `../01-architecture/ARCHITECTURE.md`, `ADR-002-single-runtime-runner.md`, `ADR-003-sqlite-output-authorities.md`, Fabric `adapters/control-api/client`.
