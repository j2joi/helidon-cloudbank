# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

module "prod" {

  source  = "oracle-terraform-modules/oke/oci"
  version = "5.1.1"

  count = lookup(lookup(var.clusters, "prod"), "enabled", false) ? 1 : 0

  home_region = var.home_region
  region      = lookup(local.regions, lookup(lookup(var.clusters, "prod"), "region"))

  tenancy_id = var.tenancy_id

  # general oci parameters
  compartment_id = var.compartment_id

  # ssh keys
  ssh_private_key_path = var.ssh_private_key_path
  ssh_public_key_path  = var.ssh_public_key_path

  # networking
  create_drg       = var.oke_control_plane == "private" ? true : false
  drg_display_name = "prod"

  remote_peering_connections = var.oke_control_plane == "private" ? {
    for k, v in var.clusters : "rpc-to-${k}" => {} if k != "prod"
  } : {}

  nat_gateway_route_rules = var.oke_control_plane == "private" ? [
    for k, v in var.clusters :
    {
      destination       = lookup(v, "vcn")
      destination_type  = "CIDR_BLOCK"
      network_entity_id = "drg"
      description       = "Routing to allow connectivity to ${title(k)} cluster"
    } if k != "hprodub"
  ] : []

  vcn_cidrs     = [lookup(lookup(var.clusters, "prod"), "vcn")]
  vcn_dns_label = "prod"
  vcn_name      = "prod"

  #subnets
  subnets = {
    cp      = { newbits = 13, netnum = 2, dns_label = "cp" }
    int_lb  = { newbits = 11, netnum = 16, dns_label = "ilb" }
    pub_lb  = { newbits = 11, netnum = 17, dns_label = "plb" }
    workers = { newbits = 2, netnum = 1, dns_label = "workers" }
    pods    = { newbits = 2, netnum = 2, dns_label = "pods" }
  }

  # bastion host
  create_bastion        = false
  bastion_allowed_cidrs = ["0.0.0.0/0"]
  bastion_upgrade       = false

  # operator host
  create_operator            = false
  operator_upgrade           = false
  create_iam_resources       = true
  create_iam_operator_policy = "always"
  operator_install_k9s       = true

  # oke cluster options
  cluster_name                = "prod"
  cluster_type                = lookup(lookup(var.clusters, "prod"), "cluster_type", var.cluster_type)
  cni_type                    = var.preferred_cni
  control_plane_is_public     = var.oke_control_plane == "public"
  control_plane_allowed_cidrs = [local.anywhere]
  kubernetes_version          = var.kubernetes_version
  pods_cidr                   = lookup(lookup(var.clusters, "prod"), "pods")
  services_cidr               = lookup(lookup(var.clusters, "prod"), "services")


  # node pools
  kubeproxy_mode   = "iptables"
  worker_pool_mode = "node-pool"
  worker_pools = {
    cloudbank-1 = {
      description      = "node pool to run Tekton"
      shape            = "VM.Standard.E4.Flex",
      ocpus            = 2,
      memory           = 64,
      size             = 3,
      boot_volume_size = 150,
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
    oci      = oci.prod
    oci.home = oci.home
  }
}

resource "oci_objectstorage_bucket" "prod_cloudbank" {
  compartment_id = var.compartment_id
  name           = "${local.hub_state_id}-cloudbank-prod"
  namespace      = var.object_namespace

  provider = oci.prod

  count = lookup(lookup(var.clusters, "prod"), "enabled") ? 1 : 0
}