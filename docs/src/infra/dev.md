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


### Bind the existing Autonomous Database using the Oracle Database Operator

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