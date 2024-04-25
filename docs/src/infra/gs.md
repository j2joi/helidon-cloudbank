# Infrastructure Guide

This project uses [Terraform](https://www.terraform.io/) and the [OKE module for Terraform](https://github.com/oracle-terraform-modules/terraform-oci-oke) to set up the infrastructure. Ensure you have the Terraform CLI installed and accessible in your path.

## Setting up a basic cluster

1. Copy the terraform.tfvars.example to terraform.tfvars

   ```
   cd infra
   cp terraform.tfvars.example terraform.tfvars
   ```
2. Provide values for the following input variables:
   - `api_fingerprint`
   - `api_private_key_path`
   - `home_region`
   - `tenancy_id`
   - `user_id`
   - `compartment_id`
   - `ssh_public_key_path`
   - `ssh_private_key_path`

3. Set your tenancy's home region using `home_region` e.g.

```terraform, editable
home_region = "us-ashburn-1"
```

4. Edit the clusters variable and set the desired region:

```
clusters = {
    hub  = { region = "ashburn", vcn = "10.1.0.0/16", pods = "10.201.0.0/16", services = "10.101.0.0/16", enabled = true, cluster_type = "enhanced" }
    dev  = { region = "ashburn", vcn = "10.2.0.0/16", pods = "10.202.0.0/16", services = "10.102.0.0/16", enabled = true, cluster_type = "enhanced" }
    prod = { region = "sanjose", vcn = "10.3.0.0/16", pods = "10.203.0.0/16", services = "10.103.0.0/16", enabled = false, cluster_type = "enhanced" }
    dr   = { region = "phoenix", vcn = "10.4.0.0/16", pods = "10.204.0.0/16", services = "10.104.0.0/16", enabled = false, cluster_type = "enhanced" }
}
```

5. Ensure the regions are reflected in the providers.tf for the hub, dev, prod and dr providers:

```
provider "oci" {
  fingerprint         = var.api_fingerprint
  private_key_path    = var.api_private_key_path
  region              = local.regions["ashburn"]
  tenancy_ocid        = var.tenancy_id
  user_ocid           = var.user_id
  alias               = "hub"
  ignore_defined_tags = ["Oracle-Tags.CreatedBy", "Oracle-Tags.CreatedOn"]
}
```

6. Create the cluster by running Terraform:

```bash
terraform init
terraform plan
terraform apply
```