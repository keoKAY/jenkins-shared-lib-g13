
//sonarScanV2
def call(Map config = [:]){
    def projectKey = config.projectKey
    def command = config.command
    def version = config.version 

    if (!projectKey || !command){
        error "Sonar Scan required Command and Project Key "
    }
    
     withSonarQubeEnv(credentialsId: 'SONAR-TOKEN',
         installationName: 'sonar-scanner') {
            sh """
                ${command}
            """

            

    }
     // Webhook Configuration inside Sonarqube Server 
        def qg = waitForQualityGate()
        if ( qg.status != 'OK'){
            sh """
            echo " No need to build since you QG is failed "
            """

            currentBuild.result='FAILURE'
            error("Quality Gate is Failed !! ")
            return 
        }else {
            // quality gate is passed ! 
            echo "Quality of code is okay!! "
            currentBuild.result='SUCCESS'
                    }
}