# # Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# # Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

locals {

  # thanos buckets oke workload identity statement
  thanos_buckets_oke_workload_identity_policy_compactor    = "Allow any-user to manage buckets in compartment id %s where all {request.principal.type='workload',request.principal.cluster_id='%s',request.principal.service_account='thanos-compactor'}"
  thanos_buckets_oke_workload_identity_policy_receive      = "Allow any-user to manage buckets in compartment id %s where all {request.principal.type='workload',request.principal.cluster_id='%s',request.principal.service_account='thanos-receive'}"
  thanos_buckets_oke_workload_identity_policy_storegateway = "Allow any-user to manage buckets in compartment id %s where all {request.principal.type='workload',request.principal.cluster_id='%s',request.principal.service_account='thanos-storegateway'}"

  # thanos objects oke workload identity statement
  thanos_objects_oke_workload_identity_policy_compactor    = "Allow any-user to manage objects in compartment id %s where all {request.principal.type='workload',request.principal.cluster_id='%s',request.principal.service_account='thanos-compactor'}"
  thanos_objects_oke_workload_identity_policy_receive      = "Allow any-user to manage objects in compartment id %s where all {request.principal.type='workload',request.principal.cluster_id='%s',request.principal.service_account='thanos-receive'}"
  thanos_objects_oke_workload_identity_policy_storegateway = "Allow any-user to manage objects in compartment id %s where all {request.principal.type='workload',request.principal.cluster_id='%s',request.principal.service_account='thanos-storegateway'}"


  thanos_buckets_compactor_policy_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_buckets_oke_workload_identity_policy_compactor, var.compartment_id, v) if lookup(lookup(var.clusters, k), "cluster_type") == "enhanced"
  ])

  thanos_buckets_compactor_receive_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_buckets_oke_workload_identity_policy_receive, var.compartment_id, v) if lookup(lookup(var.clusters, k), "cluster_type") == "enhanced"
  ])

  thanos_buckets_compactor_storegateway_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_buckets_oke_workload_identity_policy_storegateway, var.compartment_id, v) if lookup(lookup(var.clusters, k), "cluster_type") == "enhanced"
  ])

  thanos_objects_compactor_policy_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_objects_oke_workload_identity_policy_compactor, var.compartment_id, v) if lookup(lookup(var.clusters, k), "cluster_type") == "enhanced"
  ])

  thanos_objects_compactor_receive_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_objects_oke_workload_identity_policy_receive, var.compartment_id, v) if lookup(lookup(var.clusters, k), "cluster_type") == "enhanced"
  ])

  thanos_objects_compactor_storegateway_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_objects_oke_workload_identity_policy_storegateway, var.compartment_id, v) if lookup(lookup(var.clusters, k), "cluster_type") == "enhanced"
  ])
  thanos_oke_workload_identity_policy_statement = concat(
    local.thanos_buckets_compactor_policy_statement, 
    local.thanos_buckets_compactor_receive_statement, 
    local.thanos_buckets_compactor_storegateway_statement,
    local.thanos_objects_compactor_policy_statement, 
    local.thanos_objects_compactor_receive_statement, 
    local.thanos_objects_compactor_storegateway_statement)

  # thanos instance_principal policy statement
  thanos_bucket_instance_principal  = "Allow dynamic-group %s to manage buckets in compartment id %s"
  thanos_objects_instance_principal = "Allow dynamic-group %s to manage objects in compartment id %s"
  thanos_bucket_instance_principal_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_bucket_instance_principal, var.compartment_id) if lookup(lookup(var.clusters, k), "cluster_type") == "basic"
  ])
  thanos_object_instance_principal_statement = tolist([
    for k, v in var.cluster_ids :
    formatlist(local.thanos_objects_instance_principal, var.compartment_id) if lookup(lookup(var.clusters, k), "cluster_type") == "basic"
  ])

  thanos_instance_principal_policy_statement = concat(local.thanos_bucket_instance_principal_statement, local.thanos_object_instance_principal_statement)
}

#to rename to thanos-policy insstead of workload-identity
resource "oci_identity_policy" "workload-identity" {
  provider       = oci.home
  compartment_id = var.compartment_id
  description    = format("Workload Identity Policy for OKE clusters to write metrics to Object Storage")
  name           = "cloudbank-thanos"
  statements     = flatten([local.thanos_oke_workload_identity_policy_statement, local.thanos_instance_principal_policy_statement])

  lifecycle {
    ignore_changes = [defined_tags, freeform_tags]
  }
}


# thanos templates 

locals {

  thanos_instance_principal_template = "thanos-storage-instance.template.yaml"
  thanos_oke_workload_template       = "thanos-storage-workload.template.yaml"

  thanos_storage_templates = {
    for k, v in var.cluster_ids :
    k => tobool(lookup(lookup(var.clusters, k), "cluster_type") == "basic") ?
    templatefile("${path.module}/resources/${local.thanos_instance_principal_template}", {
      bucket_name = lookup(var.buckets, k)
      compartment = var.compartment_id
      region      = lookup(var.regions, lookup(lookup(var.clusters, k), "region"))
    }) :
    templatefile("${path.module}/resources/${local.thanos_oke_workload_template}", {
      bucket_name = lookup(var.buckets, k)
      compartment = var.compartment_id
      region      = lookup(var.regions, lookup(lookup(var.clusters, k), "region"))
    })
  }

  thanos_dev_template = templatefile("${path.module}/resources/thanos-dev.template.yaml", {})

  kps_dev_template = templatefile("${path.module}/resources/kps-dev.template.yaml", {})
}

resource "null_resource" "create_thanos_storage" {
  for_each = var.cluster_ids
  connection {
    host        = var.operator_ip
    private_key = file(var.ssh_private_key_path)
    timeout     = "40m"
    type        = "ssh"
    user        = "opc"

    bastion_host        = var.bastion_ip
    bastion_user        = "opc"
    bastion_private_key = file(var.ssh_private_key_path)
  }

  provisioner "file" {
    content     = try(lookup(local.thanos_storage_templates, each.key))
    destination = "/home/opc/thanos_${each.key}_storage.yaml"
  }

  triggers = {
    clusters = length(var.cluster_ids)
  }
}

resource "null_resource" "create_thanos_helm" {
  connection {
    host        = var.operator_ip
    private_key = file(var.ssh_private_key_path)
    timeout     = "40m"
    type        = "ssh"
    user        = "opc"

    bastion_host        = var.bastion_ip
    bastion_user        = "opc"
    bastion_private_key = file(var.ssh_private_key_path)
  }

  provisioner "file" {
    content     = try(local.thanos_dev_template)
    destination = "/home/opc/thanos_dev.yaml"
  }
}

resource "null_resource" "create_kps_helm" {
  connection {
    host        = var.operator_ip
    private_key = file(var.ssh_private_key_path)
    timeout     = "40m"
    type        = "ssh"
    user        = "opc"

    bastion_host        = var.bastion_ip
    bastion_user        = "opc"
    bastion_private_key = file(var.ssh_private_key_path)
  }

  provisioner "file" {
    content     = try(local.kps_dev_template)
    destination = "/home/opc/kps_dev.yaml"
  }
}
