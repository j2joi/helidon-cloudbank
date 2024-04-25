# Hub

## Create the Hub cluster

The Hub cluster is from where you will be handling both the deployment and monitoring. You can use Terraform to create the Hub cluster.

1. Set the parameters of the Hub cluster in `terraform.tfvars`:

```
clusters = {
    hub  = { region = "ashburn", vcn = "10.1.0.0/16", pods = "10.201.0.0/16", services = "10.101.0.0/16", enabled = true }
    dev  = { region = "ashburn", vcn = "10.2.0.0/16", pods = "10.202.0.0/16", services = "10.102.0.0/16", enabled = false }
    prod = { region = "sanjose", vcn = "10.3.0.0/16", pods = "10.203.0.0/16", services = "10.103.0.0/16", enabled = false }
    dr   = { region = "phoenix", vcn = "10.4.0.0/16", pods = "10.204.0.0/16", services = "10.104.0.0/16", enabled = false }
}

kubernetes_version = "v1.28.2"

cluster_type = "enhanced"

oke_control_plane = "public"
```

2. Run Terraform apply:

```
cd infra
terraform --apply --auto-approve --target=module.hub
```

This will create an OKE cluster along with the necessary dynamic groups and policies needed to provision other resources.

## Install Argo CD

1. ssh to the operator host.

```bash,editable
ssh -L 8443:localhost:8443 -J opc@<bastion_ip> opc@<operator_ip>
```

2. Ensure your context is set to hub:

```
kubectx hub
```

3. Install Argo CD:

```
kubectl create namespace argocd
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
```

4. Obtain the Argo CD admin user initial password:

```
kubectl -n argocd get secret argocd-initial-admin-secret -o json | jq -r .data.password | base64 -d
```

5. Port-forward to the Argo CD UI:

```
kubectl port-forward svc/argocd-server -n argocd 8443:443
```

6. Access Argo CD UI with your browser at http://localhost:8443/. 

7. Test you can login into the Argo CD UI with username admin and the initial password retrieve from step 4.

8. Patch the Argo CD service type to LoadBalancer:

```
kubectl patch svc argocd-server -n argocd -p '{"spec": {"type": "LoadBalancer"}}'
```

## Install ora-operator

1. Install cert-manager:

```
helm repo add jetstack https://charts.jetstack.io
helm repo update
kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.14.4/cert-manager.crds.yaml
helm install cert-manager --namespace cert-manager --version v1.14.4 jetstack/cert-manager --create-namespace
```

2. Install ora-operator for the database:

```
kubectl apply -f https://raw.githubusercontent.com/oracle/oracle-database-operator/main/oracle-database-operator.yaml
```

## Install Cluster API for OCI in a Basic OKE Cluster

```admonish warning
We strongly recommend using an Enhanced cluster for the Hub.
```

1. Download cli for Cluster API: 

```
curl -L https://github.com/kubernetes-sigs/cluster-api/releases/download/v1.6.3/clusterctl-linux-amd64 -o clusterctl
chmod +x clusterctl
sudo mv clusterctl /usr/local/bin
```

2. Initialize the following variables:

```
export OCI_TENANCY_ID=<insert-tenancy-id-here>
export OCI_USER_ID=<insert-user-ocid-here>
export OCI_CREDENTIALS_FINGERPRINT=<insert-fingerprint-here>
export OCI_REGION=<insert-region-here>
export OCI_TENANCY_ID_B64="$(echo -n "$OCI_TENANCY_ID" | base64 | tr -d '\n')"
export OCI_CREDENTIALS_FINGERPRINT_B64="$(echo -n "$OCI_CREDENTIALS_FINGERPRINT" | base64 | tr -d '\n')"
export OCI_USER_ID_B64="$(echo -n "$OCI_USER_ID" | base64 | tr -d '\n')"
export OCI_REGION_B64="$(echo -n "$OCI_REGION" | base64 | tr -d '\n')"
export OCI_CREDENTIALS_KEY_B64=$(base64 < <insert-path-to-api-private-key-file-here> | tr -d '\n')
# if Passphrase is present
export OCI_CREDENTIALS_PASSPHRASE=<insert-passphrase-here>
export OCI_CREDENTIALS_PASSPHRASE_B64="$(echo -n "$OCI_CREDENTIALS_PASSPHRASE" | base64 | tr -d '\n')"
```

3. Initialize the management cluster and the helm addon:

```
export EXP_MACHINE_POOL=true
clusterctl init --infrastructure oci -n capi-system
clusterctl init --addon helm -n capi-system
```

4. Create a manifest to hold the authentication information:

```
apiVersion: v1
kind: Secret
metadata:
  name: capi-oke-credentials
  namespace: capi-system
type: Opaque
data:
  tenancy: ${OCI_TENANCY_ID_B64}
  user: ${OCI_USER_ID_B64}
  region: ${OCI_REGION_B64}
  key: ${OCI_CREDENTIALS_KEY_B64}
  fingerprint: ${OCI_CREDENTIALS_FINGERPRINT_B64}
---
nano
kind: OCIClusterIdentity
metadata:
  name: cluster-identity
  namespace: capi-system
spec:
  type: UserPrincipal
  principalSecret:
    name: capi-oke-credentials
    namespace: capi-system
  allowedNamespaces: {}
  ```

  5. Create the Secret and an OCIClusterIdentity that Cluster API will use:

  ```
  envsubst < capi-auth.yaml | kubectl apply -f -
  ```

  ## Install Cluster API for OCI in an Enhanced OKE Cluster

1. Download the cli for Cluster API: 

```
curl -L https://github.com/kubernetes-sigs/cluster-api/releases/download/v1.6.3/clusterctl-linux-amd64 -o clusterctl
chmod +x clusterctl
sudo mv clusterctl /usr/local/bin
```

2. Initialize the management cluster and the helm addon:

```
export EXP_MACHINE_POOL=true
export INIT_OCI_CLIENTS_ON_STARTUP=false
clusterctl init --infrastructure oci -n capi-system
clusterctl init --addon helm -n capi-system
```

3. Create a manifest to hold the authentication information:

```
apiVersion: infrastructure.cluster.x-k8s.io/v1beta2
kind: OCIClusterIdentity
metadata:
  name: cluster-identity
  namespace: capi-system
spec:
  type: Workload
  allowedNamespaces: {}
  ```

  4. Create a Secret and an OCIClusterIdentity that Cluster API will use:

  ```
  envsubst < capi-auth.yaml | kubectl apply -f -
  ```

  5. Create the OCI policies:

  ```
  Allow any-user to manage virtual-network-family in compartment <replace me> where all { request.principal.type = 'workload', request.principal.namespace = 'capi-system', request.principal.service_account = 'capoci-controller-manager'} 
Allow any-user to manage cluster-family in compartment <replace me> where all { request.principal.type = 'workload', request.principal.namespace = 'capi-system', request.principal.service_account = 'capoci-controller-manager'} 
Allow any-user to manage volume-family in compartment <replace me> where all { request.principal.type = 'workload', request.principal.namespace = 'capi-system', request.principal.service_account = 'capoci-controller-manager'} 
Allow any-user to inspect compartments in compartment <replace me> where all { request.principal.type = 'workload', request.principal.namespace = 'capi-system', request.principal.service_account = 'capoci-controller-manager'} 
Allow any-user to manage instance-family in compartment <replace me> where all { request.principal.type = 'workload', request.principal.namespace = 'capi-system', request.principal.service_account = 'capoci-controller-manager'}
```