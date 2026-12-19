@Library('shared-lib@master') _
pipeline {
    agent any 
    tools {
        nodejs 'node-v22'
    }
      environment{
        DH_IMAGE="reactjs-special-g13"
        TAG="v1.0.${env.BUILD_NUMBER}"
        FULL_IMAGE="${DH_IMAGE}:${TAG}"

         // trivy scan configuration 
        TRIVY_IMAGE="aquasec/trivy:latest"
        TRIVY_SEVERITY="CRITICAL,HIGH"
    }
    stages {
        stage('Code Checkout') {
            steps {
                // git clone url branch:master
                git 'https://github.com/keoKAY/reactjs-devop8-template'
            }
        }

        stage("Install Dependencies "){
            steps{
                sh "npm ci" // clean install  
            }
        }
        stage("OWSAP Dependency Check"){
            steps{
            
                script{
                    dependencyScan(
                        name: "${env.JOB_NAME}", 
                        scanPath: '.', 
                        reportDir: 'dependency-check-report', 
                        scanExcludes: [
                                '**/node_modules/**',
                                '**/build/**',
                                '**/dist/**',
                                '**/.next/**',
                                '**/coverage/**',
                                '**/.git/**'
                        ]
                    )
                }
            }
        }
        stage("Code Scan"){
            when{
                expression { false }
            }
            environment {
                scannerHome= tool 'sonar-scanner' 
            }  
            steps{
                script{
                    def key="reactjs-devops13-template"
                    sonarScanV2(
                    projectKey: "${key}",
                    command: "${scannerHome}/bin/sonar-scanner \
                            -Dsonar.projectKey=${key}", 
                    version: "1.0.0"
                    )
                }
            }
        }
       
        stage("Build"){
            steps{
               script{
                def imageName = dockerBuild(
                    imageName: "${FULL_IMAGE}", 
                    imageTag: 'v1.0.0',
                    dockerfile: "lib.Dockerfile" ,
                    template: "react.Dockerfile"
                )
                
               }
            }
        }

        stage("Trivy Image Scan"){
            steps{
                sh """
                docker run --rm \
                    -v /var/run/docker.sock:/var/run/docker.sock \
                    -v trivy-cache:/root/.cache/ \
                    ${TRIVY_IMAGE} image \
                    --scanners vuln \
                    --severity ${TRIVY_SEVERITY} \
                    --ignore-unfixed \
                    --format table \
                    ${FULL_IMAGE}
                """
            }
        }
        stage("Trivy Image Scan & Report "){
            steps{
                script{
                    // load the custom HTML template from the shared library (resources/trivy/html.tpl)
                    writeFile(
                        file: 'trivy-templates/html.tpl',
                        text: libraryResource('trivy/html.tpl')
                    )
                    // stylesheet must sit next to trivy-report.html: Jenkins' default CSP blocks
                    // inline <style> but allows CSS files served from Jenkins itself
                    writeFile(
                        file: 'trivy-report.css',
                        text: libraryResource('trivy/trivy-report.css')
                    )

                    sh """
                    echo "Generating Trivy JSON report..."

                    docker run --rm \
                    -v /var/run/docker.sock:/var/run/docker.sock \
                    -v trivy-cache:/root/.cache/ \
                    -v "\$PWD:/workspace" \
                    -w /workspace \
                    ${TRIVY_IMAGE} image \
                    --scanners vuln \
                    --severity ${TRIVY_SEVERITY} \
                    --ignore-unfixed \
                    --exit-code 1 \
                    --format json \
                    --output trivy-report.json \
                    ${FULL_IMAGE}

                    SCAN_STATUS=\$?

                    echo "Generating Trivy HTML report..."

                    docker run --rm \
                    -v /var/run/docker.sock:/var/run/docker.sock \
                    -v trivy-cache:/root/.cache/ \
                    -v "\$PWD:/workspace" \
                    -w /workspace \
                    ${TRIVY_IMAGE} image \
                    --scanners vuln \
                    --severity ${TRIVY_SEVERITY} \
                    --ignore-unfixed \
                    --format template \
                    --template "@/workspace/trivy-templates/html.tpl" \
                    --output trivy-report.html \
                    ${FULL_IMAGE}

                    HTML_STATUS=\$?

                    if [ \$HTML_STATUS -ne 0 ]; then
                        exit \$HTML_STATUS
                    fi

                    exit \$SCAN_STATUS

                    """
                }

            }
        }
        

    
    }
    post {
        always{
            // store file in build for us to view 
             archiveArtifacts(
                artifacts: 'trivy-report.*',
                allowEmptyArchive: true,
                fingerprint: true
            )
            publishHTML(target: [
                reportName: 'Trivy Security Report',
                reportDir: '.',
                reportFiles: 'trivy-report.html',
                reportTitles: 'Container Vulnerability Report',
                keepAll: true,
                alwaysLinkToLastBuild: true,
                allowMissing: true
            ])
        }
    }
}


