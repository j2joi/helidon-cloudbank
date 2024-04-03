<!-- 
Copyright (c) 2024, Oracle and/or its affiliates.
Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
 -->
# LRA-Coordinator

Helidon MP application that uses JPA with an in-memory Module LRA-coordinator

## Build and run

All build actions are managed inside a Module Makefile.  Makefile eventualy calls kustomize to create an overlay directory (OVERLAY_PATH) where kustomize.yaml will describe the replacement on kubernetes definitions at base directory. OVERLAY_PATH default value is overlay
```bash
$> cd app/lra-coordinator
$> make container/release
$> make lra-coordinator/release DRY_RUN=false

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
===========> Deploying CloudBank lra-coordinator Module with Container Image=cloudbank/lra-coordinator:fdfb061
cd overys/k8s-secrets && cloudbank/setup/../bin/kustomize edit set image lra-coordinator=cloudbank/lra-coordinator:fdfb061
make deploy
make[1]: Entering directory 'cloudbank/app/lra-coordinator'
secret/cloudbank-atp-t4b5525mcc created
service/lra-coordinator created
deployment.apps/lra-coordinator created
make[1]: Leaving directory 'cloudbank/app/lra-coordinator'
```

## Building Container Image

You can build a native binary using *make container/build* target as follows:
Optional Attributes
IMG_TAG if not set, value set to GIT_HASH
CONTAINER_IMG : cloudbank/lra-coordinator.   IMG variable value overrides CONTAINER_IMG value. 

```bash
$> make container/build
 docker
===========> Building container image
 docker buildx build --build-arg=VERSION="$(git describe --always)" --build-arg=COMMIT="$(git rev-parse --short HEAD)" --build-arg DATE="$(date +%FT%TZ)" --platform="linux/amd64" -t cloudbank/lra-coordinator:fdfb061 -f "Dockerfile" .
[+] Building 0.2s (16/17)
 => [internal] load build definition from Dockerfile
 => => transferring dockerfile: 91B
 => [internal] load .dockerignore
 => => transferring context: 2B
 => [internal] load metadata for container-registry.oracle.com/java/openjdk:21
 => [internal] load build context
 => => writing image sha256:79fe06ea174055e374f0fde3b68c2e34c62743619e3418f1220192815731dc46
 => => naming to docker.io/cloudbank/lra-coordinator:fdfb061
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
REMOTE_IMG : <ocir>/<namespace>/cloudbank/lra-coordinator.   OCIR_IMG variable value overrides REMOTE_IMG value. 



```bash
make container/release
 docker
===========> Building container image
 docker buildx build --build-arg=VERSION="$(git describe --always)" --build-arg=COMMIT="$(git rev-parse --short HEAD)" --build-arg DATE="$(date +%FT%TZ)" --platform="linux/amd64" -t cloudbank/lra-coordinator:fdfb061 -f "Dockerfile" .
[+] Building 0.5s (16/17)
 => [internal] load build definition from Dockerfile                                                                                                                 
 => => transferring dockerfile: 91B                                                                                                                                   => exporting to image                                                                                                                                               
 => => exporting layers                                                                                                                                             
 => => writing image sha256:79fe06ea174055e374f0fde3b68c2e34c62743619e3418f1220192815731dc46                                                                        
 => => naming to docker.io/cloudbank/lra-coordinator:fdfb061
logging into Container Repository
WARNING! Your password will be stored unencrypted in /home/opc/.docker/config.json.
Configure a credential helper to remove this warning. See
https://docs.docker.com/engine/reference/commandline/login/#credentials-store

Login Succeeded
===========> Tagging container image
 docker tag cloudbank/lra-coordinator:fdfb061  cloudbank/lra-coordinator:fdfb061
 docker tag cloudbank/lra-coordinator:fdfb061 cloudbank/lra-coordinator:latest
 docker tag cloudbank/lra-coordinator:fdfb061  cloudbank/lra-coordinator:latest
===========> Pushing container image to 
 docker push  cloudbank/lra-coordinator:fdfb061
The push refers to repository [ cloudbank/lra-coordinator]
222a62019eca: Layer already exists
...
48e640bcef4d: Layer already exists
fdfb061: digest: sha256:923e0d262416644e506a8f47ceb18893407af36bdbf97e69ec9d30090842e889 size: 1790
The push refers to repository [ cloudbank/lra-coordinator]
222a62019eca: Layer already exists
...
48e640bcef4d: Layer already exists
latest: digest: sha256:923e0d262416644e506a8f47ceb18893407af36bdbf97e69ec9d30090842e889 size: 1790
===========> Built, Tagged and pushed container image to 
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
make lra-coordinator/release DRY_RUN=false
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
