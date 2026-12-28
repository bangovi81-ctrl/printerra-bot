pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        timeout(time: 45, unit: 'MINUTES')
    }

    parameters {
        string(
            name: 'CONFIG_DIR',
            defaultValue: 'C:/Users/Printerra-Textil/IdeaProjects/printerra',
            description: 'Existing local folder containing .env.microservices and printerra-authorization/secrets'
        )
        booleanParam(
            name: 'UPDATE_TELEGRAM_MENU',
            defaultValue: true,
            description: 'Update the default Telegram bot menu button to the live tunnel URL'
        )
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    if (isUnix()) {
                        error('This pipeline requires a Windows agent with Docker Desktop access.')
                    }
                }
                checkout scm
            }
        }

        stage('Validate configuration') {
            steps {
                powershell '''
                    & .\\scripts\\jenkins-deploy.ps1 -Phase Validate -ConfigDir $env:CONFIG_DIR
                '''
            }
        }

        stage('Build images') {
            steps {
                powershell '''
                    & .\\scripts\\jenkins-deploy.ps1 -Phase Build -ConfigDir $env:CONFIG_DIR
                '''
            }
        }

        stage('Deploy containers') {
            steps {
                powershell '''
                    & .\\scripts\\jenkins-deploy.ps1 -Phase Deploy -ConfigDir $env:CONFIG_DIR
                '''
            }
        }

        stage('Smoke check') {
            steps {
                powershell '''
                    & .\\scripts\\jenkins-deploy.ps1 -Phase Check -ConfigDir $env:CONFIG_DIR
                '''
            }
        }

        stage('Cloudflare Tunnel') {
            steps {
                script {
                    powershell '''
                        & .\\scripts\\jenkins-deploy.ps1 -Phase Tunnel -ConfigDir $env:CONFIG_DIR
                    '''
                    def url = readFile('miniapp-url.txt').trim()
                    if (!(url ==~ /https:\/\/[a-z0-9-]+\.trycloudflare\.com/)) {
                        error('Could not obtain the expected Quick Tunnel URL.')
                    }
                    env.MINIAPP_PUBLIC_URL = url
                    echo "Mini App: ${url}"
                    currentBuild.description = url
                }
            }
        }

        stage('Update Telegram menu') {
            when {
                expression { return params.UPDATE_TELEGRAM_MENU }
            }
            steps {
                powershell '''
                    & .\\scripts\\jenkins-deploy.ps1 -Phase Menu -ConfigDir $env:CONFIG_DIR -PublicUrl $env:MINIAPP_PUBLIC_URL
                '''
            }
        }
    }

    post {
        success {
            echo 'Printerra deployment completed. Containers will continue running.'
        }
        failure {
            echo 'Deployment failed. Existing volumes were not removed. Review the failed stage and container logs.'
        }
    }
}
