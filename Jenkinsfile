pipeline {

    agent any

    options {
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
    }

    environment {
        APP_IMAGE = 'printerra:local'
        PRINTERRA_ENV = 'C:/Jenkins/printerra/.env'
    }

    triggers {
        pollSCM('H/5 * * * *')
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Check Docker') {
            steps {
                bat 'docker version'
                bat 'docker compose version'
            }
        }

        stage('Build Docker Image') {
            steps {
                bat 'docker build -t %APP_IMAGE% .'
            }
        }

        stage('Deploy Containers') {
            steps {
                bat 'docker compose --env-file "%PRINTERRA_ENV%" -p printerra-test -f compose.prod.yml up -d --wait'
            }
        }

        stage('Verify Deployment') {
            steps {
                bat 'docker compose --env-file "%PRINTERRA_ENV%" -p printerra-test -f compose.prod.yml ps'
            }
        }
    }

    post {

        success {
            echo 'Printerra successfully deployed!'
        }

        failure {
            echo 'Printerra deployment failed!'
        }
    }
}