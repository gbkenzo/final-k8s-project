#!/bin/bash
set -e
cd "$(dirname "$0")"

# Check that the Kubernetes files exist.
for file in mysql-configmap.yaml pv.yaml pvc.yaml mysql-deployment.yaml jenkins-deployment.yaml nexus-deployment.yaml webapp-deployment.yaml service.yaml
 do
    if [ ! -f "$file" ]; then
        echo "Missing $file"
        exit 1
    fi
 done

# Start Kubernetes and select the project cluster.
minikube start -p final-project --driver=docker --cpus=4 --memory=6144
kubectl config use-context final-project

# Build the app image inside Minikube.
mvn clean package
minikube -p final-project image build -t final-webapp:v1 .

# Deploy storage, database, services and servers.
kubectl apply -f mysql-configmap.yaml
kubectl apply -f pv.yaml
kubectl apply -f pvc.yaml
kubectl apply -f service.yaml
kubectl apply -f mysql-deployment.yaml
kubectl apply -f jenkins-deployment.yaml
kubectl apply -f nexus-deployment.yaml
kubectl rollout status deployment/mysql --timeout=600s

# Deploy the webapp after MySQL is ready.
kubectl apply -f webapp-deployment.yaml
kubectl rollout restart deployment/webapp
kubectl rollout status deployment/webapp --timeout=300s
kubectl rollout status deployment/jenkins --timeout=600s
kubectl rollout status deployment/nexus --timeout=600s

# Check the deployed resources.
kubectl get configmaps
kubectl get deployments,pods,services,pv,pvc
