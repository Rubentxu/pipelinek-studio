// C1.5 (2026-10-12): pipeline-two-stages — golden fixture
pipeline {
    stages {
        stage("first") {
            echo("stage-one-ok")
        }
        stage("second") {
            sh("echo MARKER_FAIL_SECOND; exit 1")
        }
    }
}
