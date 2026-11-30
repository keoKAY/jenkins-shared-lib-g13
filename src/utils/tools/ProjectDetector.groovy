package utils.tools; 
import groovy.json.JsonSlurperClassic 

class ProjectDetector implements Serializable {

    private final def steps
    ProjectDetector(def steps) {
        this.steps = steps
    }

    /**
     * Detect a project.
     *
     * @param projectPath Explicit application directory.
     *                   Use "." to scan the repository.
     */
    ProjectInfo detect(String projectPath = ".") {

        String root = projectPath ?: "."

        steps.echo "Scanning project: ${root}"

        List<String> files = findProjectFiles(root)

        if (files.isEmpty()) {
            steps.error("No supported project files found in ${root}")
        }

        List<ProjectInfo> candidates = []

        // Group build files by application directory.
        Set<String> directories = files.collect {
            def parent = it.contains("/")
                ? it.substring(0, it.lastIndexOf("/"))
                : "."

            parent
        } as Set

        directories.each { dir ->

            def pom = fileAt(files, dir, "pom.xml")
            def gradle = fileAt(files, dir, "build.gradle")
            def gradleKts = fileAt(files, dir, "build.gradle.kts")
            def packageJson = fileAt(files, dir, "package.json")
            def requirements = fileAt(files, dir, "requirements.txt")
            def pyproject = fileAt(files, dir, "pyproject.toml")
            def dockerfile = fileAt(files, dir, "Dockerfile")

            // Spring Boot - Maven
            if (pom && isSpringMaven(pom)) {
                candidates << new ProjectInfo(
                    type: ProjectType.SPRING_MAVEN.name(),
                    buildTool: "Maven",
                    language: "Java",
                    framework: "Spring Boot",
                    projectPath: dir,
                    dockerfileTemplate: "spring/Dockerfile.maven"
                )
            }

            // Spring Boot - Gradle
            else if (gradle && isSpringGradle(gradle)) {
                candidates << new ProjectInfo(
                    type: ProjectType.SPRING_GRADLE.name(),
                    buildTool: "Gradle",
                    language: "Java",
                    framework: "Spring Boot",
                    projectPath: dir,
                    dockerfileTemplate: "spring/Dockerfile.gradle"
                )
            }

            // Spring Boot - Gradle Kotlin DSL
            else if (gradleKts && isSpringGradle(gradleKts)) {
                candidates << new ProjectInfo(
                    type: ProjectType.SPRING_GRADLE_KTS.name(),
                    buildTool: "Gradle Kotlin DSL",
                    language: "Java",
                    framework: "Spring Boot",
                    projectPath: dir,
                    dockerfileTemplate: "spring/Dockerfile.gradle-kts"
                )
            }

            // JavaScript / React / Next.js / Node.js
            if (packageJson) {
                candidates << detectJavaScript(packageJson, dir)
            }

            // Python
            if (requirements || pyproject) {
                candidates << new ProjectInfo(
                    type: ProjectType.PYTHON.name(),
                    buildTool: pyproject ? "PyProject" : "Pip",
                    language: "Python",
                    framework: "Python",
                    projectPath: dir,
                    dockerfileTemplate: "python/Dockerfile"
                )
            }

            // Existing Dockerfile - fallback
            if (dockerfile && candidates.every {
                it.projectPath != dir
            }) {
                candidates << new ProjectInfo(
                    type: ProjectType.DOCKER.name(),
                    buildTool: "Docker",
                    language: "Unknown",
                    framework: "Custom",
                    projectPath: dir,
                    dockerfileTemplate: ""
                )
            }
        }

        if (candidates.isEmpty()) {
            steps.error("Unable to identify a supported project.")
        }

        if (candidates.size() > 1) {
            String detected = candidates.collect {
                "${it.type} at ${it.projectPath}"
            }.join("\n")

            steps.error("""
Multiple applications detected.

${detected}

Please specify PROJECT_PATH to select one application.
""")
        }

        ProjectInfo result = candidates[0]

        steps.echo """
====================================
PROJECT DETECTION RESULT
====================================
Type       : ${result.type}
Framework  : ${result.framework}
Language   : ${result.language}
Build Tool : ${result.buildTool}
Path       : ${result.projectPath}
Dockerfile : ${result.dockerfileTemplate}
====================================
"""

        return result
    }

    /**
     * Find relevant project files.
     * Excludes generated directories and dependencies.
     */
    private List<String> findProjectFiles(String root) {

        String safeRoot = root.replace("'", "'\\''")

        String output = steps.sh(
            script: """
                find '${safeRoot}' -type f \\
                \\( -name pom.xml \\
                -o -name build.gradle \\
                -o -name build.gradle.kts \\
                -o -name package.json \\
                -o -name requirements.txt \\
                -o -name pyproject.toml \\
                -o -name Dockerfile \\) \\
                -not -path '*/.git/*' \\
                -not -path '*/node_modules/*' \\
                -not -path '*/target/*' \\
                -not -path '*/build/*' \\
                -not -path '*/.gradle/*' \\
                | sort
            """,
            returnStdout: true
        ).trim()

        return output ? output.readLines().collect {
            it.replaceFirst(/^\\.\\//, "")
        } : []
    }

    private String fileAt(List<String> files, String dir, String name) {
        String path = dir == "." ? name : "${dir}/${name}"
        return files.contains(path) ? path : null
    }

    private boolean isSpringMaven(String path) {
        String content = steps.readFile(file: path)

        return content.contains("spring-boot") ||
               content.contains("org.springframework.boot")
    }

    private boolean isSpringGradle(String path) {
        String content = steps.readFile(file: path)

        return content.contains("org.springframework.boot") ||
               content.contains("spring-boot")
    }

    /**
     * Detect frontend and Node.js projects from package.json.
     */
    private ProjectInfo detectJavaScript(String path, String dir) {

        def json = new JsonSlurperClassic().parseText(
            steps.readFile(file: path)
        )

        Map dependencies = [:]
        dependencies.putAll(json.dependencies ?: [:])
        dependencies.putAll(json.devDependencies ?: [:])

        String type
        String framework
        String template

        if (dependencies.containsKey("next")) {
            type = ProjectType.NEXTJS.name()
            framework = "Next.js"
            template = "nextjs/Dockerfile"
        }
        else if (dependencies.containsKey("react")) {
            type = ProjectType.REACT.name()
            framework = "React.js"
            template = "react/Dockerfile"
        }
        else {
            type = ProjectType.NODEJS.name()
            framework = "Node.js"
            template = "node/Dockerfile"
        }

        return new ProjectInfo(
            type: type,
            buildTool: "NPM",
            language: "JavaScript",
            framework: framework,
            projectPath: dir,
            dockerfileTemplate: template
        )
    }
}
