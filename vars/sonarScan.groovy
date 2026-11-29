
// SonarScan.groovy
def call(String name,String key ,String version){
        withSonarQubeEnv(credentialsId: 'SONAR-TOKEN',
         installationName: 'sonar-scanner') {
                script{
                    sh """
                    ${scannerHome}/bin/sonar-scanner \
                    -Dsonar.projectKey=${key} \
                    -Dsonar.projectName="${name}" \
                    -Dsonar.projectVersion=${version} \
                     """   
                        
                        }
            }
}