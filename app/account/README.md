<!-- 
Copyright (c) 2024, Oracle and/or its affiliates.
Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
 -->
# Account

Helidon MP application that uses JPA with an in-memory H2 database. Module Account

## Build and run

All build actions are managed inside a Module Makefile.  Makefile eventualy calls kustomize to create an overlay directory (OVERLAY_PATH) where kustomize.yaml will describe the replacement on kubernetes definitions at base directory. 
```bash
$> cd app/account
$> make container/release
$> make account/release DRY_RUN=false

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
===========> Deploying CloudBank Account Module with Container Image=cloudbank/account:fdfb061
cd overys/k8s-secrets && cloudbank/setup/../bin/kustomize edit set image account=cloudbank/account:fdfb061
make deploy
make[1]: Entering directory 'cloudbank/app/account'
secret/cloudbank-atp-t4b5525mcc created
service/account created
deployment.apps/account created
make[1]: Leaving directory 'cloudbank/app/account'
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
[INFO] ---------------------< helidon.cloudbank:account >----------------------
[INFO] Building account 1.0-SNAPSHOT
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
CONTAINER_IMG : cloudbank/account.   IMG variable value overrides CONTAINER_IMG value. 

```bash
$> make container/build
 docker
===========> Building container image
 docker buildx build --build-arg=VERSION="$(git describe --always)" --build-arg=COMMIT="$(git rev-parse --short HEAD)" --build-arg DATE="$(date +%FT%TZ)" --platform="linux/amd64" -t cloudbank/account:fdfb061 -f "Dockerfile" .
[+] Building 0.2s (16/17)
 => [internal] load build definition from Dockerfile
 => => transferring dockerfile: 91B
 => [internal] load .dockerignore
 => => transferring context: 2B
 => [internal] load metadata for container-registry.oracle.com/java/openjdk:21
 => [internal] load build context
 => => writing image sha256:79fe06ea174055e374f0fde3b68c2e34c62743619e3418f1220192815731dc46
 => => naming to docker.io/cloudbank/account:fdfb061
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
REMOTE_IMG : <ocir>/<namespace>/cloudbank/account.   OCIR_IMG variable value overrides REMOTE_IMG value. 



```bash
make container/release
 docker
===========> Building container image
 docker buildx build --build-arg=VERSION="$(git describe --always)" --build-arg=COMMIT="$(git rev-parse --short HEAD)" --build-arg DATE="$(date +%FT%TZ)" --platform="linux/amd64" -t cloudbank/account:fdfb061 -f "Dockerfile" .
[+] Building 0.5s (16/17)
 => [internal] load build definition from Dockerfile                                                                                                                 
 => => transferring dockerfile: 91B                                                                                                                                   => exporting to image                                                                                                                                               
 => => exporting layers                                                                                                                                             
 => => writing image sha256:79fe06ea174055e374f0fde3b68c2e34c62743619e3418f1220192815731dc46                                                                        
 => => naming to docker.io/cloudbank/account:fdfb061
logging into Container Repository
WARNING! Your password will be stored unencrypted in /home/opc/.docker/config.json.
Configure a credential helper to remove this warning. See
https://docs.docker.com/engine/reference/commandline/login/#credentials-store

Login Succeeded
===========> Tagging container image
 docker tag cloudbank/account:fdfb061  cloudbank/account:fdfb061
 docker tag cloudbank/account:fdfb061 cloudbank/account:latest
 docker tag cloudbank/account:fdfb061  cloudbank/account:latest
===========> Pushing container image to 
 docker push  cloudbank/account:fdfb061
The push refers to repository [ cloudbank/account]
222a62019eca: Layer already exists
...
48e640bcef4d: Layer already exists
fdfb061: digest: sha256:923e0d262416644e506a8f47ceb18893407af36bdbf97e69ec9d30090842e889 size: 1790
The push refers to repository [ cloudbank/account]
222a62019eca: Layer already exists
...
48e640bcef4d: Layer already exists
latest: digest: sha256:923e0d262416644e506a8f47ceb18893407af36bdbf97e69ec9d30090842e889 size: 1790
===========> Built, Tagged and pushed container image to 
```


### Database Setup

Database configuration must be setup first, before deploying Account Module.  Refer to Cloudbank/dboperator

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
make account/release DRY_RUN=false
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
