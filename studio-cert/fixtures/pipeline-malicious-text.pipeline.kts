// C1.5 (2026-10-12): pipeline-malicious-text — golden fixture
pipeline {
    stages {
        stage("untrusted-text") {
            echo("<script>alert('xss')</script>")
            echo("\u001B[31mRED\u001B[0m https://attacker.example/steal?token=xyz")
        }
    }
}
