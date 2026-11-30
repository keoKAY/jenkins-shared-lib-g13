
@Library('devsecops-shared-library') _

pipeline {

    agent any

    parameters {
        string(
            name: 'PROJECT_PATH',
            defaultValue: '.',
            description: 'Application directory'
        )
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Project Detection') {
            steps {
                script {

                    def project = detectProject(
                        projectPath: params.PROJECT_PATH
                    )

                    env.PROJECT_TYPE = project.type
                    env.BUILD_TOOL = project.buildTool
                    env.PROJECT_DIR = project.projectPath

                    echo "Detected: ${project.type}"
                }
            }
        }

        stage('Build Docker Image') {
            steps {
                script {

                    dir(env.PROJECT_DIR) {

                        docker.build(
                            "myapp:${BUILD_NUMBER}",
                            "-f Dockerfile ."
                        )
                    }
                }
            }
        }
    }
}
