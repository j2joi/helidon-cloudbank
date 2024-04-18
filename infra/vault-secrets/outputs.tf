# Copyright (c) 2024 Oracle and/or its affiliates. All rights reserved.
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.
# 

output "name" {
  value = oci_vault_secret.secret.secret_name
}

output "id" {
  value = oci_vault_secret.secret.id
}