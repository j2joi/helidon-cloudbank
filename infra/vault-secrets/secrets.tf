# Copyright (c) 2024 Oracle and/or its affiliates. All rights reserved.
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.
# 

resource "random_string" "secret_password" {
  length           = 16
  special          = true
  min_upper        = 3
  min_lower        = 3
  min_numeric      = 3
  min_special      = 3
  override_special = "{}#^*<>[]%~"
  count            = var.auto_generate
}


resource "oci_vault_secret" "secret" {
  // provider       = oci
  #Required
  compartment_id = var.compartment_id
  secret_content {
    #Required
    content_type = "BASE64"

    // #Optional
    content = var.base64_encode ? base64encode(local.secret_content) : local.secret_content #base64 enconded
  }
  secret_name = local.wallet_secret_name
  vault_id    = var.vault_id

  #Optional
  description = local.wallet_secret_description
  key_id      = var.management_key_id
  
  lifecycle {
   ignore_changes = [defined_tags, freeform_tags ]
  }
}

locals {
  // lookup(map, key, default)
  // no template set.  Assume is just value content
  // selected_template=var.secret_template == "" ? predifined_secret_template: true
  // template        = lookup(locals.predefined_templates, var.secret_template, "custom")
  found_templates        = lookup(var.predefined_templates, var.secret_template, "custom")
  secret_template = local.found_templates == "custom" ? var.secret_template : local.found_templates

  // Auto generate secret ? 
  secret_value = var.auto_generate < 1 ? var.secret_custom_value : random_string.secret_password[0].result
  // secret_content=use_template?replace(var.secret_template, "secret", secret):replace(var.secret_template, "secret", secret)
  secret_content = replace(local.secret_template, "secret", local.secret_value)

  wallet_secret_name        = format("%v-%v%v", var.name, var.environment,var.unique_identifier)
  wallet_secret_description = format("%v %v", var.description, var.environment)

  predefined_templates = {
    "pair"   = "key=secret"
    "single" = "secret"
  }
}

// module ""{
//   source            = "../vault_secrets"
//   compartment_id    = var.compartment_id
//   name      = ""
//   description       = ""
//   vault_id          = var.vault_id
//   environment       = var.environment
//   unique_identifier = var.unique_identifier
//   management_key_id = var.management_key_id
//   auto_generate = true
//   secret_template = "key=secret"
//   secret_custom_value = "myvalue" 
//   base64_encode = true
// }

