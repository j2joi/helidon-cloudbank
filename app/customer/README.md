<!-- 
Copyright (c) 2024, Oracle and/or its affiliates.
Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
 -->
# customer

Helidon MP application that uses JPA with an in-memory LRA coordinator

## Build and run

## Build and run

All build actions are managed inside a Module Makefile.  Makefile eventualy calls kustomize to create an overlay directory (OVERLAY_PATH) where kustomize.yaml will describe the replacement on kubernetes definitions at base directory. 
```bash
$> cd app/customer
$> make container/release
$> make customer/release DRY_RUN=false

===========> Generating manifests.. future use option
Creating Overlay overys/k8s-secrets
===========> Creating configmap with DB connection settings cloudbank-atp file overys/k8s-secrets/db_credentials.env
./scripts/create-database-connection-secrets.sh run -output overys/k8s-secrets/db_credentials.env
Generating Kubernetes env file with DB Connection Settings  "overys/k8s-secrets/db_credentials.env".
Database connection settings: run
Enter cloudbank database username: cloudbank
Enter cloudbank database password: ************

===========> Creating patch file mount volume wallet secret name
===========> Order 5 - adding Mount volume Patch mount_patch.yaml
gone
===========> Deploying CloudBank customer Module with Container Image=cloudbank/customer:fdfb061
cd overys/k8s-secrets && cloudbank/setup/../bin/kustomize edit set image customer=cloudbank/customer:fdfb061
make deploy
make[1]: Entering directory 'cloudbank/app/customer'
secret/cloudbank-atp-t4b5525mcc created
service/customer created
deployment.apps/customer created
make[1]: Leaving directory 'cloudbank/app/customer'
```

## Building a Native Image

The generation of native binaries requires an installation of GraalVM 22.1.0+.

You can build a native binary using *make build/jar* target as follows:

```bash
$> make build/jar

===========> Building Jar file
mvn package -Dmaven.test.skip -Declipselink.weave.skip -Declipselink.weave.skip -DskipOpenApiGenerate
[INFO] Scanning for projects...
[INFO] ------------------------------------------------------------------------
[INFO] Detecting the operating system and CPU architecture
[INFO] ------------------------------------------------------------------------
[INFO] os.detected.name: linux
[INFO] os.detected.arch: x86_64
[INFO] os.detected.version: 5.4
[INFO] os.detected.version.major: 5
[INFO] os.detected.version.minor: 4
[INFO] os.detected.release: ol
[INFO] os.detected.release.version: 8.6
[INFO] os.detected.release.like.ol: true
[INFO] os.detected.release.like.fedora: true
[INFO] os.detected.classifier: linux-x86_64
[INFO]
[INFO] ---------------------< helidon.cloudbank:customer >----------------------
[INFO] Building customer 1.0-SNAPSHOT
[INFO] --------------------------------[ jar ]---------------------------------
[INFO]
```

The generation of the executable binary may take a few minutes to complete depending on
your hardware and operating system. When completed, the executable file will be available
under the `target` directory and be named after the artifact ID you have chosen during the
project generation phase.


## Building Container Image

You can build a native binary using *make container/build* target as follows:
Optional Attributes
IMG_TAG if not set, value set to GIT_HASH
CONTAINER_IMG : cloudbank/customer.   IMG variable value overrides CONTAINER_IMG value. 

```bash
$> make container/build
 docker
===========> Building container image
 docker buildx build --build-arg=VERSION="$(git describe --always)" --build-arg=COMMIT="$(git rev-parse --short HEAD)" --build-arg DATE="$(date +%FT%TZ)" --platform="linux/amd64" -t cloudbank/customer:fdfb061 -f "Dockerfile" .
[+] Building 0.2s (16/17)
 => [internal] load build definition from Dockerfile
 => => transferring dockerfile: 91B
 => [internal] load .dockerignore
 => => transferring context: 2B
 => [internal] load metadata for container-registry.oracle.com/java/openjdk:21
 => [internal] load build context
 => => writing image sha256:79fe06ea174055e374f0fde3b68c2e34c62743619e3418f1220192815731dc46
 => => naming to docker.io/cloudbank/customer:fdfb061
```

## Releasing Container Image
### Pre-Requisites
OCIR Container Repository must be pre-created to push container images
Required Variables 
{REG_USER: Please set env var REG_USER with the container repository username }
{REG_PASS: Please set env var REG_PASS with the container repository password }
{REGISTRY_REPO: Please set env var REGISTRY_REPO to container repo name}
{NAMESPACE: Please set env var NAMESPACE to the OCIR container registry namespace}


You can build a native binary using *make container/release* target as follows:
Optional Attributes
IMG_TAG if not set, value set to GIT_HASH
REMOTE_IMG : <ocir>/<namespace>/cloudbank/customer.   OCIR_IMG variable value overrides REMOTE_IMG value. 



```bash
make container/release
 docker
===========> Building container image
 docker buildx build --build-arg=VERSION="$(git describe --always)" --build-arg=COMMIT="$(git rev-parse --short HEAD)" --build-arg DATE="$(date +%FT%TZ)" --platform="linux/amd64" -t cloudbank/customer:fdfb061 -f "Dockerfile" .
[+] Building 0.5s (16/17)
 => [internal] load build definition from Dockerfile                                                                                                                 
 => => transferring dockerfile: 91B                                                                                                                                   => exporting to image                                                                                                                                               
 => => exporting layers                                                                                                                                             
 => => writing image sha256:79fe06ea174055e374f0fde3b68c2e34c62743619e3418f1220192815731dc46                                                                        
 => => naming to docker.io/cloudbank/customer:fdfb061
logging into Container Repository
WARNING! Your password will be stored unencrypted in /home/opc/.docker/config.json.
Configure a credential helper to remove this warning. See
https://docs.docker.com/engine/reference/commandline/login/#credentials-store

Login Succeeded
===========> Tagging container image
 docker tag cloudbank/customer:fdfb061  cloudbank/customer:fdfb061
 docker tag cloudbank/customer:fdfb061 cloudbank/customer:latest
 docker tag cloudbank/customer:fdfb061  cloudbank/customer:latest
===========> Pushing container image to 
 docker push  cloudbank/customer:fdfb061
The push refers to repository [ cloudbank/customer]
222a62019eca: Layer already exists
...
48e640bcef4d: Layer already exists
fdfb061: digest: sha256:923e0d262416644e506a8f47ceb18893407af36bdbf97e69ec9d30090842e889 size: 1790
The push refers to repository [ cloudbank/customer]
222a62019eca: Layer already exists
...
48e640bcef4d: Layer already exists
latest: digest: sha256:923e0d262416644e506a8f47ceb18893407af36bdbf97e69ec9d30090842e889 size: 1790
===========> Built, Tagged and pushed container image to 
```


### Database Setup

Database configuration must be setup first, before deploying customer Module.  Refer to Cloudbank/dboperator

After Database has been configured. secrets instance-wallet and cloudbank-atp will be created to set the value to env variables below. 
```yaml
 name: javax.sql.DataSource.cloudbank.dataSource.user
              valueFrom:
                secretKeyRef:
                  name: cloudbank-atp
                  key: username
            - name: javax.sql.DataSource.cloudbank.dataSource.password
              valueFrom:
                secretKeyRef:
                  name: cloudbank-atp
                  key: password
            - name: javax.sql.DataSource.cloudbank.dataSourceClassName
              valueFrom:
                secretKeyRef:
                  name: cloudbank-atp
                  key: className
            - name: javax.sql.DataSource.cloudbank.dataSource.url
              valueFrom:
                secretKeyRef:
                  name: cloudbank-atp
                  key: url
```


## Run the application in Kubernetes

If you don’t have access to a Kubernetes cluster, you can [install one](https://helidon.io/docs/latest/#/about/kubernetes) on your desktop.

### Verify connectivity to cluster

```bash
kubectl cluster-info                        # Verify which cluster
kubectl get pods                            # Verify connectivity to cluster
```

### Deploy the application to Kubernetes

```bash
make container/release
make customer/release DRY_RUN=false
```

After you’re done, cleanup.

```bash
make undeploy 
make clean 
```

### UnDeploy the application from Kubernetes

```bash
make undeploy 
make clean 
```


## Exercise the application

1. Get all customers:
```
curl -X GET http://localhost:8080/customer/ | json_pp
  % Total    % Received % Xferd  Average Speed   Time    Time     Time  Current
                                 Dload  Upload   Total   Spent    Left  Speed
100   465    0   465    0     0  43843      0 --:--:-- --:--:-- --:--:-- 46500
[
   {
      "email" : "ironman@cloudbank.helidon",
      "id" : 1,
      "name" : "Iron Man"
   },
   {
      "email" : "hulk@cloudbank.helidon",
      "id" : 2,
      "name" : "Hulk"
   },
   {
      "email" : "thor@cloudbank.helidon",
      "id" : 3,
      "name" : "Thor Odinson"
   },
   {
      "email" : "captainamerica@cloudbank.helidon",
      "id" : 4,
      "name" : "Captain America"
   },
   {
      "email" : "blackwidow@cloudbank.helidon",
      "id" : 5,
      "name" : "Black Widow"
   },
   {
      "email" : "hawkeye@cloudbank.helidon",
      "id" : 6,
      "name" : "Hawkeye"
   },
   {
      "email" : "blackpanther@cloudbank.helidon",
      "id" : 7,
      "name" : "Black Panther"
   }
]
```


2. Get 1 customer:
```
curl -X GET http://localhost:8080/customer/1 | json_pp
  % Total    % Received % Xferd  Average Speed   Time    Time     Time  Current
                                 Dload  Upload   Total   Spent    Left  Speed
100    62    0    62    0     0   4644      0 --:--:-- --:--:-- --:--:--  4769
{
   "email" : "ironman@cloudbank.helidon",
   "id" : 1,
   "name" : "Iron Man"
}
```

3. Create a customer:

```
curl -X POST -H 'Content-Type: application/json' \
      -d '{ "name":"thanos","email":"thanos@cloudbank.helidon"}' \
      http://localhost:8080/customer

curl -X PUT -H "Content-Type: application/json" -d '{"email" : "thanos@cloudbank.helidon", name: "Thanos"}' http://localhost:8080/customer
```


## Try metrics

```
# Prometheus Format
curl -s -X GET http://localhost:8080/metrics
# TYPE base:gc_g1_young_generation_count gauge
. . .

# JSON Format
curl -H 'Accept: application/json' -X GET http://localhost:8080/metrics
{"base":...
. . .
```



## Try health

```
curl -s -X GET http://localhost:8080/health
{"outcome":"UP",...

```

## Unit Tests

Pre-Requisites
Update [microprofile-config.properties](src/main/resources/META-INF/microprofile-config.properties) with database connection details. 

```bash
# Microprofile server properties
server.port=8080
server.host=0.0.0.0

# Change the following to true to enable the optional MicroProfile Metrics REST.request metrics
metrics.rest-request.enabled=true

javax.sql.DataSource.cloudbank.dataSourceClassName=oracle.jdbc.pool.OracleDataSource
javax.sql.DataSource.cloudbank.dataSource.url=<jdbc:oracle:thin:@<db_host>:<port>:/> 
javax.sql.DataSource.cloudbank.dataSource.user=<db user>
javax.sql.DataSource.cloudbank.dataSource.password=<db pass>

io.helidon.webclient.level=ALL
```

```bash 
$> mvn test
```
