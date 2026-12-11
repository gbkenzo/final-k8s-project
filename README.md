# Final Kubernetes Deployment

A small Spring Boot project with a Hello World page and a JDBC messages API. Local tests use H2. In Kubernetes, the `kubernetes` Spring profile uses MySQL through `mysql-service`.

## Setup

Install Docker Desktop, Minikube, kubectl, Git, Java 21 and Maven. On macOS with Homebrew:

```bash
brew install minikube kubectl maven openjdk@21
export JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
```

Start Docker Desktop and give it enough resources for a 6 GiB Minikube cluster (8 GiB available to Docker if possible). Use the dedicated profile `final-project`. Do not use real passwords in the public repository: the ConfigMap contains disposable local-only lab values to match the assignment. A production system must use a Secret and secure transport.

## Local test

```bash
mvn clean package
java -jar target/final-webapp-1.0-SNAPSHOT.jar --server.port=8090
```

In a different terminal: `curl http://127.0.0.1:8090/` and `curl http://127.0.0.1:8090/actuator/health`. Stop the Java program with Ctrl+C.

## Deploy everything

```bash
chmod +x deploy.sh
./deploy.sh
```

The script builds `final-webapp:v1` within Minikube and applies all YAML files. The webapp uses port 8080, Jenkins uses 8080 inside Kubernetes, Nexus uses 8081, and MySQL uses 3306. All services are internal ClusterIP services, accessed locally using port-forward.

## Exact YAML apply and verify commands

| File | Apply | Verify |
| --- | --- | --- |
| mysql-configmap.yaml | `kubectl apply -f mysql-configmap.yaml` | `kubectl get configmap mysql-config` |
| pv.yaml | `kubectl apply -f pv.yaml` | `kubectl get pv mysql-pv` |
| pvc.yaml | `kubectl apply -f pvc.yaml` | `kubectl get pvc mysql-pvc` |
| service.yaml | `kubectl apply -f service.yaml` | `kubectl get svc` and `kubectl get endpointslices` |
| mysql-deployment.yaml | `kubectl apply -f mysql-deployment.yaml` | `kubectl rollout status deployment/mysql` and `kubectl get pods -l app=mysql` |
| jenkins-deployment.yaml | `kubectl apply -f jenkins-deployment.yaml` | `kubectl rollout status deployment/jenkins` and `kubectl get pods -l app=jenkins` |
| nexus-deployment.yaml | `kubectl apply -f nexus-deployment.yaml` | `kubectl rollout status deployment/nexus` and `kubectl get pods -l app=nexus` |
| webapp-deployment.yaml | `kubectl apply -f webapp-deployment.yaml` | `kubectl rollout status deployment/webapp` and `kubectl get pods -l app=webapp` |

Run `kubectl get configmaps,deployments,pods,services,pv,pvc` for a final overview. Wait for all four pods to be Running and 1/1 Ready, the PV and claims Bound. Jenkins may require additional time after the pod starts.

## Local URLs

Run each command in its own terminal window/tab and leave it running:

```bash
kubectl port-forward service/webapp-service 8080:8080
kubectl port-forward service/jenkins 8083:8080
kubectl port-forward service/nexus 8081:8081
```

- Webapp: http://127.0.0.1:8080/
- Health: http://127.0.0.1:8080/actuator/health
- Jenkins: http://127.0.0.1:8083/
- Nexus: http://127.0.0.1:8081/

In another tab:

```bash
curl -fsS http://127.0.0.1:8080/actuator/health
curl -fsS -X POST http://127.0.0.1:8080/api/messages -H 'Content-Type: application/json' -d '{"content":"MySQL final project test"}'
curl -fsS http://127.0.0.1:8080/api/messages
kubectl exec deployment/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql --protocol=TCP -h 127.0.0.1 -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT id, content FROM messages;"'
```

Compare the API response ID and content with the actual MySQL row. The root page should say Hello World from Spring Boot!, and health should return UP.

## Nexus and Jenkins

Get initial passwords privately:

```bash
kubectl exec deployment/nexus -- cat /nexus-data/admin.password
kubectl exec deployment/jenkins -- cat /var/jenkins_home/secrets/initialAdminPassword
```

In Nexus, sign in as admin, change the initial password and disable anonymous access. Use the existing `maven-snapshots` Maven2 hosted repository, or create it with Snapshot version policy. In Jenkins, install suggested plugins, create your admin account, then Manage Jenkins > Tools > Maven installations: name `Maven3`, install automatically, choose a Maven 3.9.x version. Under Manage Jenkins > Credentials > System > Global credentials, create a Username with password credential with your Nexus user/password and ID `nexus-credentials`. Do not publish the password. For a local lab, Nexus admin works; a restricted publisher account is preferred.

Create a public GitHub repository for this project and push the source. In Jenkins create a Pipeline job, select Pipeline script from SCM > Git, enter your own repository HTTPS URL, branch `*/main`, script path `Jenkinsfile`. Click Build Now. The four stages check out the code, run tests, package and archive the JAR, and publish the JAR and POM to Nexus. Browse `maven-snapshots` in Nexus and find `com/example/final-webapp/1.0-SNAPSHOT`.

The required JAR pipeline is separate from the local image build/deploy script. The discussion guide's expanded Docker-registry push and Kubernetes rollout from Jenkins are not implemented in this starter.

## Stop

Press Ctrl+C in the port-forward tabs, then run `minikube stop -p final-project`. Do not delete the cluster if you want to retain the lab data.

## Repository

Replace this line with your actual public GitHub repository URL before submission.
