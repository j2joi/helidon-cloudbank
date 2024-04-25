# Copyright (c) 2024 Oracle Corporation and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl

variable "compartment_id" { type = string }
variable "clusters" { type = map(any) }
variable "cluster_ids" { type = map(string) }
variable "buckets" { type = map(string) }
variable "bastion_ip" {type = string}
variable "operator_ip" {type = string}
variable "ssh_private_key_path" { type = string}
variable "regions" { type = map(string)}
variable "dynamic_groups" { type = map(string)}
