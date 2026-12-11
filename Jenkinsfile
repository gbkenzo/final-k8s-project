pipeline {
    agent any
    options {
        skipDefaultCheckout()
    }
    tools {
        maven 'Maven3'
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Test') {
            steps {
                sh 'mvn -B clean test'
            }
        }
        stage('Build JAR') {
            steps {
                sh 'mvn -B package -DskipTests'
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }
        stage('Upload to Nexus') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'nexus-credentials',
                    usernameVariable: 'NEXUS_USER', passwordVariable: 'NEXUS_PASSWORD')]) {
                    sh 'mvn -B -s maven-settings.xml deploy:deploy-file -Dfile=target/final-webapp-1.0-SNAPSHOT.jar -DpomFile=pom.xml -DrepositoryId=nexus -Durl=http://nexus:8081/repository/maven-snapshots/'
                }
            }
        }
    }
}
