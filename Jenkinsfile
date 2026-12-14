pipeline {
    agent any

    environment {
        DEPLOY_DIR = '/opt/taskflow'
    }

    stages {
        stage('1. Checkout Código') {
            steps {
                checkout scm
            }
        }

        stage('2. DevSecOps - Chequeo de Secretos') {
            steps {
                sh '''
                    echo "Verificando ausencia de contraseñas hardcodeadas..."
                    if grep -rnE "password=.*[^}]$" src/main/resources/application.properties; then
                        echo "ALERTA: Contraseña en texto plano detectada"
                        exit 1
                    fi
                '''
            }
        }

        stage('3. Build & Tests Maven (Java 17)') {
    steps {
        sh 'mvn clean test package -Dtest=!ProyectoBackEndApplicationTests'
    }
    post {
        always {
            junit '**/target/surefire-reports/*.xml'
            archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
        }
    }
}

        stage('4. Build & Deploy Contenedores Docker') {
            steps {
                sh '''
                    cp -r . ${DEPLOY_DIR}/ProyectoBackEnd
                    cd ${DEPLOY_DIR}
                    docker compose up -d --build
                    docker image prune -f
                '''
            }
        }
    }

    post {
        success {
            echo 'Despliegue completado exitosamente.'
        }
        failure {
            echo 'Fallo en el pipeline. Revisa los logs de etapa en Jenkins.'
        }
    }
}
