pipeline {
    agent any

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '20'))
        disableConcurrentBuilds()
    }

    environment {
        COMPOSE_PROJECT_NAME = "smartcart-${env.BUILD_NUMBER}"
        AUTOMATION_CONTAINER = "smartcart-automation-${env.BUILD_NUMBER}"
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
                echo '=== Stage 6: Docker Diagnostics ==='
                runCmd('docker --version')
                runCmd('docker compose version')
                runCmd('docker info --format "Server={{.ServerVersion}} OS={{.OperatingSystem}}"')
            }
        }

        stage('Docker Build') {
            steps {
                echo '=== Stage 7: Docker Build ==='
                runCmd('docker compose build')
            }
        }

        stage('Start Services') {
            steps {
                echo '=== Stage 8: Start Services ==='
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
                echo '=== Stage 9: Shopping Automation (CSV-driven) ==='
                script {
                    if (isUnix()) {
                        sh """
                          docker rm -f "${env.AUTOMATION_CONTAINER}" >/dev/null 2>&1 || true
                          docker compose run --name "${env.AUTOMATION_CONTAINER}" -T automation --defer-validation-exit
                          rm -f reports/SmartCart-Automation-Report.html reports/cart-validation-result.json "${env.REPORT_FILE}"
                          docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/SmartCart-Automation-Report.html" reports/SmartCart-Automation-Report.html
                          docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/cart-validation-result.json" reports/cart-validation-result.json
                        """
                    } else {
                        bat """
                          docker rm -f "${env.AUTOMATION_CONTAINER}" >nul 2>&1 || ver >nul
                          docker compose run --name "${env.AUTOMATION_CONTAINER}" -T automation --defer-validation-exit || exit /b 1
                          if exist reports\\SmartCart-Automation-Report.html del /F /Q reports\\SmartCart-Automation-Report.html
                          if exist reports\\cart-validation-result.json del /F /Q reports\\cart-validation-result.json
                          if exist "${env.REPORT_FILE}" del /F /Q "${env.REPORT_FILE}"
                          docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/SmartCart-Automation-Report.html" reports\\SmartCart-Automation-Report.html || exit /b 1
                          docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/cart-validation-result.json" reports\\cart-validation-result.json || exit /b 1
                        """
                    }
                }
            }
        }

        stage('Cart Validation') {
            steps {
                echo '=== Stage 10: Cart Validation ==='
                runCmd('docker compose run --rm -T --no-deps automation --verify-report /app/reports/cart-validation-result.json')
            }
        }

        stage('Report Generation') {
            steps {
                echo '=== Stage 11: Report Generation ==='
                script {
                    if (isUnix()) {
                        sh '''
                          cp reports/SmartCart-Automation-Report.html SmartCart-Automation-Report.html
                          test -s SmartCart-Automation-Report.html
                          test -s reports/cart-validation-result.json
                          echo "Reports verified in workspace: SmartCart-Automation-Report.html and reports/cart-validation-result.json"
                        '''
                    } else {
                        bat '''
                          copy /Y reports\\SmartCart-Automation-Report.html SmartCart-Automation-Report.html || exit /b 1
                          if not exist SmartCart-Automation-Report.html exit /b 1
                          if not exist reports\\cart-validation-result.json exit /b 1
                          echo Reports verified in workspace: SmartCart-Automation-Report.html and reports\\cart-validation-result.json
                        '''
                    }
                }
            }
        }
    }

    post {
        always {
            echo '=== Post-Build: Archiving Reports & Cleaning Up Containers ==='
            script {
                if (isUnix()) {
                    sh """
                      if [ ! -f reports/SmartCart-Automation-Report.html ]; then
                        docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/SmartCart-Automation-Report.html" reports/SmartCart-Automation-Report.html >/dev/null 2>&1 || true
                      fi
                      if [ ! -f reports/cart-validation-result.json ]; then
                        docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/cart-validation-result.json" reports/cart-validation-result.json >/dev/null 2>&1 || true
                      fi
                      if [ -f reports/SmartCart-Automation-Report.html ] && [ ! -f "${env.REPORT_FILE}" ]; then
                        cp reports/SmartCart-Automation-Report.html "${env.REPORT_FILE}" || true
                      fi
                    """
                } else {
                    bat """
                      if not exist reports\\SmartCart-Automation-Report.html docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/SmartCart-Automation-Report.html" reports\\SmartCart-Automation-Report.html >nul 2>&1 || ver >nul
                      if not exist reports\\cart-validation-result.json docker cp "${env.AUTOMATION_CONTAINER}:/app/reports/cart-validation-result.json" reports\\cart-validation-result.json >nul 2>&1 || ver >nul
                      if exist reports\\SmartCart-Automation-Report.html if not exist "${env.REPORT_FILE}" copy /Y reports\\SmartCart-Automation-Report.html "${env.REPORT_FILE}" >nul 2>&1
                    """
                }
            }
            archiveArtifacts artifacts: 'SmartCart-Automation-Report.html, reports/*', allowEmptyArchive: true, fingerprint: true
            junit allowEmptyResults: true, testResults: 'smartcart-automation/target/surefire-reports/junitreports/*.xml'
            script {
                if (isUnix()) {
                    sh """
                      docker rm -f "${env.AUTOMATION_CONTAINER}" >/dev/null 2>&1 || true
                      docker compose down -v --remove-orphans || true
                    """
                } else {
                    bat """
                      docker rm -f "${env.AUTOMATION_CONTAINER}" >nul 2>&1 || ver >nul
                      docker compose down -v --remove-orphans & exit /b 0
                    """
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
