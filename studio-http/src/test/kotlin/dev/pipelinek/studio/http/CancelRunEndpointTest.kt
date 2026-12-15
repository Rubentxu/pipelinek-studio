package dev.pipelinek.studio.http

import dev.pipelinek.studio.application.ports.*
import dev.pipelinek.studio.domain.*
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * POST /runs/{runId}/cancel — the wire contract every adapter mirrors:
 *  - a cancellable run is acknowledged with 200 {acknowledged: true}
 *  - an already-terminal run is refused with the typed conflict
 *    409 RUN_TERMINAL, so MCP and CLI clients surface the same code
 *    the HTTP layer returns instead of a second, divergent verdict
 */
class CancelRunEndpointTest {

    private val runUuid = "11111111-1111-4111-8111-111111111111"

    private fun wiringWithCancel(cancelResult: CancellationResult): () -> dev.pipelinek.studio.application.usecases.Wiring {
        val metadata = object : StudioMetadataPort {
            override fun findExperiment(id: ExperimentId) = null
            override fun findSnapshot(id: SnapshotId) = null
            override fun findScenario(id: ScenarioId) = null
            override fun findRun(id: RunId) = null
            override fun listRuns(state: RunState?, limit: Int, offset: Int): List<RunBindingSnapshot> = emptyList()
            override fun saveSnapshot(snap: SourceSnapshot) { /* noop */ }
            override fun loadSnapshotSource(id: SnapshotId): ByteArray? = null
            override fun saveExperiment(experiment: Experiment) { /* noop */ }
            override fun persistRunBinding(binding: RunBinding) { /* noop */ }
            override fun transitionRunState(studioRunId: RunId, newState: RunState) { /* noop */ }
            override fun listScenarios(limit: Int, offset: Int): List<ScenarioSnapshot> = emptyList()
            override fun saveScenario(scenario: SourceScenario) { /* noop */ }
        }
        val runner = object : PipelineRunnerPort {
            override fun submit(req: RunRequest): SubmissionResult =
                SubmissionResult.Admitted("upstream-1", java.nio.file.Path.of("/tmp/ctrl"))
            override fun cancel(runId: RunId): CancellationResult = cancelResult
            override fun status(runId: RunId): RunHandleStatus = RunHandleStatus.Unknown("stub")
        }
        val noopRead = object : RunReadPort {
            override fun events(runId: RunId, after: EventCursor?, limit: Int) = RunReadResult.Unknown("stub")
            override fun state(runId: RunId) = RunReadResult.Unknown("stub")
        }
        val noopOutput = object : OutputReadPort {
            override fun read(runId: RunId, cursor: OutputCursor?, bytes: Int) = OutputReadResult.UnknownStream("stub")
        }
        val noopIdem = object : IdempotencyPort {
            override fun lookup(scope: String, key: String, requestDigestSha256: String) =
                IdempotencyLookupResult.NotFound
            override fun record(scope: String, key: String, operationId: OperationId, requestDigestSha256: String, responseRef: String?) =
                IdempotencyRecordResult.Recorded
        }
        val noopRuntime = object : PipelineKRuntimePort {
            override fun describe() = RuntimeDescriptorResult.Unavailable
        }
        // The cancel wiring builds its dedup-release use case eagerly,
        // so the wiring needs a DedupKeyPort even though this test
        // never reaches a dedup release.
        val noopDedup = object : DedupKeyPort {
            override suspend fun findByDedupKey(dedupKey: String): DedupedRunSnapshot? = null
            override suspend fun release(studioRunId: RunId): Boolean = false
        }
        return {
            dev.pipelinek.studio.application.usecases.Wiring(
                metadata, runner, noopRead, noopOutput, noopIdem, noopRuntime,
                dedupKeyPort = noopDedup,
            )
        }
    }

    @Test
    fun `cancel a running run returns 200 acknowledged`() = testApplication {
        application {
            StudioHttpModule(wiringWithCancel(CancellationResult.CancelRequested), runReadFactory = null).install(this)
        }
        val r = hostClient().post("/runs/$runUuid/cancel")
        assertEquals(HttpStatusCode.OK, r.status)
        val body = r.bodyAsText()
        assertTrue(body.contains("\"acknowledged\":true"), "expected acknowledgement, got: $body")
    }

    @Test
    fun `cancel a terminal run returns the typed 409 RUN_TERMINAL`() = testApplication {
        application {
            StudioHttpModule(
                wiringWithCancel(CancellationResult.AlreadyTerminal("SUCCEEDED")),
                runReadFactory = null,
            ).install(this)
        }
        val r = hostClient().post("/runs/$runUuid/cancel")
        assertEquals(HttpStatusCode.Conflict, r.status)
        val body = r.bodyAsText()
        assertTrue(body.contains("\"code\":\"RUN_TERMINAL\""), "expected typed RUN_TERMINAL code, got: $body")
        assertTrue(body.contains("SUCCEEDED"), "expected the final state in the refusal, got: $body")
    }
}
