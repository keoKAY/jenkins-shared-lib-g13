
package utils.tools; 

class ProjectInfo implements Serializable {

    String type
    String buildTool
    String language
    String framework
    String projectPath
    String dockerfileTemplate

    ProjectInfo(Map data = [:]) {
        this.type = data.type ?: "UNKNOWN"
        this.buildTool = data.buildTool ?: "UNKNOWN"
        this.language = data.language ?: "UNKNOWN"
        this.framework = data.framework ?: "UNKNOWN"
        this.projectPath = data.projectPath ?: "."
        this.dockerfileTemplate = data.dockerfileTemplate ?: ""
    }

    Map toMap() {
        return [
            type: type,
            buildTool: buildTool,
            language: language,
            framework: framework,
            projectPath: projectPath,
            dockerfileTemplate: dockerfileTemplate
        ]
    }
}
