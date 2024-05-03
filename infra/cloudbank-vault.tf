# Copyright (c) 2024 Oracle and/or its affiliates. All rights reserved.
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.

### OCI Vault vault
resource "oci_kms_vault" "cloudbank_vault" {
  compartment_id = var.compartment_id
  display_name   = "${local.vault_display_name} - ${local.hub_state_id}"
  vault_type     = local.vault_type[0]
  count          = var.use_encryption_from_oci_vault ? local.use_existent_vault : 0
}

### OCI Vault key
resource "oci_kms_key" "cloudbank_key" {
  compartment_id      = var.compartment_id
  display_name        = "${local.vault_key_display_name} - ${local.hub_state_id}"
  management_endpoint = local.vault_mgmt_endpoint

  key_shape {
    algorithm = local.vault_key_key_shape_algorithm
    length    = local.vault_key_key_shape_length
  }
  count = var.existent_encryption_key_id == "" && var.use_encryption_from_oci_vault ? 1 : 0
}

### Vault and Key definitions
locals {
  vault_display_name            = "Cloudbank Vault"
  vault_key_display_name        = "Cloudbank Key"
  vault_key_key_shape_algorithm = "AES"
  vault_key_key_shape_length    = 32
  vault_type                    = ["DEFAULT", "VIRTUAL_PRIVATE"]

  use_existent_vault  = try(var.existent_vault_mgmt_endpoint, "notset") != "notset" ? 0 : 1
  vault_ocid          = try((var.existent_vault_mgmt_endpoint == "" ? null : var.existent_vault_id), oci_kms_vault.cloudbank_vault[0].id)
  vault_mgmt_endpoint = try(var.existent_vault_mgmt_endpoint, oci_kms_vault.cloudbank_vault[0].management_endpoint)
  kms_key_ocid        = var.existent_encryption_key_id == "" && var.use_encryption_from_oci_vault ? oci_kms_key.cloudbank_key[0].id : null
}
