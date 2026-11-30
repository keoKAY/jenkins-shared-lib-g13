
import utils.tools.ProjectDetector
import utils.tools.DockerfileManager

def call(Map config = [:]) {

    String projectPath = config.projectPath ?: "."

    def detector = new ProjectDetector(this)

    def project = detector.detect(projectPath)

    def dockerfileManager = new DockerfileManager(this)

    dockerfileManager.generate(project)

    return project.toMap()
}
