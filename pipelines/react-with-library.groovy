@Library('shared-lib@master') _
pipeline {
    agent any 
    tools {
        nodejs 'node-v22'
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
            when{
                expression { false }
            }
            steps{
               script{
                def imageName = dockerBuild(
                    imageName: 'lib-react-jenkin', 
                    imageTag: 'v1.0.0',
                    dockerfile: "lib.Dockerfile" ,
                    template: "react.Dockerfile"
                )
                
               }
            }
        }
    
    }
}


