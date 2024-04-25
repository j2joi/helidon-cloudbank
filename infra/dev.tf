# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

module "dev" {

  source  = "oracle-terraform-modules/oke/oci"
  version = "5.1.1"

  count = lookup(lookup(var.clusters, "dev"), "enabled", false) ? 1 : 0

  home_region = var.home_region
  region      = lookup(local.regions, lookup(lookup(var.clusters, "dev"), "region"))

  tenancy_id = var.tenancy_id

  # general oci parameters
  compartment_id = var.compartment_id

  # ssh keys
  ssh_private_key_path = var.ssh_private_key_path
  ssh_public_key_path  = var.ssh_public_key_path

  # networking
  create_drg       = var.oke_control_plane == "private" ? true : false
  drg_display_name = "dev"

  remote_peering_connections = var.oke_control_plane == "private" ? {
    for k, v in var.clusters : "rpc-to-${k}" => {} if k != "dev"
  } : {}

  nat_gateway_route_rules = var.oke_control_plane == "private" ? [
    for k, v in var.clusters :
    {
      destination       = lookup(v, "vcn")
      destination_type  = "CIDR_BLOCK"
      network_entity_id = "drg"
      description       = "Routing to allow connectivity to ${title(k)} cluster"
    } if k != "dev"
  ] : []

  vcn_cidrs     = [lookup(lookup(var.clusters, "dev"), "vcn")]
  vcn_dns_label = "dev"
  vcn_name      = "dev"

  #subnets
  subnets = {
    cp      = { newbits = 13, netnum = 2, dns_label = "cp" }
    int_lb  = { newbits = 11, netnum = 16, dns_label = "ilb" }
    pub_lb  = { newbits = 11, netnum = 17, dns_label = "plb" }
    workers = { newbits = 2, netnum = 1, dns_label = "workers" }
    pods    = { newbits = 2, netnum = 2, dns_label = "pods" }
  }

  # bastion host
  # create bastion host if deployment model is evaluation
  create_bastion        = alltrue([lookup(lookup(var.clusters, "hub"), "enabled"), var.deployment_model == "production"]) ? false : true
  bastion_allowed_cidrs = ["0.0.0.0/0"]
  bastion_upgrade       = false

  # operator host
  # create operator host if deployment model is evaluation
  create_operator            = alltrue([lookup(lookup(var.clusters, "hub"), "enabled"), var.deployment_model == "production"]) ? false : true
  operator_upgrade           = false
  create_iam_resources       = true
  create_iam_operator_policy = "always"
  operator_install_k9s       = true

  # oke cluster options
  cluster_name                = "dev"
  cluster_type                = lookup(lookup(var.clusters, "dev"), "cluster_type", var.cluster_type)
  cni_type                    = var.preferred_cni
  control_plane_is_public     = var.oke_control_plane == "public"
  control_plane_allowed_cidrs = [local.anywhere]
  kubernetes_version          = var.kubernetes_version
  pods_cidr                   = lookup(lookup(var.clusters, "dev"), "pods")
  services_cidr               = lookup(lookup(var.clusters, "dev"), "services")

  # node pools
  kubeproxy_mode   = "iptables"
  worker_pool_mode = "node-pool"
  worker_pools = {
    nodepool-platform-1 = {
      description      = "node pool used to deploy platform components e.g. ora-operator, Thanos"
      shape            = "VM.Standard.E4.Flex",
      ocpus            = 2,
      memory           = 64,
      size             = 1,
      boot_volume_size = 150,
      # used for dynamic group membership when using instance_principal
      defined_tags = {
        "dev.role" = "platform"
      },
      # used for node selection
      node_labels = {
        ora-operator = "enabled"
        thanos       = "enabled"
      }
    }
    nodepool-helidon = {
      description      = "node pool to run Helidon"
      shape            = "VM.Standard.E4.Flex",
      ocpus            = 2,
      memory           = 64,
      size             = 1,
      boot_volume_size = 150,
      node_labels = {
        "app" = "cloudbank"
      }
    }
  }
  worker_cloud_init = local.worker_cloud_init
  worker_image_type = "oke"

  # oke load balancers
  load_balancers          = "both"
  preferred_load_balancer = "public"

  allow_rules_internal_lb = merge(
    # TODO: rules for service mesh when using DRG and RPC
  )

  allow_rules_public_lb = {
    for p in local.public_lb_allowed_ports :

    format("Allow ingress to port %v", p) => {
      protocol = local.tcp_protocol, port = p, source = "0.0.0.0/0", source_type = local.rule_type_cidr,
    }
  }

  user_id = var.user_id

  providers = {
    oci      = oci.dev
    oci.home = oci.home
  }
}

locals {
  dev_state_id           = module.dev[0].state_id
  dev_instance_principal = format("dev-%v", local.dev_state_id)

  # dynamic group membership
  dev_dynamic_group_rule = format("ALL {tag.%v.role='platform'}", lookup(var.tag_namespace, "dev", "dev"))

  dev_policy_oci_db    = ["Allow dynamic-group %v to manage autonomous-database-family in compartment id %v"]
  dev_policy_oci_vault = ["Allow dynamic-group %v to manage secret-family in compartment id %v"]

  dev_combined_policies = flatten([local.policy_oci_capi, local.dev_policy_oci_db, local.dev_policy_oci_vault])

  dev_control_plane_policy_statements = tolist([
    for s in local.dev_combined_policies : formatlist(s, oci_identity_dynamic_group.dev_dg.name, var.compartment_id)
  ])
}

resource "oci_identity_dynamic_group" "dev_dg" {
  provider       = oci.home
  compartment_id = var.tenancy_id # dynamic groups exist in root compartment (tenancy)
  description    = format("Dynamic group for dev control plane node pool for OKE Terraform state %v", local.dev_state_id)
  matching_rule  = local.dev_dynamic_group_rule
  name           = local.dev_instance_principal
  defined_tags   = { "dev.role" = "platform" }
  lifecycle {
    ignore_changes = [defined_tags, freeform_tags]
  }
}

resource "oci_identity_policy" "dev_dg" {
  provider       = oci.home
  compartment_id = var.compartment_id
  description    = format("Dynamic group for dev control plane node pool for OKE Terraform state %v", local.dev_state_id)
  name           = local.dev_instance_principal
  statements     = flatten(local.dev_control_plane_policy_statements)
  defined_tags   = { "dev.role" = "platform" }
  lifecycle {
    ignore_changes = [defined_tags, freeform_tags]
  }
}

resource "oci_objectstorage_bucket" "dev_cloudbank" {
  compartment_id = var.compartment_id
  name           = format("dev-cloudbank-%v", local.dev_state_id)
  namespace      = var.object_namespace

  provider = oci.dev

  count = lookup(lookup(var.clusters, "dev"), "enabled") ? 1 : 0
}
