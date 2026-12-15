// C1.5 (2026-10-12): pipeline-fail — golden fixture
pipeline {
    stages {
        stage("fail-with-marker") {
            sh("echo MARKER_FAIL_STDOUT; exit 1")
        }
    }
}
