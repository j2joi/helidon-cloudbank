# Copyright (c) 2024 Oracle and/or its affiliates. All rights reserved.
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.
# 

// module ""{
//   source            = "../vault_secrets"
//   compartment_id    = var.compartment_id
//   name      = ""
//   description       = ""
//   vault_id          = var.vault_id
//   environment       = var.environment
//   unique_identifier = var.unique_identifier
//   management_key_id = var.management_key_id
//   auto_generate = 1  (optional)
//   secret_template = "key=secret" (optional)
//   secret_custom_value = "myvalue" (optional)
//   base64_encode = true (optional)
// }
variable "unique_identifier" {
  type = string
  default = ""
  description = "Secret Name unique identifier"
}

variable "secret_template" {
  type        = string
  default     = "single"
  description = "Secret in key-value format. Set Key."
}

variable "secret_custom_value" {
  type        = string
  default     = ""
  description = "List of Secret values"
}

variable "compartment_id" {
  type         = string
  nullable = false
  description  = "OCI compartment OCID"
}

variable "name" {
  type         = string
  nullable = false
  description  = "Secret Name"
}

variable "description" {
  type        = string
  default     = ""
  description = "Secret Description."
}

variable "vault_id" {
  type         = string
  nullable = false
  description  = "OCI vault OCID"
}


variable "environment" {
  type        = string
  description = "Environment Identifier."
}

variable "management_key_id" {
  type        = string
  description = "Environment Identifier."
}

variable "base64_encode" {
  type        = string
  default     = true
  description = "Is the provided custom secret enconded ?"
}
// variable "defined_tags" {

// }

variable "auto_generate" {
  default     = 0
  description = "Number of password to generate with Random String"
}

variable "key" {
  type        = string
  nullable = true
  default = ""
  description = "Secret in key-value format. Set Key."
}

variable "predefined_templates" {
  type = map(string)
  nullable = true
  description = "predefined secret templates"
  default = {
    pair   = "key=secret"
    single = "secret"
  }
}
