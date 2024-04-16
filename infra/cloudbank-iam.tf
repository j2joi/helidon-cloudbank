# Copyright (c) 2024 Oracle and/or its affiliates. All rights reserved.
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.
# 

##**************************************************************************
##                        OCI Service User
##**************************************************************************

### OCI Service User
resource "oci_identity_user" "oci_service_user" {
  compartment_id = var.tenancy_id
  description    = "Cloudbank Service User for deployment ${random_string.scaffolding_tag.result}"
  name           = "Cloudbank-service-user-${random_string.scaffolding_tag.result}"

  provider =  oci.home
  count = var.create_oci_service_user ? 1 : 0
}
resource "oci_identity_group" "oci_service_user" {
  compartment_id = var.tenancy_id
  description    = "Cloudbank Service User Group for deployment ${random_string.scaffolding_tag.result}"
  name           = "Cloudbank-service-user-group-${random_string.scaffolding_tag.result}"

  provider = oci.home
  

  count = var.create_oci_service_user ? 1 : 0
}
resource "oci_identity_user_group_membership" "oci_service_user" {
  group_id = oci_identity_group.oci_service_user[0].id
  user_id  = oci_identity_user.oci_service_user[0].id

  provider = oci.home
  count = var.create_oci_service_user ? 1 : 0
}
resource "oci_identity_user_capabilities_management" "oci_service_user" {
  user_id = oci_identity_user.oci_service_user[0].id

  can_use_api_keys             = "false"
  can_use_auth_tokens          = "false"
  can_use_console_password     = "false"
  can_use_customer_secret_keys = "false"
  can_use_smtp_credentials     = "false"

  provider = oci.home


  count = var.create_oci_service_user ? 1 : 0
}
resource "oci_identity_smtp_credential" "oci_service_user" {
  description = "Cloudbank-service-user-smtp-credential-${random_string.scaffolding_tag.result}"
  user_id     = oci_identity_user.oci_service_user[0].id

  provider = oci.home

  count = var.create_oci_service_user ? (oci_identity_user_capabilities_management.oci_service_user.0.can_use_smtp_credentials ? 1 : 0) : 0
}


resource "oci_identity_dynamic_group" "app_dynamic_group" {
  name           = "Cloudbank-dg-${random_string.scaffolding_tag.result}"
  description    = "Cloudbank Cluster Dynamic Group (${random_string.scaffolding_tag.result})"
  compartment_id = var.tenancy_id
  matching_rule  = "ANY {${join(",", local.dynamic_group_matching_rules)}}"

  provider = oci.home
  
  count = var.create_dynamic_group_for_nodes_in_compartment ? 1 : 0
}
resource "oci_identity_policy" "app_compartment_policies" {
  name           = "Cloudbank-compartment-policies-${random_string.scaffolding_tag.result}"
  description    = "Cloudbank Compartment Policies (${random_string.scaffolding_tag.result})"
  compartment_id = local.oke_compartment_ocid
  statements     = local.app_compartment_statements

  depends_on = [oci_identity_dynamic_group.app_dynamic_group]

  provider = oci.home

  // count = var.create_compartment_policies ? 1 : 0
  count = 0
}
resource "oci_identity_policy" "kms_user_group_compartment_policies" {
  name           = "Cloudbank-kms-compartment-policies-${random_string.scaffolding_tag.result}"
  description    = "Cloudbank KMS User Group Compartment Policies (${random_string.scaffolding_tag.result})"
  compartment_id = local.oke_compartment_ocid
  statements     = local.kms_user_group_compartment_statements

  depends_on = [oci_identity_dynamic_group.app_dynamic_group]

  provider = oci.home

  count = (var.create_compartment_policies && var.create_vault_policies_for_group) ? 1 : 0
}
resource "oci_identity_policy" "app_tenancy_policies" {
  name           = "Cloudbank-tenancy-policies-${random_string.scaffolding_tag.result}"
  description    = "Cloudbank Tenancy Policies (${random_string.scaffolding_tag.result})"
  compartment_id = var.tenancy_id
  statements     = local.app_tenancy_statements

  depends_on = [oci_identity_dynamic_group.app_dynamic_group]

  provider = oci.home

  count = var.create_tenancy_policies ? 1 : 0
}

# Concat Matching Rules and Policy Statements
locals {
  dynamic_group_matching_rules = concat(
    local.instances_in_compartment_rule,
    local.clusters_in_compartment_rule,    
  )
  app_tenancy_statements = concat(
    local.oci_metrics_statements
  )
  app_compartment_statements = concat(
    var.use_encryption_from_oci_vault ? local.allow_oke_use_oci_vault_keys_statements : [],    
  )
  kms_user_group_compartment_statements = concat(
    local.allow_group_manage_vault_keys_statements
  )
}

# Individual Rules
locals {
  instances_in_compartment_rule    = ["ALL {instance.compartment.id = '${local.oke_compartment_ocid}'}"]
  clusters_in_compartment_rule     = ["ALL {resource.type = 'cluster', resource.compartment.id = '${local.oke_compartment_ocid}'}"]
//   Eventually need resource principal on autonomous db.
//   autonomousdb_in_compartment_rule = ["ALL {resource.type = 'autonomousdatabase', resource.compartment.id = '${local.oke_compartment_ocid}'}'"]
}

# Individual Policy Statements
locals {
  oci_metrics_statements = [
    "Allow dynamic-group ${local.app_dynamic_group} to read metrics in tenancy",
    "Allow dynamic-group ${local.app_dynamic_group} to read compartments in tenancy"
  ]
  allow_oke_use_oci_vault_keys_statements = [
    "Allow service oke to use vaults in compartment id ${local.oke_compartment_ocid}",
    "Allow service oke to use keys in compartment id ${local.oke_compartment_ocid} where target.key.id = '${local.oci_vault_key_id}'",
    "Allow dynamic-group ${local.app_dynamic_group} to use keys in compartment id ${local.oke_compartment_ocid} where target.key.id = '${local.oci_vault_key_id}'"
  ]
  allow_group_manage_vault_keys_statements = [
    "Allow group ${var.user_admin_group_for_vault_policy} to manage vaults in compartment id ${local.oke_compartment_ocid}",
    "Allow group ${var.user_admin_group_for_vault_policy} to manage keys in compartment id ${local.oke_compartment_ocid}",
    "Allow group ${var.user_admin_group_for_vault_policy} to use key-delegate in compartment id ${local.oke_compartment_ocid}"
  ]
  allow_oke_use_autonomous_database_statements = [
    "Allow dynamic-group ${local.module_hub_dynamic_group} to use autonomous-database in compartment id ${local.oke_compartment_ocid} where target.workloadType = 'OLTP'",
    // "Allow dynamic-group ${local.app_dynamic_group} to use autonomous-database in compartment id ${local.oke_compartment_ocid} where target.workloadType = 'OLTP'",
    // "Allow dynamic-group ${local.app_dynamic_group} to manage autonomous-database in compartment id ${local.oke_compartment_ocid} where target.workloadType = 'OLTP'",
  ]
  
}

# Conditional locals
locals {
  app_dynamic_group      = var.create_dynamic_group_for_nodes_in_compartment ? oci_identity_dynamic_group.app_dynamic_group.0.name : "void"
  oci_service_user_group = var.create_oci_service_user ? oci_identity_group.oci_service_user.0.name : "void"
  oci_vault_key_id       = var.use_encryption_from_oci_vault ? (var.create_new_encryption_key ? oci_kms_key.cloudbank_key[0].id : var.existent_encryption_key_id) : "void"
}

locals {
  // oke_compartment_ocid = var.create_new_compartment_for_oke ? oci_identity_compartment.oke_compartment.0.id : var.compartment_ocid
  oke_compartment_ocid = var.compartment_id
  module_hub_dynamic_group = "cloudbank-worker-nodes"
}