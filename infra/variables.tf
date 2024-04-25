# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

# OCI Provider parameters
variable "api_fingerprint" {
  default     = ""
  description = "Fingerprint of the API private key to use with OCI API."
  type        = string
}

variable "api_private_key_path" {
  default     = ""
  description = "The path to the OCI API private key."
  type        = string
}

variable "home_region" {
  description = "The tenancy's home region."
  type        = string
}

variable "tenancy_id" {
  description = "The tenancy id of the OCI Cloud Account in which to create the resources."
  type        = string
}

variable "user_id" {
  description = "The id of the user that Terraform will use to create the resources."
  type        = string
  default     = ""
}

# General OCI parameters
variable "compartment_id" {
  description = "The compartment id where to create all resources."
  type        = string
}

# ssh keys
variable "ssh_private_key_path" {
  default     = "none"
  description = "The path to ssh private key."
  type        = string
}

variable "ssh_public_key_path" {
  default     = "none"
  description = "The path to ssh public key."
  type        = string
}

# clusters

variable "cluster_type" {
  description = "Default cluster type for all clusters. Used if cluster_type is not specified for each. Set to basic for users who just want to try."
  type        = string
  default     = "basic"

  validation {
    condition     = contains(["basic", "enhanced"], lower(var.cluster_type))
    error_message = "Accepted values are 'basic' or 'enhanced'."
  }
}

variable "clusters" {
  description = "A map of cidrs for vcns, pods and services for each region"
  type        = map(any)
  default = {
    hub  = { region = "ashburn", vcn = "10.1.0.0/16", pods = "10.201.0.0/16", services = "10.101.0.0/16", enabled = true, cluster_type = "enhanced" }
    dev  = { region = "chicago", vcn = "10.2.0.0/16", pods = "10.202.0.0/16", services = "10.102.0.0/16", enabled = false, cluster_type = "enhanced" }
    prod = { region = "sanjose", vcn = "10.3.0.0/16", pods = "10.203.0.0/16", services = "10.103.0.0/16", enabled = false, cluster_type = "enhanced" }
    dr   = { region = "phoenix", vcn = "10.4.0.0/16", pods = "10.204.0.0/16", services = "10.104.0.0/16", enabled = false, cluster_type = "enhanced" }
  }
}

variable "deployment_model" {
  description = "Whether using for production clusters or evaluation only. When in evaluation mode, only the dev cluster will be created. Evaluation mode is useful for labs."
  type        = string
  default     = "production"
  validation {
    condition     = contains(["production", "evaluation"], lower(var.deployment_model))
    error_message = "Accepted values are 'production' or 'evaluation'."
  }
}

variable "kubernetes_version" {
  default     = "v1.28.2"
  description = "The version of Kubernetes to use."
  type        = string
}

variable "oke_control_plane" {
  default     = "public"
  description = "Whether to keep all OKE control planes public or private."
  type        = string

  validation {
    condition     = contains(["public", "private"], lower(var.oke_control_plane))
    error_message = "Accepted values are 'public' or 'private'."
  }
}

variable "preferred_cni" {
  default     = "flannel"
  description = "Whether to use flannel or NPN"
  type        = string

  validation {
    condition     = contains(["flannel", "npn"], lower(var.preferred_cni))
    error_message = "Accepted values are 'flannel' or 'npn'."
  }
}

# node pools
variable "worker_cloud_init" {
  default     = []
  description = "List of maps containing cloud init MIME part configuration for worker nodes. Merged with pool-specific definitions. See https://registry.terraform.io/providers/hashicorp/template/latest/docs/data-sources/cloudinit_config.html#part for expected schema of each element."
  type        = list(map(string))
}

# istio

variable "install_istio" {
  default     = false
  description = "Whether we are ready to install Istio"
  type        = bool
}

variable "istio_version" {
  default     = "1.20.2"
  description = "Istio version to install"
  type        = string
}

# namespaces
variable "tag_namespace" {
  description = "OCI tag namespace. Used to determine dynamic group memberships to allow pods to access OCI resources"
  type        = map(any)
  default = {
    hub  = "hub"
    dev  = "dev"
    prod = "prod"
    dr   = "dr"
  }
}

variable "object_namespace" {
  description = "Object Storage namespace"
  type        = string
  sensitive   = true
}

# monitoring

variable "enable_monitoring" {
  description = "Whether to enable monitoring"
  type        = bool
  default     = false
}
