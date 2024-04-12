# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

module "hub" {

  source  = "oracle-terraform-modules/oke/oci"
  version = "5.1.1"

  count = lookup(lookup(var.clusters, "hub"), "enabled") ? 1 : 0

  home_region = var.home_region
  region      = lookup(local.regions, lookup(lookup(var.clusters, "hub"), "region"))

  tenancy_id = var.tenancy_id

  # general oci parameters
  compartment_id = var.compartment_id

  # ssh keys
  ssh_private_key_path = var.ssh_private_key_path
  ssh_public_key_path  = var.ssh_public_key_path

  # networking
  create_drg       = var.oke_control_plane == "private" ? true : false
  drg_display_name = "hub"

  remote_peering_connections = var.oke_control_plane == "private" ? {
    for k, v in var.clusters : "rpc-to-${k}" => {} if k != "hub"
  } : {}

  nat_gateway_route_rules = var.oke_control_plane == "private" ? [
    for k, v in var.clusters :
    {
      destination       = lookup(v, "vcn")
      destination_type  = "CIDR_BLOCK"
      network_entity_id = "drg"
      description       = "Routing to allow connectivity to ${title(k)} cluster"
    } if k != "hub"
  ] : []

  vcn_cidrs     = [lookup(lookup(var.clusters, "hub"), "vcn")]
  vcn_dns_label = "hub"
  vcn_name      = "hub"

  #subnets
  subnets = {
    bastion  = { newbits = 13, netnum = 0, dns_label = "bastion" }
    operator = { newbits = 13, netnum = 1, dns_label = "operator" }
    cp       = { newbits = 13, netnum = 2, dns_label = "cp" }
    int_lb   = { newbits = 11, netnum = 16, dns_label = "ilb" }
    pub_lb   = { newbits = 11, netnum = 17, dns_label = "plb" }
    workers  = { newbits = 2, netnum = 1, dns_label = "workers" }
    pods     = { newbits = 2, netnum = 2, dns_label = "pods" }
  }

  # bastion host
  create_bastion        = true
  bastion_allowed_cidrs = ["0.0.0.0/0"]
  bastion_upgrade       = false

  # operator host
  create_operator            = true
  operator_upgrade           = false
  create_iam_resources       = true
  create_iam_operator_policy = "always"
  operator_install_k9s       = true

  # oke cluster options
  cluster_name                = "hub"
  cluster_type                = var.cluster_type
  cni_type                    = var.preferred_cni
  control_plane_is_public     = var.oke_control_plane == "public"
  control_plane_allowed_cidrs = [local.anywhere]
  kubernetes_version          = var.kubernetes_version
  pods_cidr                   = lookup(lookup(var.clusters, "hub"), "pods")
  services_cidr               = lookup(lookup(var.clusters, "hub"), "services")


  # node pools
  allow_worker_ssh_access = true
  kubeproxy_mode          = "iptables"
  worker_pool_mode        = "node-pool"
  worker_pools = {
    cp = {
      description      = "node pool used to deploy control plane components such as Argo CD, ora-operator"
      shape            = "VM.Standard.E4.Flex",
      ocpus            = 2,
      memory           = 64,
      size             = 2,
      boot_volume_size = 150,
      defined_tags     = { "hub.role" = "cp" },
      node_labels = {
        "argocd"       = "true",
        "clusterapi"   = "true",
        "ora-operator" = "true"
      }
    }
    # force all pods to cp node pools so we can create a dynamic group for @j2joi. 
    # TODO: set labels on cp node pool, install Argo CD with helm chart and set nodeSelectors and affinity
    #       so Argo CD and ora-operator deploy on cp worker nodes
    # monitoring = {
    #   description      = "node pool used to run Thanos components"
    #   shape            = "VM.Standard.E4.Flex",
    #   ocpus            = 2,
    #   memory           = 64,
    #   size             = 1, # set to 1 for now to test affinity rules for argo cd, capi and ora-operator
    #   boot_volume_size = 150,
    #   defined_tags     = { "hub.role" = "monitoring" },
    #   node_labels = {
    #     "app" = "thanos",
    #   }
    # }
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
    oci      = oci.hub
    oci.home = oci.home
  }
}

locals {
  hub_state_id           = module.hub[0].state_id
  hub_control_plane_name = format("hub-controlplane-%v", local.hub_state_id)

  # dynamic group membership
  cp_dynamic_group_rule = format("ALL {tag.%v.role='cp'}", lookup(var.hub_control_plane,"namespace","cp"))
  
  # policies for control plane node pool dynamic group
  policy_oci_capi = [
    "Allow dynamic-group %v to manage cluster-node-pools in compartment id %v",
    "Allow dynamic-group %v to manage compute-management-family in compartment id %v",
    "Allow dynamic-group %v to manage instance-family in compartment id %v",
    "Allow dynamic-group %v to manage volume-family in compartment id %v",
    "Allow dynamic-group %v to use subnets in compartment id %v",
    "Allow dynamic-group %v to read virtual-network-family in compartment id %v",
    "Allow dynamic-group %v to use vnics in compartment id %v",
    "Allow dynamic-group %v to inspect compartments in compartment id %v",
    "Allow dynamic-group %v to use network-security-groups in compartment id %v",
    "Allow dynamic-group %v to manage cluster-family in compartment id %v"
  ]

  policy_oci_db    = ["Allow dynamic-group %v to manage autonomous-database-family in compartment id %v"]
  policy_oci_vault = ["Allow dynamic-group %v to manage secret-family in compartment id %v"]

  combined_policies = flatten([local.policy_oci_capi, local.policy_oci_db,local.policy_oci_vault])

  control_plane_policy_statements = tolist([
    for s in local.combined_policies: formatlist(s,oci_identity_dynamic_group.hub_cp.name,var.compartment_id)
  ])
}

resource "oci_identity_dynamic_group" "hub_cp" {
  provider       = oci.home
  compartment_id = var.tenancy_id # dynamic groups exist in root compartment (tenancy)
  description    = format("Dynamic group for hub control plane node pool for OKE Terraform state %v", local.hub_state_id)
  matching_rule  = local.cp_dynamic_group_rule
  name           = local.hub_control_plane_name
  defined_tags   = { "hub.role" = "cp" }
  lifecycle {
    ignore_changes = [defined_tags, freeform_tags]
  }
}

resource "oci_identity_policy" "hub_cp" {
  provider       = oci.home
  compartment_id = var.compartment_id
  description    = format("Dynamic group for hub control plane node pool for OKE Terraform state %v", local.hub_state_id)
  name           = local.hub_control_plane_name
  statements     = flatten(local.control_plane_policy_statements)
  defined_tags   = { "hub.role" = "cp" }
  lifecycle {
    ignore_changes = [defined_tags, freeform_tags]
  }
}

output "hub_dynamic_group_name" {
  value = oci_identity_dynamic_group.hub_cp.name
}