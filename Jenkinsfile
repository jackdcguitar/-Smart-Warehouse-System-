pipeline {
    agent any

    environment {
        NEXUS_URL = 'your-nexus-url:8081'
        NEXUS_DOCKER_REGISTRY = 'your-nexus-url:8083'
        NEXUS_MAVEN_REPO = 'maven-releases'
        NEXUS_CREDENTIALS = credentials('nexus-credentials')
        DOCKER_CREDENTIALS = credentials('nexus-docker-credentials')
        K8S_NAMESPACE = 'warehouse'
        GIT_COMMIT_SHORT = sh(script: "git rev-parse --short HEAD", returnStdout: true).trim()
        IMAGE_TAG = "${BUILD_NUMBER}-${GIT_COMMIT_SHORT}"
    }

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 1, unit: 'HOURS')
        timestamps()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    echo "Building commit: ${GIT_COMMIT_SHORT}"
                }
            }
        }

        stage('Build Backend') {
            steps {
                dir('backend') {
                    sh '''
                        echo "Building Spring Boot application..."
                        mvn clean package -DskipTests \
                            -Dmaven.repo.local=.m2/repository
                    '''
                }
            }
        }

        stage('Test Backend') {
            steps {
                dir('backend') {
                    sh '''
                        echo "Running backend tests..."
                        mvn test \
                            -Dmaven.repo.local=.m2/repository
                    '''
                }
            }
            post {
                always {
                    junit 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                dir('backend') {
                    withSonarQubeEnv('SonarQube') {
                        sh '''
                            mvn sonar:sonar \
                                -Dsonar.projectKey=smart-warehouse-system \
                                -Dsonar.projectName="Smart Warehouse System" \
                                -Dmaven.repo.local=.m2/repository
                        '''
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Publish to Nexus Maven') {
            steps {
                dir('backend') {
                    sh '''
                        echo "Publishing artifacts to Nexus..."
                        mvn deploy -DskipTests \
                            -DaltDeploymentRepository=nexus::default::http://${NEXUS_URL}/repository/${NEXUS_MAVEN_REPO} \
                            -Dmaven.repo.local=.m2/repository
                    '''
                }
            }
        }

        stage('Build Docker Images') {
            parallel {
                stage('Build Backend Image') {
                    steps {
                        dir('backend') {
                            script {
                                sh """
                                    echo "Building backend Docker image..."
                                    docker build -t ${NEXUS_DOCKER_REGISTRY}/warehouse-backend:${IMAGE_TAG} .
                                    docker tag ${NEXUS_DOCKER_REGISTRY}/warehouse-backend:${IMAGE_TAG} \
                                               ${NEXUS_DOCKER_REGISTRY}/warehouse-backend:latest
                                """
                            }
                        }
                    }
                }

                stage('Build Frontend Image') {
                    steps {
                        dir('frontend') {
                            script {
                                sh """
                                    echo "Building frontend Docker image..."
                                    docker build -t ${NEXUS_DOCKER_REGISTRY}/warehouse-frontend:${IMAGE_TAG} .
                                    docker tag ${NEXUS_DOCKER_REGISTRY}/warehouse-frontend:${IMAGE_TAG} \
                                               ${NEXUS_DOCKER_REGISTRY}/warehouse-frontend:latest
                                """
                            }
                        }
                    }
                }
            }
        }

        stage('Security Scan') {
            parallel {
                stage('Scan Backend Image') {
                    steps {
                        sh """
                            echo "Scanning backend image for vulnerabilities..."
                            trivy image --severity HIGH,CRITICAL \
                                ${NEXUS_DOCKER_REGISTRY}/warehouse-backend:${IMAGE_TAG}
                        """
                    }
                }

                stage('Scan Frontend Image') {
                    steps {
                        sh """
                            echo "Scanning frontend image for vulnerabilities..."
                            trivy image --severity HIGH,CRITICAL \
                                ${NEXUS_DOCKER_REGISTRY}/warehouse-frontend:${IMAGE_TAG}
                        """
                    }
                }
            }
        }

        stage('Push to Nexus Docker Registry') {
            steps {
                script {
                    sh """
                        echo "Logging into Nexus Docker Registry..."
                        echo \${DOCKER_CREDENTIALS_PSW} | docker login ${NEXUS_DOCKER_REGISTRY} \
                            -u \${DOCKER_CREDENTIALS_USR} --password-stdin

                        echo "Pushing backend image..."
                        docker push ${NEXUS_DOCKER_REGISTRY}/warehouse-backend:${IMAGE_TAG}
                        docker push ${NEXUS_DOCKER_REGISTRY}/warehouse-backend:latest

                        echo "Pushing frontend image..."
                        docker push ${NEXUS_DOCKER_REGISTRY}/warehouse-frontend:${IMAGE_TAG}
                        docker push ${NEXUS_DOCKER_REGISTRY}/warehouse-frontend:latest

                        docker logout ${NEXUS_DOCKER_REGISTRY}
                    """
                }
            }
        }

        stage('Deploy to Kubernetes') {
            steps {
                script {
                    sh """
                        echo "Deploying to Kubernetes cluster..."

                        # Apply all manifests
                        kubectl apply -f k8s/00-namespace.yaml
                        kubectl apply -f k8s/01-configmap.yaml
                        kubectl apply -f k8s/02-secret.yaml
                        kubectl apply -f k8s/03-mysql-pvc.yaml
                        kubectl apply -f k8s/04-mysql-deployment.yaml
                        kubectl apply -f k8s/05-mongodb-pvc.yaml
                        kubectl apply -f k8s/06-mongodb-deployment.yaml
                        kubectl apply -f k8s/07-redis-deployment.yaml

                        # Update backend deployment with new image
                        kubectl set image deployment/backend backend=${NEXUS_DOCKER_REGISTRY}/warehouse-backend:${IMAGE_TAG} \
                            -n ${K8S_NAMESPACE}

                        # Update frontend deployment with new image
                        kubectl set image deployment/frontend frontend=${NEXUS_DOCKER_REGISTRY}/warehouse-frontend:${IMAGE_TAG} \
                            -n ${K8S_NAMESPACE}

                        # Apply remaining manifests
                        kubectl apply -f k8s/10-ingress.yaml

                        echo "Waiting for rollout to complete..."
                        kubectl rollout status deployment/backend -n ${K8S_NAMESPACE} --timeout=5m
                        kubectl rollout status deployment/frontend -n ${K8S_NAMESPACE} --timeout=5m
                    """
                }
            }
        }

        stage('Verify Deployment') {
            steps {
                script {
                    sh """
                        echo "Verifying deployment..."

                        # Check pod status
                        kubectl get pods -n ${K8S_NAMESPACE}

                        # Check services
                        kubectl get svc -n ${K8S_NAMESPACE}

                        # Check ingress
                        kubectl get ingress -n ${K8S_NAMESPACE}

                        # Wait for pods to be ready
                        kubectl wait --for=condition=ready pod -l app=backend -n ${K8S_NAMESPACE} --timeout=300s
                        kubectl wait --for=condition=ready pod -l app=frontend -n ${K8S_NAMESPACE} --timeout=300s

                        echo "Deployment verified successfully!"
                    """
                }
            }
        }

        stage('Smoke Test') {
            steps {
                script {
                    sh """
                        echo "Running smoke tests..."

                        # Get ingress URL
                        INGRESS_URL=\$(kubectl get ingress warehouse-ingress -n ${K8S_NAMESPACE} \
                            -o jsonpath='{.spec.rules[0].host}')

                        # Test backend health endpoint
                        curl -f http://\${INGRESS_URL}/api/actuator/health || exit 1

                        # Test frontend
                        curl -f http://\${INGRESS_URL}/ || exit 1

                        echo "Smoke tests passed!"
                    """
                }
            }
        }
    }

    post {
        success {
            echo "Pipeline completed successfully!"
            slackSend (
                color: 'good',
                message: "SUCCESS: Job '${env.JOB_NAME} [${env.BUILD_NUMBER}]' (${env.BUILD_URL})"
            )
        }

        failure {
            echo "Pipeline failed!"
            slackSend (
                color: 'danger',
                message: "FAILED: Job '${env.JOB_NAME} [${env.BUILD_NUMBER}]' (${env.BUILD_URL})"
            )
        }

        always {
            // Cleanup
            sh """
                docker system prune -af --volumes || true
            """

            // Archive artifacts
            archiveArtifacts artifacts: 'backend/target/*.jar', fingerprint: true, allowEmptyArchive: true

            // Clean workspace
            cleanWs()
        }
    }
}
