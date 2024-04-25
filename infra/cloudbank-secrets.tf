# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

#Autonomous Database Wallet Password secret
# ociSecret:
#   # The OCID of the OCI Secret that holds the password of the ADMIN account. It should start with ocid1.vaultsecret... .
#   ocid: ocid1.vaultsecret...

// Path: spec.details.wallet.password.ociSecret.ocid : ocid1.vaultsecret...      
// autonomousDatabaseOCID: ocid1.autonomousdatabase...
// wallet:
//   # Insert a name of the secret where you want the wallet to be stored. The default name is <metadata.name>-instance-wallet.
//   name: cloudbank-db-wallet
//   password:
//     # Comment out k8sSecret and uncomment ociSecret if you pass the admin password using OCI Secret.
//     k8sSecret:
//       # The Name of the K8s secret where you want to hold the password of the ADMIN account.
//       name: cloudbank-db-wallet-password
//     # ociSecret:
//     #   # The OCID of the OCI Secret that holds the password of the ADMIN account. It should start with ocid1.vaultsecret... .
//     #   ocid: ocid1.vaultsecret...  

module "wallet_password" {
  source         = "./vault-secrets"
  compartment_id = var.compartment_id
  name           = "cloudbankdb-wallet"
  description    = "cloudbankdb wallet password"
  vault_id       = local.vault_ocid
  environment    = local.hub_state_id
  management_key_id = local.kms_key_ocid
  //   defined_tags      = var.defined_tags
  auto_generate = 1
  count         = var.create_db_wallet_vault_secret ? 1 : 0
}

// // #Autonomous Database Admin Account Password as a OCI Secret
// // #Path: spec.details.adminPassword.ociSecret.ocid : ocid1.vaultsecret...      
// //  adminPassword:
// //       # Comment out k8sSecret and uncomment ociSecret if you pass the admin password using OCI Secret.
// //       k8sSecret:
// //         # The Name of the K8s secret where you want to hold the password of the ADMIN account.
// //         name: admin-password
// //       # ociSecret:
// //       #   # The OCID of the OCI Secret that holds the password of the ADMIN account. It should start with ocid1.vaultsecret... .
// //       #   ocid: ocid1.vaultsecret...

module "db_admin_password"{
  source            = "./vault-secrets"
  compartment_id    = var.compartment_id
  name     			= "cloudbankdb-admin-password"
  description       = "cloudbankdb admin password"
  vault_id          = local.vault_ocid
  environment       = local.hub_state_id
  management_key_id = local.kms_key_ocid
  //   defined_tags      = var.defined_tags
  // secret_template = "cloudbankdb-admin-password=secret"
  auto_generate=1
  count=var.create_db_wallet_vault_secret ? 1 : 0
}

// Create a secret with custom value base64 enconded already. No need to re encode , base64_encode=false
// module "db_admin_password_custom"{
//   source            = "./vault-secrets"
//   compartment_id    = var.compartment_id
//   name     			= "cloudbankdb-admin-password"
//   description       = "cloudbankdb admin password"
//   vault_id          = local.vault_ocid
//   environment       = local.hub_state_id
//   unique_identifier = "test2"
//   management_key_id = local.kms_key_ocid
//   secret_custom_value = "Y2xvdWRiYW5rZGItYWRtaW4tcGFzc3dvcmQ9V0VMX0NvbWVfITIzIw=="
//   base64_encode = false
//   count=var.create_db_wallet_vault_secret ? 1 : 0
// }

output "db_wallet_secret_id"  {
	value = try(module.wallet_password[0].id,"")
}

output "db_admin_password_secret_id"  {
	value = try(module.db_admin_password[0].id,"")
}

output "db_admin_password_secret_name"  {
	value = try(module.db_admin_password[0].name,"")
}

