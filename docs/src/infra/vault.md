# Vault

## Create Vault 

1. Create terraform variables. 

In the terraform.tfvars, enable the properties depending on the scenario you would like to run. 

- Create a OCI Vault and New Encryption Key
```
terraform.tfvars
...snip.../
use_encryption_from_oci_vault = true
create_new_vault_id = true
create_new_encryption_key = true
```
- Use an existing OCI Vault and New Encryption Key
```
use_encryption_from_oci_vault = true
create_new_vault_id = false
existent_vault_mgmt_endpoint = "https://YYYYXXXX-management.kms.<region>.oraclecloud.com"
existent_vault_id = ocid1.vault.oc1.ZZZZZ"
create_new_encryption_key = true
```

- Use an existing OCI Vault and existing Encryption Key
```
use_encryption_from_oci_vault = true
create_new_vault_id = false
existent_vault_mgmt_endpoint = "https://YYYYXXXX-management.kms.<region>.oraclecloud.com"
existent_vault_id = ocid1.vault.oc1.ZZZZZ
create_new_encryption_key = false
existent_encryption_key_id = ocid1.encryption.oc1.YYYY
```
## Create Secrets.

1. Create Database Secrets via Terraform

If you opt to create Database Secrets in OCI Vault to be used with Autonomous Database via DB Operator. 
Note that by default secrets are randomly generated. 

- Create Random secrets in Terraform 
```
create_db_admin_vault_secret = true
create_db_wallet_vault_secret = true
```

After `terraform apply` , the secrets OCIDs will be included in the terraform output under:
"db_wallet_secret_id"
"db_admin_password_secret_id"
"db_admin_password_secret_name"


- Custom secrets in Terraform 
If you want to pass your own base64 encoded secrets.  edit `infra/cloudbank-secrets.tf` and update module "db_admin_password".

For example, 
```
// Create a secret with custom value base64 enconded already.
// module "db_admin_password_custom"{
//   source            = "./vault-secrets"
//   compartment_id    = var.compartment_id
//   name     			= "cloudbankdb-admin-password"
//   description       = "cloudbankdb admin password"
//   vault_id          = local.vault_ocid
//   environment       = local.hub_state_id
//   management_key_id = local.kms_key_ocid
//   secret_custom_value = "Y2xvdWRiYW5rZGItYWRtaW4tcGFzc3dvcmQ9V0VMX0NvbWVfITIzIw=="
//   base64_encode = false
//   count=var.create_db_wallet_vault_secret ? 1 : 0
// }
```

2. Create Secrets via OCI CLI. 
Download OCI CLI and configure it with your OCI Profile. 

```bash
./dboperator/scripts/create-adb-vault-secrets.sh oci -wallet -admin -vault_id <ocid1.vault.oc1.ZZZZZ> -region <us-ashburn-1> 
```


