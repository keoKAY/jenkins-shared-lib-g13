@Library('shared-lib@master') _
pipeline {
    agent any 
    stages {
        stage('Code Checkout') {
            steps {
                // git clone url branch:master
                git 'https://github.com/keoKAY/reactjs-devop8-template'
            }
        }
        stage("Code Scan V2"){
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
        stage("Code Scan"){
            when { 
                expression {false }
            }
            environment {
                scannerHome= tool 'sonar-scanner' 
            }
            steps{
                script{
                    def projectKey = 'reactjs-devops13-template' 
                    def projectName = 'ReactjsDevOps13template'
                    def projectVersion = '1.0.0'  
                    sonarScan("${projectName}","${projectKey}","${projectVersion}")
                }      
            }        
            }
                

 
        
        stage("Build"){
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


