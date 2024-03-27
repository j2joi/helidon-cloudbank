# Hub

## Install Longhorn

1. ssh to the operator host.

2. Ensure your context is set to hub:

```
kubectx hub
```

3. Install Longhorn:

```
helm repo add longhorn https://charts.longhorn.io
helm install longhorn longhorn/longhorn --namespace longhorn-system --create-namespace --version 1.6.0
k get pods -n longhorn-system
```

4. Create Object Storage bucket (longhorn-backup) using the console (to remove this step when Terraform is added). 

5. Create OCI Customer Secret Key. Copy the secret key to use in the next step.

6. Create a secret to store the backup configuratio, changing only the value of the ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY and AWS_ENDPOINTS:

```
kubectl create secret generic ocisecret \
    --from-literal=AWS_ACCESS_KEY_ID=123456ab7890123c45c \
    --from-literal=AWS_SECRET_ACCESS_KEY=1abcDEF3fgdg9d798dfgdsgd9gHHHD= \
 --from-literal=AWS_ENDPOINTS=<object-storage-namepace>.compat.objectstorage.<region>.oraclecloud.com \
 --from-literal=VIRTUAL_HOSTED_STYLE=dHJ1ZQ== \
    -n longhorn-system
```
7. Setup port-forwarding to Longhorn UI with a new terminal:

```
 ssh <operator-host> -L 8000:localhost:8000

 kubectl -n longhorn-system port-forward svc/longhorn-frontend 8000:80
```

8. Access the Longhorn UI: http://localhost:8000

9. Configure Longhorn backup:
    1. Set the backup target to: s3://longhorn-backup@us-ashburn-1/
    2. Set Backup Target Credential Secret to `ocisecret` created in Step 6.


## Configure a Volume and PVC as local maven repo

1. Use the Longhorn UI to create a Longhorn Volume to store a common Maven repo (maven-repo) .

2. Once the Longhorn Volume is ready, create a PVC.

![Creating a Longhorn volume](../assets/longhorn-pvc.png)

3. Create a PVC and set the Storage Class Name to maven:

![Creating a PVC](../assets/create-longhorn-pvc.png)

4. Attach the volume to 1 of the nodes.

## Install Tekton

1. Install Operator Lifecycle Manager:

```
curl -sL https://github.com/operator-framework/operator-lifecycle-manager/releases/download/v0.27.0/install.sh | bash -s v0.27.0
```

2. Install Tekton:

```
kubectl create -f https://operatorhub.io/install/tektoncd-operator.yaml
```

3. Wait for the operator installation to finish:

```
kubectl get csv -n operators -w
```

4. Access the Tekton Dashboard:

```
kubectl -n tekton-pipelines port-forward svc/tekton-dashboard 8000:9097
```

5. Set up port-forwarding to Tekton Dashboard:

```
kubectl -n tekton-pipelines port-forward svc/tekton-dashboard 8000:9097
```

6. Access the Tekton Dashboard at http://localhost:8000/

![Creating a PVC](../assets/tekton-dashboard.png)

7. Install the Tekton CLI (Optional) on the operator:

```
rpm -Uvh https://github.com/tektoncd/cli/releases/download/v0.35.1/tektoncd-cli-0.35.1_Linux-64bit.rpm
```

8. Create a test Task (Optional):

```
apiVersion: tekton.dev/v1
kind: Task
metadata:
  name: hello
spec:
  steps:
    - name: hello
      image: ubuntu
      command:
        - echo
      args:
        - "Hello World!"
```

## Configure a ServiceAccount for Tekton

1. Create an [Authentication Token](https://docs.oracle.com/en-us/iaas/Content/Identity/usercred/usercredentials.htm#Swift) for Tekton to authenticate with OCI and access OCIR.

2. Export environment variables:

```
export SECRET_NAME=ocirsecret
export SECRET_NAMESPACE=tekton-pipelines
export REGISTRY=iad.ocir.io
export OCIR_USER=<tenancy-namespace>/oracleidentitycloudservice/<username>
export OCIR_USER_EMAIL=
export OCIR_USER_PASSWORD=$(echo <AUTHTOKEN>)
```

2. Create a secret to store the Auth Token:

```
kubectl create secret docker-registry $SECRET_NAME -n $SECRET_NAMESPACE --docker-server=$REGISTRY --docker-username=$OCIR_USER --docker-email=$OCIR_USER_EMAIL --docker-password=$OCIR_USER_PASSWORD --dry-run=client -o yaml | kubectl apply -f -
```

3. Add the following annotation to the secret:

```
kubectl annotate -n tekton-pipelines secret ocirsecret \
  "tekton.dev/docker-0=https://iad.ocir.io"
```

3. Create a ServiceAccount and ClusterRoleBinding:

```
kubectl -n tekton-pipelines create serviceaccount tekton-sa

kubectl create clusterrolebinding tekton-sa --clusterrole=cluster-admin --serviceaccount=tekton-pipelines:tekton-sa
```

4. Edit the service account and under secrets, add the secret name:

```
kubectl -n tekton-pipelines patch serviceaccount tekton-sa   -p '{"secrets": [{"name": "ocirsecret"}]}'
```

## Install Tekton Tasks

1. Install git-clone:

```
kubectl -n tekton-pipelines apply -f https://raw.githubusercontent.com/tektoncd/catalog/main/task/git-clone/0.9/git-clone.yaml
```

2. Install maven:

```
kubectl -n tekton-pipelines apply -f https://raw.githubusercontent.com/tektoncd/catalog/main/task/maven/0.3/maven.yaml
```

3. Install buildah:

```
kubectl -n tekton-pipelines apply -f https://raw.githubusercontent.com/tektoncd/catalog/main/task/buildah/0.7/buildah.yaml
```