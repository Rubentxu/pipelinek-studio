// C1.5 (2026-10-12): pipeline-hello — golden fixture
pipeline {
    stages {
        stage("hello") {
            echo("hello from pipeline-kotlin v2")
        }
    }
}
