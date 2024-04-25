# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

module "monitoring" {
  source = "./modules/monitoring"

  depends_on = [ module.hub,module.dev ]

  compartment_id = var.compartment_id
  clusters       = var.clusters
  cluster_ids    = local.all_cluster_ids
  buckets = {
    hub = oci_objectstorage_bucket.hub_cloudbank[0].name,
    dev = oci_objectstorage_bucket.dev_cloudbank[0].name
  }
  regions = local.regions

  bastion_ip = one(element([module.hub[*].bastion_public_ip],0))
  operator_ip = one(element([module.hub[*].operator_private_ip],0))
  ssh_private_key_path = var.ssh_private_key_path

  dynamic_groups = {
    dev = oci_identity_dynamic_group.dev_dg.name
  }

  providers = {
    oci.home = oci.home
  }

  count = var.enable_monitoring ? 1: 0
}
