# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

////////////////////////
// oci vault integration
variable "create_new_vault_id" {
  default     = true
  description = "Create a new Vault in OCI?"
  type        = bool
}

variable "create_new_encryption_key" {
  default     = true
  description = "Create a new encryption key in OCI?"
  type        = bool
}

variable "use_encryption_from_oci_vault" {
  default     = true
  description = "Use encryption from OCI Vault?"
  type        = bool
}

variable "existent_encryption_key_id" {
  default     = ""
  description = "Existing encryption Key OCID"
  type        = string
}

variable "existent_vault_mgmt_endpoint" {
  default     = ""
  description = "Existing encryption Key OCID"
  type        = string
  // validation {
  //   condition     = var.use_encryption_from_oci_vault && ! var.create_new_vault_id
  //   error_message = "create_new_vault_id set to false. Vault Mgmt endpoint must be set."
  // }
}

variable "existent_vault_id" {
  default     = ""
  description = "Existing encryption Key OCID"
  type        = string
  // validation {
  //   condition     = var.use_encryption_from_oci_vault && ! var.create_new_vault_id
  //   error_message = "create_new_vault_id set to false. Vault Mgmt endpoint must be set."
  // }
}



variable "create_vault_policies_for_group" {
  default = false
}
////////////////////////
////////////////////////
// Store oci Autonomous Database admin's password in OCI Vault
variable "create_db_admin_vault_secret" {
  default = false
}

// Store oci Autonomous Database wallet's password in OCI Vault
variable "create_db_wallet_vault_secret" {
  default = false
}

////////////////////////
/////////////////////////
variable "create_oci_service_user" {
  default     = false
  description = "Create a user to deploy Cloudbank in OCI"
  type        = bool
}

variable "create_compartment_policies" {
  default     = true
  description = "Create a Comparment Policies for OCI Services?"
  type        = bool
}

variable "create_tenancy_policies" {
  default     = true
  description = "Create Tenancy level Policies?"
  type        = bool
}

variable "user_admin_group_for_vault_policy" {
  default = "Cloudbank Administrators"
  type    = string
}
////////////////////////
