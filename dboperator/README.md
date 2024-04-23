<!-- 
Copyright (c) 2024, Oracle and/or its affiliates.
Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
 -->
# Oracle Database via DBOperator

This module creates Oracle Databases in Oracle Cloud Infrastructure via Oracle Database Operator. 

More information about Database Operator, See [DBOperator Project](https://github.com/oracle/oracle-database-operator)


## Pre-Requesites

- kubectl Tool to manage resources in Kubernetes 
- kustomize Tool to modify Kubernetes resources configurations
- yq Tool to update files in YAML format

- CertManager configured in your Kubernetes cluster
For more information, see [CertManager Project](https://github.com/cert-manager/cert-manager/)
```bash
$> cd dboperator
$> make setup-prereqs
```

## Install Operator 

Install the latest version of the Oracle Database Operator:
```bash
$> cd dboperator
$> make dboperator
```

Confirm all *oracle-database-operator-controller-manager* and *cert-manager* pods are in *Running* state before proceeding.
```bash
 k get pods -A
NAMESPACE                         NAME                                                           READY   STATUS    RESTARTS      AGE
cert-manager                      cert-manager-5f68c9c6dd-7cxfw                                  1/1     Running   0             8d
cert-manager                      cert-manager-cainjector-57d6fc9f7d-66m2j                       1/1     Running   0             8d
cert-manager                      cert-manager-webhook-5b7ffbdc98-pzqtr                          1/1     Running   0             8d
...
oracle-database-operator-system   oracle-database-operator-controller-manager-758497dd49-pbvvl   1/1     Running   3 (21h ago)   8d
oracle-database-operator-system   oracle-database-operator-controller-manager-758497dd49-rxgpt   1/1     Running   6 (21h ago)   8d
oracle-database-operator-system   oracle-database-operator-controller-manager-758497dd49-vpvw5   1/1     Running   3 (21h ago)   8d
```

## Binding or Creating an Oracle Database

Oracle Database Operator allows you to bind to an existing Oracle Database or create a new one in your Oracle Cloud Account. 

### Bind existing Oracle Autonomous Database using Instance Principal authentication and OCI Vault secrets.

Create Wallet Password secret and Database Admin secret before attempting to bind to an existing Autonomous Database in your Tenancy. 

export variables WALLET_OCI_SECRET_OCID, ADMIN_PASS_OCI_SECRET_OCID with the respective OCI secret OCIDs. 

Also, OCI Policies granting permissions to OKE workers nodes must be in place for the OKE cluster you are attempting to deploy AutonomousDatabase resources. 
OCI Policies required should grant access to manage autonomous-database-family. Policies are created as part of the Terraform plan  [hub terraform](../infra/hub.tf)
```
policy_oci_db    = ["Allow dynamic-group %v to manage autonomous-database-family in compartment id %v"]
```
Creating hub cluster as part of the infra layer, will automatically create them for you. 

```bash
$> cd dboperator
$> export KUBCONFIG=<path to your OKE cluster kubeconfig file. if it is in default path, no need to export>
$> export OCI_ADB_OCID=ocid1.autonomousdatabase.oc1.xxXXXXXX
$> export WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.xxxXXXXX
$> export ADMIN_PASS_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.xxxXXXXX
$> export OCI_VAULT=true
make adb/bind/vault deploy
```

### Bind existing Oracle Autonomous Database using API authentication and OCI Vault secrets.

Create Wallet Password secret and Database Admin secret before attempting to bind to an existing Autonomous Database in your Tenancy. export variables WALLET_OCI_SECRET_OCID, ADMIN_PASS_OCI_SECRET_OCID with the respective OCI secret OCIDs. 
Also, OCI Policies granting permissions to OKE workers nodes must be in place for the OKE cluster you are attempting to deploy AutonomousDatabase resources. 
Creating hub cluster as part of the infra layer, will automatically create them for you. 


```bash
$> cd dboperator
$> export OCI_ADB_OCID=ocid1.autonomousdatabase.oc1.xxXXXXXX
$> export WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.xxxXXXXX
$> export ADMIN_PASS_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.xxxXXXXX
$> export OCI_VAULT=true
make adb/bind/vault/api deploy
```


### Bind existing Oracle Autonomous Database using API authentication and kubernetes secrets.

All build actions are defined in the Modules' Makefile.  Makefile eventualy calls kustomize to create an overlay directory (OVERLAY_PATH) where kustomize.yaml will describe the replacement on kubernetes definitions in the base directory. 
Variables that affect deployment in runtime are defined in setup/common.mk Makefile. 
This option uses OCI API as a secret to authenticate to your Tenancy. 

Required Variables:  
  - OCI_ADB_OCID:  Autonomous Database OCID . i.e OCI_ADB_OCID=ocid1.autonomousdatabase.oc1.xxXXXXXX

Optional: 
  - OVERLAY_PATH:  Detauls to overlay/k8s  
  - DRY_RUN:  If set to true, no resources will be created in the Kubernetes cluster. 
  
```bash
$> cd dboperator
$> export OCI_VAULT=false
$> export OCI_ADB_OCID=ocid1.autonomousdatabase.oc1.xxXXXXXX
$> make adb/bind/secrets/api deploy 
===========> Patching /spec/details/autonomousDatabaseOCID ocid1.autonomousdatabase.oc1.xXXXXXXXXXXX
===========> Success patching dbName
===========> Binding to an existing Oracle Autonomous Database via DBOperator
===========> Authenticating to OCI via API Key
Autonomous Database (ADB) credentials
Enter Admin's password: <Type in your Autonomous Admin Password>
Autonomous Database (ADB) Wallet
Enter Wallet password: <Type in your Autonomous Admin Wallet Password>
===========> Setting Oracle Autonomous Database Wallet
configmap/oci-cred created
secret/admin-password created
secret/db-wallet-secret created
secret/oci-privatekey created
autonomousdatabase.database.oracle.com/cloudbank-adb created

```

### Bind existing Oracle Autonomous Database (OCI Instance Principal)
Instance Principal is a feature in the Oracle Cloud Infrastructure Identity and Access Management (IAM) service that based on OCI Policies defined, specific resources can perform actions on OCI Services without requiring and API key defined. More information on how to call services from OKE worker nodes, see [OCI IAM](https://docs.oracle.com/en-us/iaas/Content/Identity/Tasks/callingservicesfrominstances.htm) 

Required Variables:  
  - OCI_ADB_OCID:  Autonomous Database OCID . i.e OCI_ADB_OCID=ocid1.autonomousdatabase.oc1.xxXXXXXX

Optional: 
  - OVERLAY_PATH:  Detauls to overlay/k8s  
  - DRY_RUN:  If set to true, no resources will be created in the Kubernetes cluster. 
  
```bash
$> cd dboperator
$> export OCI_VAULT=false
$> export OCI_ADB_OCID=ocid1.autonomousdatabase.oc1.xxXXXXXX
$> make adb/bind/secrets deploy 
===========> Patching /spec/details/autonomousDatabaseOCID ocid1.autonomousdatabase.XXXXXXXXXXX
===========> Success patching dbName
===========> Binding to an existing Oracle Autonomous Database via DBOperator
===========> Authenticating to OCI via API Key
Autonomous Database (ADB) credentials
Enter Admin's password: <Type in your Autonomous Admin Password>
Autonomous Database (ADB) Wallet
Enter Wallet password: <Type in your Autonomous Admin Wallet Password>
===========> Setting Oracle Autonomous Database Wallet
secret/admin-password created
secret/db-wallet-secret created
autonomousdatabase.database.oracle.com/cloudbank-adb created
```

### Create a new Oracle Autonomous Database.

All build actions are managed inside a Module Makefile.  Makefile eventualy calls kustomize to create an overlay directory (OVERLAY_PATH) where kustomize.yaml will describe the replacement on kubernetes definitions at base directory. 
Variables that affect deployment in runtime are defined in setup/common.mk Makefile. 


Required Variables:  
  - OCI_COMPARTMENT_OCID:  Compartment OCID to create DB in. i.e OCI_COMPARTMENT_OCID=ocid1.compartment.oc1.XXX
  

Optional: 
  - OVERLAY_PATH:  Default to overlay/k8s  
  - DRY_RUN:  If set to true, no resources will be created in the Kubernetes cluster. 

```bash
$> cd dboperator
$> export OCI_COMPARTMENT_OCID=ocid1.compartment.oc1.XXX
$> make adb/create/api deploy
===========> Creating an Oracle Autonomous Database Instance via DBOperator
make .adb-create-compartment-patch
make[1]: Entering directory '/home/opc/helidon/cloudbank/dboperator'
===========> Attempting to replace compartment ocid ocid1.compartment.oc1..XXXXXXX
make[1]: Leaving directory '/home/opc/helidon/cloudbank/dboperator'
Copying OCI API key to "overlays/k8s/oci-privatekey.yaml". Path is accessible to Kustomize

===========> Authenticating to OCI via API Key
configmap not exist.. continuing
Autonomous Database (ADB) credentials
Enter Admin's password: <Type in your Autonomous Admin Password>
Autonomous Database (ADB) Wallet
Enter Wallet password: <Type in your Autonomous Admin Wallet Password>
===========> Setting Oracle Autonomous Database Wallet
configmap/oci-cred created
secret/admin-password created
secret/db-wallet-secret created
secret/oci-privatekey created
autonomousdatabase.database.oracle.com/cloudbank-adb created
```


## Run the application in Kubernetes

If you don’t have access to a Kubernetes cluster, you can [install one](https://helidon.io/docs/latest/#/about/kubernetes) on your desktop.

### Verify connectivity to cluster

```bash
kubectl cluster-info                        # Verify which cluster
kubectl get pods                            # Verify connectivity to cluster
```

### UnDeploy the application from Kubernetes

After you’re done, cleanup.

```bash
make undeploy 
make clean 
```

### Terminate Databases in Oracle Cloud Infrastructure Tenancy via Operator
Note: Oracle Database Operator does not destroy Oracle Database when resources are deleted in the Kubernetes cluster. If you want to perform a complete destroy, do
```bash
$> make DRY_RUN=false adb/terminate

===========> Terminate an existing Oracle Autonomous Database via DBOperator
make deploy
make[1]: Entering directory '/home/opc/helidon/cloudbank/dboperator'
configmap/oci-cred unchanged
secret/admin-password unchanged
secret/db-wallet-secret unchanged
secret/oci-privatekey configured
autonomousdatabase.database.oracle.com/cloudbank-adb unchanged
make[1]: Leaving directory '/home/opc/helidon/cloudbank/dboperator'
===========> HardLink set to true. Next removing Autonomous resource
/home/opc/helidon/cloudbank/setup/../bin/kustomize build overlays/k8s | yq 'select(.kind == "AutonomousDatabase")' | kubectl delete -f -
autonomousdatabase.database.oracle.com "cloudbank-adb" deleted
===========> AutonomousDatabase Kubernetes resource removed.

Note : Must manually run make undeploy to remove all other k8s resources...

$>
$>
$>make undeploy
configmap "oci-cred" deleted
secret "admin-password" deleted
secret "db-wallet-secret" deleted
secret "oci-privatekey" deleted
$>make clean
===========>  overlays/k8s contents deleted.
```

### More Options 

```bash

Usage: make <TARGETS> ...

Targets:

  help                         Show this help info.
  adb/terminate                Terminate and existing Oracle Autonomous Database in OCI via DBOperator
  adb/wallet                   Sets ADB wallet password in a secret
  oci/api                      Sets OCI API Private Key as ConfigMap
  adb/rename                   Patch database spec/details/dbName with DBNAME
  adb/create/secrets/api       Creates an Autonomous Database via DB Operator
                               Requires OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX
  adb/create/secrets           Creates an Autonomous Database via DB Operator
                               Requires OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX
  adb/create/vault            	Creates an Autonomous Database via DB Operator (Instance Principal)
                               Requires
                               OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX
                               WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
                               ADMIN_PASS_OCI_SECRET_OCID=ocid1.vaultsecret.ZZZZ
                               OCI_VAULT=true
  adb/create/vault/api        	Creates an Autonomous Database via DB Operator (OCI API)
                               Requires
                               OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX
                               WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
                               ADMIN_PASS_OCI_SECRET_OCID=ocid1.vaultsecret.ZZZZ
                               OCI_VAULT=true
  adb/bind                     Bind to an existing Oracle Autonomous Database in OCI via DBOperator
  adb/unbind                   Unbind to an existing Oracle Autonomous Database in OCI via DBOperator
  adb/bind/secrets             make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX
                               -> Optional Vars - DBNAME=(new name for database)
  adb/bind/api                 make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX
                               -> Optional Vars - DBNAME=(new name for database)
  adb/bind/vault               make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
                               -> Optional Vars - DBNAME=(new name for database)
  adb/bind/vault/api           make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
                               -> Optional Vars - DBNAME=(new name for database)
  deploy                       Kustomize build and apply
  undeploy                     Undeploy
  clean                        Delete OVERLAY files and directory
```