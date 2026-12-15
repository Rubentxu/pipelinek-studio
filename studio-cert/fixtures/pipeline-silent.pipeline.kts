// C1.5 (2026-10-12): pipeline-silent — golden fixture
pipeline {
    stages {
        stage("silent") {
            sh("true")
        }
    }
}
