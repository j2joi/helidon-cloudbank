# Dev Environment

The Dev Environment are where you'll make and test code changes related to the application and infrastructure.

## Database

Helidon Cloud Bank uses a database. In this release, we'll start with the Oracle Autonomous Database. 

## Using the Oracle Database

### Creating the Oracle Autonomous Database
Use any preferred method to create the Autonomous Database for the dev environment:
- OCI Console
- Terraform
- OCI CLI/SDK
- Oracle Database Operator


### Installing Oracle Database Operator
The [Oracle Database Operator for Kubernetes (a.k.a. OraOperator)](https://github.com/oracle/oracle-database-operator/tree/main) helps developers, DBAs, DevOps and GitOps teams reduce the time and complexity of deploying and managing Oracle Databases. It eliminates the dependency on a human operator or administrator for the majority of database operations.

#### Install Cert Manager

This section follows installing the [cert-manager documentation] (https://cert-manager.io/docs/installation/kubectl/):

1. Ensure you are using the dev context:

```
kubectx dev
```

2. Install from the cert-manager release manifest

```
kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.14.3/cert-manager.yaml
```

3. Verify cert-manager pods are properly created:

```
kubectl get pods --namespace cert-manager
```

4. You should see the pods as READY:

```
NAME                                       READY   STATUS    RESTARTS   AGE
cert-manager-546d5ccc87-svt58              1/1     Running   0          41s
cert-manager-cainjector-7f46cdfd5f-qg2gz   1/1     Running   0          41s
cert-manager-webhook-7bd47b8797-2x9t4      1/1     Running   0          41s
```

### Install Oracle Database Operator

1.  Install the Oracle Database Operator

```
kubectl apply -f https://raw.githubusercontent.com/oracle/oracle-database-operator/main/oracle-database-operator.yaml
```

2. Verify the Operator pods are properly created:

```
kubectl -n oracle-database-operator-system get pods

```

3. You should the pods as READY:

```
NAME                                                           READY   STATUS    RESTARTS   AGE
oracle-database-operator-controller-manager-6f4595764f-5fq89   1/1     Running   0          29s
oracle-database-operator-controller-manager-6f4595764f-7d82l   1/1     Running   0          28s
oracle-database-operator-controller-manager-6f4595764f-h82s7   1/1     Running   0          28s
```

### Bind the existing Autonomous Database

1. Create a Kubernetes ConfigMap `oci-cred`:

```bash,editable
kubectl create configmap oci-cred \
--from-literal=tenancy=ocid1.tenancy.oc1..................67iypsmea \
--from-literal=user=ocid1.user.oc1..aaaaaaaaxw3i...............ce6qzdrnmq \
--from-literal=fingerprint=b2:7c:a8:d5:44:f5.....................:9a:55 \
--from-literal=region=us-phoenix-1
```

2. Create a Kubernetes secret oci-privatekey using the OCI Pem key taken from OCI console for the account you are using e.g. assuming the OCI Pem key is located at ~/.oci/oci_api_key.pem:

```bash, editable
kubectl create secret generic oci-privatekey --from-file=privatekey=~/.oci/oci_api_key.pem
```

3. Create a Kubernetes secret named cloudbank-wallet-password for the wallet's password.

```admonish warning
The password must be at least 8 characters long and must include at least 1 letter and either 1 numeric character or 1 special character.
```

```bash, editable
kubectl create secret generic cloudbank-wallet-password --from-literal=cloudbank-wallet-password='password_here'
```

4. Using the manifest below, update the Autonomous Database OCID value and the ociConfig if necessary:

```yaml, editable
apiVersion: database.oracle.com/v1alpha1
kind: AutonomousDatabase
metadata:
  name: cloudbank-atp
spec:
  details:
    autonomousDatabaseOCID: ocid1.autonomousdatabase...
    wallet:
      name: cloudbank-wallet
      password:
        k8sSecret:
          name: cloudbank-wallet-password
  ociConfig:
    configMapName: oci-cred
    secretName: oci-privatekey
```

```admonish info
- wallet.name: the name of the new Secret where you want the downloaded Wallet to be stored.
- wallet.password.k8sSecret.name: the name of the secret you created in Step 3.
```

5. Apply the manifest:

```bash, editable
kubectl apply -f autonomousdb_bind.yaml
```

6. You should now see a new Secret wallet-password created in your cluster:

```
$ kubectl get secrets
NAME                         TYPE                                  DATA   AGE
oci-privatekey               Opaque                                1      2d12h
wallet-password              Opaque                                1      2d12h
wallet                       Opaque                                8      2d12h
```

### Configure an application to use Autonomous Database

TODO