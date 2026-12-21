pipeline {
    agent any

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '20'))
        disableConcurrentBuilds()
    }

    environment {
        COMPOSE_PROJECT_NAME = "smartcart-${env.BUILD_NUMBER}"
        FRONTEND_PORT = "${env.FRONTEND_PORT ?: '3080'}"
        MAVEN_BATCH_OPTS = "-B"
        REPORT_FILE = "SmartCart-Automation-Report.html"
    }

    stages {
        stage('Checkout') {
            steps {
                echo '=== Stage 1: Checkout ==='
                checkout scm
            }
        }

        stage('Input Validation') {
            steps {
                echo '=== Stage 2: Input Validation (shopping-list.csv) ==='
                runCmd('node scripts/validate-csv.mjs shopping-list.csv')
            }
        }

        stage('Frontend Build') {
            steps {
                echo '=== Stage 3: Frontend Build ==='
                runCmd('npm ci')
                runCmd('npm run build')
            }
        }

        stage('Java Build') {
            steps {
                echo '=== Stage 4: Java Build ==='
                runCmd('mvn -B -f smartcart-automation/pom.xml clean test-compile')
            }
        }

        stage('Test') {
            steps {
                echo '=== Stage 5: Test (TestNG Unit Suite) ==='
                runCmd('mvn -B -f smartcart-automation/pom.xml test -Dgroups=unit')
            }
        }
	
stage('Docker Diagnostics') {
    steps {
        bat '''
            echo Checking Docker...
            where docker
            docker --version
            docker compose version
            docker info
        '''
    }
}

        stage('Docker Build') {
            steps {
                echo '=== Stage 6: Docker Build ==='
                runCmd('docker compose build')
            }
        }

        stage('Start Services') {
            steps {
                echo '=== Stage 7: Start Services ==='
                script {
                    if (isUnix()) {
                        sh 'mkdir -p reports'
                    } else {
                        bat 'if not exist reports mkdir reports'
                    }
                }
                runCmd('docker compose up -d --wait frontend selenium-chrome')
                runCmd('docker compose ps')
            }
        }

        stage('Shopping Automation') {
            steps {
                echo '=== Stage 8: Shopping Automation (CSV-driven) ==='
                runCmd('docker compose run --rm -T automation --defer-validation-exit')
            }
        }

        stage('Cart Validation') {
            steps {
                echo '=== Stage 9: Cart Validation ==='
                runCmd('docker compose run --rm -T --no-deps automation --verify-report /app/reports/cart-validation-result.json')
            }
        }

        stage('Report Generation') {
            steps {
                echo '=== Stage 10: Report Generation ==='
                script {
                    if (isUnix()) {
                        sh '''
                          cp reports/SmartCart-Automation-Report.html SmartCart-Automation-Report.html
                          test -s SmartCart-Automation-Report.html
                          echo "Report ready: SmartCart-Automation-Report.html"
                        '''
                    } else {
                        bat '''
                          copy /Y reports\\SmartCart-Automation-Report.html SmartCart-Automation-Report.html
                          if not exist SmartCart-Automation-Report.html exit /b 1
                          echo Report ready: SmartCart-Automation-Report.html
                        '''
                    }
                }
            }
        }
    }

    post {
        always {
            echo '=== Post-Build: Archiving Report & Cleaning Up Containers ==='
            script {
                if (fileExists('reports/SmartCart-Automation-Report.html') && !fileExists('SmartCart-Automation-Report.html')) {
                    if (isUnix()) {
                        sh 'cp reports/SmartCart-Automation-Report.html SmartCart-Automation-Report.html || true'
                    } else {
                        bat 'copy /Y reports\\SmartCart-Automation-Report.html SmartCart-Automation-Report.html || ver > nul'
                    }
                }
            }
            archiveArtifacts artifacts: 'SmartCart-Automation-Report.html, reports/*', allowEmptyArchive: true, fingerprint: true
            junit allowEmptyResults: true, testResults: 'smartcart-automation/target/surefire-reports/junitreports/*.xml'
            script {
                if (isUnix()) {
                    sh 'docker compose down --remove-orphans || true'
                } else {
                    bat 'docker compose down --remove-orphans & exit /b 0'
                }
            }
        }
        success {
            echo 'BUILD SUCCESS: SmartCart shopping automation and cart validation passed.'
        }
        failure {
            echo 'BUILD FAILURE: Check logs and archived SmartCart-Automation-Report.html for failure details.'
        }
    }
}

def runCmd(String command) {
    if (isUnix()) {
        sh command
    } else {
        bat command
    }
}
