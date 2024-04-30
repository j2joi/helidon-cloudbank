# Copyright (c) 2024, Oracle and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

#
# Include Makefile containing
# secrets and configmaps
# 
include ../setup/common.mk
include scripts/db_common.mk


DIRS=$(shell ls)

.DEFAULT_GOAL := help

# BUILDFILE = ""
BUILDAPP = "$(OUTPUT_DIR)/cloudbank"

# ###########
# KUSTOMIZE DEFINITIONS# 
# #####

#See https://kubectl.docs.kubernetes.io/faq/kustomize
# KOPTIONS := --load-restrictor LoadRestrictionsNone
DBNAME= cloudbank
ADB_KIND = AutonomousDatabase
ADB_RESOURCE_NAME = cloudbank-adb
PATCH_ADB_COMPARTMENT_FILE=patch-adb-create-compartment.yaml
ADB_KUSTOMIZE_BIND_FILE=kustomization-bind.yaml
ADB_KUSTOMIZE_CREATE_FILE=kustomization-create.yaml
ADB_KUSTOMIZE_HELM_FILE=kustomization-helm.yaml
ADB_PATCH_TERMINATE_FILE=patch-adb-instance-delete.yaml
PATCH_ADB_DBNAME_FILE=patch-adb-dbname.yaml
PATCH_ADB_OCID_FILE=patch-adb-bind-adb-ocid.yaml
PATCH_ADB_WALLET_OCI_VAULT_FILE=adb-wallet-pass-vault.yaml
PATCH_ADB_ADMIN_PASS_OCI_VAULT_FILE=adb-admin-pass-vault.yaml
TEMPLATE_PATH=templates

OCI_VAULT ?= false
K8S_SECRETS ?= true

# Secrets 
OCI_CREDENTIALS=oci-cred-config.env
OCI_CREDS_CONFIGMAP=oci-cred
OCI_PRIV_KEY_PATH_YAML=oci-privatekey.yaml
OCI_PRIV_KEY_SECRET_NAME=oci-privatekey
ADB_WALLET_PASS_ENV_FILE=wallet.env
ADB_ADMIN_CREDENTIAL_PATH=db-admin.env
ADB_ADMIN_SECRET=cloudbankdb-admin-password
ADB_WALLET_SECRET_NAME=cloudbankdb-wallet-secret

KOPTIONS=--load-restrictor LoadRestrictionsNone

APP ?= dboperator


default: help

.PHONY: all
all: build

## help: Show this help info.
.PHONY: help
help: Makefile
	@printf "\n\033[1mUsage: make <TARGETS> ...\033[0m\n\n\\033[1mTargets:\\033[0m\n\n"
	@sed -n 's/^##//p' $< | awk -F':' '{printf "\033[36m%-28s\033[0m %s\n", $$1, $$2}' | sed -e 's/^/ /'


#  #################### ADB COMMON ################################

# ### ADB Admin Pass Vault ###########
$(OVERLAY_PATH)/$(PATCH_ADB_ADMIN_PASS_OCI_VAULT_FILE):
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_DIR)/$(PATCH_ADB_ADMIN_PASS_OCI_VAULT_FILE), $@)

# spec:
#   details:    
#     adminPassword:
#       ociSecret:
#         ocid: ocid1.vaultsecret...
# ADMIN_PASS_OCI_SECRET_OCID   OCI Secret OCID with Admin password contents.
.adb-admin-vault-ocid: $(OVERLAY_PATH)/$(PATCH_ADB_ADMIN_PASS_OCI_VAULT_FILE)
	@echo "===========> Patching .spec.details.adminPassword.ociSecret.ocid $(ADMIN_PASS_OCI_SECRET_OCID)"	 
	@yq -e -i   '.spec.details.adminPassword.ociSecret.ocid = "$(ADMIN_PASS_OCI_SECRET_OCID)"' $<
	@echo "===========> Success patching adminPassword ociSecret"	

.PHONY: adb/admin/vault
adb/admin/vault: .adb-admin-vault-ocid
	@echo "===========> Setting Oracle Autonomous Database Admin Pass from OCI Vault"	
	@$(call add-kind-patch,$(OVERLAY_PATH),$(PATCH_ADB_ADMIN_PASS_OCI_VAULT_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))

# #### End: Admin Pass Vault ###########


## adb/terminate: Terminate and existing Oracle Autonomous Database in OCI via DBOperator
.PHONY: adb/terminate
adb/terminate: yq kustomize 
	@echo "===========> Terminate an existing Oracle Autonomous Database via DBOperator"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_PATCH_TERMINATE_FILE), $(OVERLAY_PATH)/$(ADB_PATCH_TERMINATE_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),$(ADB_PATCH_TERMINATE_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))
	$(MAKE) deploy
	@echo "===========> HardLink set to true. Next removing Autonomous resource"
	$(KUSTOMIZE) build $(OVERLAY_PATH) | yq 'select(.kind == "AutonomousDatabase")' | kubectl delete -f -
	@echo "===========> AutonomousDatabase Kubernetes resource removed."
	@printf "\n\033[1mNote : Must manually run make undeploy to remove all other k8s resources...\033\n\n"
	#$(MAKE) undeploy


# adb/secrets: Set DB credentials and K8s Secret Name inside overlay
.PHONY: adb/secrets
adb/secrets:  
	./scripts/create-adb-secrets.sh run -wallet $(OVERLAY_PATH)/$(ADB_WALLET_PASS_ENV_FILE) -secret $(ADB_ADMIN_SECRET) -admin_path $(OVERLAY_PATH)/$(ADB_ADMIN_CREDENTIAL_PATH) 
	

## adb/wallet: Sets ADB wallet password in a secret
.PHONY: overlay-home adb/wallet
adb/wallet:   
	@echo "===========> Setting Oracle Autonomous Database Wallet"	
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add secret $(ADB_WALLET_SECRET_NAME) --from-file=$(ADB_WALLET_SECRET_NAME)=$(ADB_WALLET_PASS_ENV_FILE) --disableNameSuffixHash



# #### ADB Wallet Vault ###########
$(OVERLAY_PATH)/$(PATCH_ADB_WALLET_OCI_VAULT_FILE):
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_DIR)/$(PATCH_ADB_WALLET_OCI_VAULT_FILE), $@)

# WALLET_OCI_SECRET_OCID   OCI Secret OCID with wallet password contents.
.adb-wallet-vault-ocid: $(OVERLAY_PATH)/$(PATCH_ADB_WALLET_OCI_VAULT_FILE)
	@echo "===========> Patching .spec.details.wallet.password.ociSecret.ocid $(WALLET_OCI_SECRET_OCID)"	 
	@yq -e -i   '.spec.details.wallet.password.ociSecret.ocid = "$(WALLET_OCI_SECRET_OCID)"' $<
	@echo "===========> Success patching ociSecret"	

.PHONY: adb/wallet/vault
adb/wallet/vault: .adb-wallet-vault-ocid
	@echo "===========> Setting Oracle Autonomous Database Wallet Password to OCI Vault Secret"	
	@$(call add-kind-patch,$(OVERLAY_PATH),$(PATCH_ADB_WALLET_OCI_VAULT_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))

# #### End:  ADB Wallet Vault ###########
# ####       OCI API Key ConfigMap ###########
.PHONY: .oci-no-api 
.oci-no-api:
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit remove configmap $(OCI_CREDS_CONFIGMAP) 2> /dev/null || echo "configmap not exist.. continuing"

# Creates OCI Secret env file in Overlay and use it as literal to create a K8s Secrets with OCI API Key (tenancy, user,fingerprint, region,)
.PHONY: $(OVERLAY_PATH)/$(OCI_CREDENTIALS)
$(OVERLAY_PATH)/$(OCI_CREDENTIALS): 
	./scripts/set-oci-credentials.sh run -output $(OVERLAY_PATH)/$(OCI_CREDENTIALS) -secret $(OVERLAY_PATH)/$(OCI_PRIV_KEY_PATH_YAML)

## oci/api: Sets OCI API Private Key as ConfigMap
.PHONY: oci/api
oci/api: $(OVERLAY_PATH)/$(OCI_CREDENTIALS) .oci-no-api
	@echo "===========> Authenticating to OCI via API Key"
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add configmap $(OCI_CREDS_CONFIGMAP) --behavior=create --from-env-file=$(OCI_CREDENTIALS) --disableNameSuffixHash
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add component ../../components/oci/credentials
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add secret $(OCI_PRIV_KEY_SECRET_NAME) --from-file=privatekey=$(OCI_PRIV_KEY_PATH_YAML) --disableNameSuffixHash
# #### End:  OCI API Key ConfigMap ###########

#  #################### ######## ################################
#  #################### ADB CREATE ################################
.PHONY: .deps-create
.deps-create: 
	@test $${OCI_COMPARTMENT_OCID?Please set OCI_COMPARTMENT_OCID with target Compartment }	

# # OCI_COMPARTMENT_OCID  OCI Compartment OCID where to create it
# .PHONY: .adb-create-compartment-patch
# .adb-create-compartment-patch:

# DBNAME to spec/details/dbName Database Name assigned to CDB
.PHONY: $(OVERLAY_PATH)/$(PATCH_ADB_DBNAME_FILE)
$(OVERLAY_PATH)/$(PATCH_ADB_DBNAME_FILE):
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_ADB_DBNAME_FILE), $@)
	@$(call add-kind-patch,$(OVERLAY_PATH),"$(PATCH_ADB_DBNAME_FILE)",$(ADB_RESOURCE_NAME),$(ADB_KIND))	
	

## adb/rename: Patch database spec/details/dbName with DBNAME
.PHONY: adb/rename
adb/rename: $(OVERLAY_PATH)/$(PATCH_ADB_DBNAME_FILE)  ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Patching spec/details/dbname with $(DBNAME)"
	@yq -e -i   '.spec.details.dbName = "$(DBNAME)"' $<
	@echo "===========> Success patching dbName"



.PHONY: adb/create
adb/create: kustomize yq ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Creating an Oracle Autonomous Database Instance via DBOperator"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_KUSTOMIZE_CREATE_FILE), $(OVERLAY_PATH)/$(KUSTOMIZE_FILE))
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_ADB_COMPARTMENT_FILE), $(OVERLAY_PATH)/$(PATCH_ADB_COMPARTMENT_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),"$(PATCH_ADB_COMPARTMENT_FILE)",$(ADB_RESOURCE_NAME),$(ADB_KIND))	
	@echo "===========> Attempting to replace compartment ocid $(OCI_COMPARTMENT_OCID) in $(OVERLAY_PATH)/$(PATCH_ADB_COMPARTMENT_FILE)"
	@yq -e -i   '.[0].value = "$(OCI_COMPARTMENT_OCID)"' $(OVERLAY_PATH)/$(PATCH_ADB_COMPARTMENT_FILE)


## adb/create/secrets/api: Creates an Autonomous Database via DB Operator
##               : Requires OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX 
adb/create/secrets/api: .deps-create adb/create oci/api adb/secrets adb/wallet |overlay-home

## adb/create/secrets: Creates an Autonomous Database via DB Operator
##               : Requires OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX 
adb/create/secrets: .deps-create adb/create adb/secrets adb/wallet |overlay-home

## adb/create/vault:	Creates an Autonomous Database via DB Operator (Instance Principal)
##               : Requires  
##               : OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX  
##               : WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
##               : ADMIN_PASS_OCI_SECRET_OCID=ocid1.vaultsecret.ZZZZ
##               : OCI_VAULT=true
adb/create/vault: .deps-create adb/create adb/wallet/vault adb/admin/vault |overlay-home


## adb/create/vault/api:	Creates an Autonomous Database via DB Operator (OCI API)
##               : Requires  
##               : OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX  
##               : WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
##               : ADMIN_PASS_OCI_SECRET_OCID=ocid1.vaultsecret.ZZZZ
##               : OCI_VAULT=true
adb/create/vault/api: .deps-create adb/create/vault oci/api | overlay-home

#  ##############################################################
#  #################### ADB BIND ################################

$(OVERLAY_PATH)/$(PATCH_ADB_OCID_FILE):
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_ADB_OCID_FILE), $@)

# OCI_ADB-OCID  OCI Compartment OCID where to create it
.adb-bind-ocid-patch: $(OVERLAY_PATH)/$(PATCH_ADB_OCID_FILE)
	@echo "===========> Patching /spec/details/autonomousDatabaseOCID $(OCI_ADB_OCID)"
	@yq -e -i '.[0].value = "$(OCI_ADB_OCID)"' $<
	@echo "===========> Success patching dbName"


## adb/bind: Bind to an existing Oracle Autonomous Database in OCI via DBOperator
# 			   	OCI_ADB_OCID:  ADB Oracle Cloud Identifier
#				OCI_VAULT: IF Secrets are stored in OCI Vault (boolean)
.PHONY: adb/bind
adb/bind: kustomize .adb-bind-ocid-patch ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Binding to an existing Oracle Autonomous Database via DBOperator $(OVERLAY_PATH)"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_KUSTOMIZE_BIND_FILE), $(OVERLAY_PATH)/$(KUSTOMIZE_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),$(PATCH_ADB_OCID_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))
	
	
## adb/unbind: Unbind to an existing Oracle Autonomous Database in OCI via DBOperator
.PHONY: adb/unbind
adb/unbind: kustomize ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Unbind from an existing Oracle Autonomous Database via DBOperator"
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl delete --ignore-not-found=$(ignore-not-found) -f -

## adb/bind/secrets: make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX 
##             : -> Optional Vars - DBNAME=(new name for database) 	
adb/bind/secrets: adb/bind adb/secrets adb/wallet .oci-no-api |overlay-home

## adb/bind/api: make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX 
##             : -> Optional Vars - DBNAME=(new name for database) 	
adb/bind/secrets/api: adb/bind/secrets oci/api |overlay-home

.PHONY: adb/bind/vault adb/bind/vault/api
## adb/bind/vault: make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
##             : -> Optional Vars - DBNAME=(new name for database) 	
adb/bind/vault: adb/bind adb/wallet/vault adb/admin/vault |overlay-home

## adb/bind/vault/api: make OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX WALLET_OCI_SECRET_OCID=ocid1.vaultsecret.oc1.YYYY
##             : -> Optional Vars - DBNAME=(new name for database) 	
adb/bind/vault/api: adb/bind/vault oci/api |overlay-home 





## deploy: Kustomize build and apply 
# Note: deploy target defined in common.mk 

## undeploy: Undeploy 
# Note: undeploy target defined in common.mk 

## clean: Delete OVERLAY files and directory
# Note: clean target defined in common.mk 

.PHONY: $(OVERLAY_K8S_SECRETS_PATH) $(OVERLAY_OCI_VAULT_PATH)
$(OVERLAY_K8S_SECRETS_PATH): overlay-home
	@mkdir -p $@/output

$(OVERLAY_OCI_VAULT_PATH): overlay-home
	@mkdir -p $@/output


## helm/build: Build kustomize helm chart
.PHONY: helm/build
helm/build: | overlay-home
	@echo "===========> Generate Helm chart .."
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_KUSTOMIZE_HELM_FILE), $(OVERLAY_PATH)/$(KUSTOMIZE_FILE))
	# @$(call add-kind-patch,$(OVERLAY_PATH),$(PATCH_ADB_OCID_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))
		
# helm/install: Install helm chart
# .PHONY: helm/install
# helm/install:
# 	@echo "===========> Installing Helm chart .."
# 	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) --enable-helm

.PHONY: helm-package
helm/package: CHART_VERSION=0.0.1	
helm/package: | helm
	$(HELM) package --version $(CHART_VERSION) components/autonomous/chart 
	mkdir -p charts && mv helm-oci-autonomous-database-*.tgz charts
	$(HELM) repo index --url https://charts.helidon.io/charts charts
	mv charts/index.yaml components/autonomous/chart/index.yaml


helm/release: helm-package
	@echo "===========> Chart Details updated..."
