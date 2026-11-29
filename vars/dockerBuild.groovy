// dockerBuild.groovy 
// TODO: Add project detector class from src 

def call(Map config = [:]){
    def imageName = config.imageName
    def imageTag = config.imageTag ?: "1.0.${env.BUILD_NUMBER}"
    def dockerfile = config.dockerfile ?: 'Dockerfile'
    def template = config.template // dockerfile stored in lib ex. spring.Dockerfile 

    if(!imageName){
        error "ImageName is required! "
    }
    //
    if(!fileExists(dockerfile) && template){

        //template (spring.Dockerfile, react.Dockerfile)
        def content = libraryResource("docker/${template}")
        // create a file inside the workspace 
        writeFile(
            file: dockerfile
            text: content  
        )
    }

    if(!fileExists(dockerfile)){
        error "${dockerfile} is NOT FOUND!! "
    }
    def fullImageName = "${imageName}:${imageTag}"
    sh """
    docker build -t ${fullImageName} -f ${dockerfile} .
    """
    
    echo "Docker image built: ${fullImageName}"
    return fullImageName

}