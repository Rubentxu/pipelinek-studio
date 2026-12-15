// Minimal pipeline: a single stage with one echo step.
pipeline {
    stages {
        stage("hello") {
            echo("hello from pipeline-kotlin v2")
        }
    }
}
