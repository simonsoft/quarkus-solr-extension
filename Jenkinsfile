/*
 * Canonical Multibranch Maven pipeline for Java/Quarkus repositories (CMS-2050).
 *
 * Source of truth: simonsoft-agents/jenkins/java-quarkus/Jenkinsfile
 * Policy and setup: simonsoft-agents/docs/maven-versioning.md
 * Copy this file unchanged to the repository root. It needs no per-repo edits.
 *
 * Version policy (pom.xml revision 4.1-SNAPSHOT), implemented by the shared library
 * simonsoft-agents (jenkins/library, step buildVersion.maven):
 *   cms / main / master      -> 4.1-SNAPSHOT,         verify + deploy
 *   maintenance/4.0.x        -> 4.0-SNAPSHOT,         verify + deploy
 *   PR #123                  -> 4.1-PR123-SNAPSHOT,   verify + deploy
 *   tag v4.1.2               -> 4.1.2,                verify + deploy
 *   any other branch         -> 4.1-SNAPSHOT,         verify only
 *
 * Jenkins discovers only cms/main/master, maintenance/MAJOR.MINOR.x, PRs and tags; the
 * verify-only case guards against a misconfigured discovery filter.
 *
 * The root POM must use Maven CI-friendly versioning:
 *   <version>${revision}</version>
 *   <properties><revision>4.1-SNAPSHOT</revision></properties>
 *
 * Maven runs inside withMaven so Jenkins records consumed dependencies,
 * produced artifacts, fingerprints, and the Pipeline Maven dependency graph.
 *
 * The post block reports Testcontainers containers that the build left running, in
 * the log and to Slack (Slack Notification plugin). It removes them where the node has
 * /etc/jenkins-builder/remove-leftover-test-containers; otherwise the podman-reaper job does.
 *
 * withMaven gets the Jenkins tool installations (Manage Jenkins -> Tools), both
 * installed automatically: 'maven-3.9' from Apache, 'jdk-21' from adoptium.net
 * (Eclipse Temurin). It sets PATH and JAVA_HOME for each Maven run. A tools {}
 * block is not enough: withMaven then uses the node's own Java.
 */

// Global Pipeline Library (Manage Jenkins -> System), see docs/maven-versioning.md.
@Library('simonsoft-agents') _

pipeline {
    agent any

    options {
        // A Multibranch child job publishes one stable Maven coordinate. Do not let
        // two builds of the same PR/branch/tag race while publishing that coordinate.
        disableConcurrentBuilds()
        timestamps()
    }

    environment {
        // Jenkins tool installations (Manage Jenkins -> Tools), used by every withMaven.
        MAVEN_TOOL = 'maven-3.9'
        JDK_TOOL = 'jdk-21'
    }

    // Values derived in "Determine version" are set on env from the script block.
    // Do not declare them in the environment {} directive: declarative environment
    // values cannot be overwritten from script, so they would stay empty.

    stages {
        stage('Determine version') {
            steps {
                script {
                    // Read the literal revision property of pom.xml. No Maven run: it would need
                    // repository settings and is not part of the dependency graph.
                    def pomRevision = readMavenPom(file: 'pom.xml').properties['revision']

                    // apply: env.BUILD_KIND, env.BUILD_VERSION and the display name.
                    def version = buildVersion.apply(buildVersion.maven(pomRevision))

                    // Only PR and tag builds override the pom.xml revision.
                    env.MAVEN_REVISION_ARG = (version == pomRevision) ? '' : "-Drevision=${version}"

                    testContainers.register()
                }
            }
        }

        stage('Verify') {
            steps {
                withMaven(maven: env.MAVEN_TOOL, jdk: env.JDK_TOOL, traceability: true) {
                    sh 'mvn ${MAVEN_REVISION_ARG} clean verify'
                }
            }
        }

        stage('Deploy Maven artifacts') {
            when {
                expression { env.BUILD_KIND != 'branch' }
            }
            steps {
                withMaven(maven: env.MAVEN_TOOL, jdk: env.JDK_TOOL, traceability: true) {
                    // Verify has already run. Maven still executes the lifecycle needed
                    // for deploy, but tests are not run a second time.
                    sh 'mvn ${MAVEN_REVISION_ARG} -DskipTests deploy'
                }
            }
        }
    }

    post {
        always {
            script {
                testContainers.reportLeftovers()
            }
        }
    }
}
