// C1.5 (2026-10-12): pipeline-unicode — golden fixture
pipeline {
    stages {
        stage("unicode") {
            echo("café — 漢字 — 🦊")
        }
    }
}
