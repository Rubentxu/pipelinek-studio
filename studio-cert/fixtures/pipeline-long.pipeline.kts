// C1.5 (2026-10-12): pipeline-long — golden fixture
pipeline {
    stages {
        stage("long") {
            sh("sleep 30")
        }
    }
}
