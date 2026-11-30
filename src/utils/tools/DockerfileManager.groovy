
package utils.tools; 

// TODO: fixed the resources directory for this project 
class DockerfileManager implements Serializable {

    private final def steps

    DockerfileManager(def steps) {
        this.steps = steps
    }

    def generate(ProjectInfo project) {

        if (!project.dockerfileTemplate) {
            steps.echo "Project already has a custom Dockerfile."
            return
        }

        String destination =
            project.projectPath == "."
                ? "Dockerfile"
                : "${project.projectPath}/Dockerfile"

        if (steps.fileExists(destination)) {
            steps.echo "Existing Dockerfile found: ${destination}"
            return
        }

        String resourcePath =
            "dockerfiles/${project.dockerfileTemplate}"

        steps.echo "Loading Dockerfile: ${resourcePath}"

        String content = steps.libraryResource(resourcePath)

        steps.writeFile(
            file: destination,
            text: content
        )

        steps.echo "Dockerfile generated at ${destination}"
    }
}
