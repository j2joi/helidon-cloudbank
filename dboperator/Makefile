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
BUILDAPP = "$(OUTPUT_DIR)/cloud-bank"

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
ADB_PATCH_TERMINATE_FILE=patch-adb-instance-delete.yaml
PATCH_ADB_DBNAME_FILE=patch-adb-dbname.yaml
PATCH_ADB_OCID_FILE=patch-adb-bind-adb-ocid.yaml

TEMPLATE_PATH=templates

OCI_VAULT=false
K8S_SECRETS=true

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
# ##################
#  #############
# Actions
# #############

# TODO
.check-dboperator: kubectl
	@output=$$(kubectl get crd autonomousdatabases.database.oracle.com 2>&1) || (echo "****" && echo "**** ERROR: Cannot continue CRDs not installed ****" && echo "****"; exit 1)
	@output=$$(kubectl get pods -n oracle-database-operator-system -lcontrol-plane=controller-manager |grep -i Running 2>&1) || (echo "****" && echo "**** ERROR: Cannot continue Oracle DB pods not running ****" && echo "****"; exit 1)
	@echo "DB operator is Up and Running"

default: help

.PHONY: all
all: build

## help: Show this help info.
.PHONY: help
help: Makefile
	@printf "\n\033[1mUsage: make <TARGETS> ...\033[0m\n\n\\033[1mTargets:\\033[0m\n\n"
	@sed -n 's/^##//p' $< | awk -F':' '{printf "\033[36m%-28s\033[0m %s\n", $$1, $$2}' | sed -e 's/^/ /'


#  #################### ADB CREATE ################################
.PHONY: .deps-create
.deps-create: 
	@test $${OCI_COMPARTMENT_OCID?Please set OCI_COMPARTMENT_OCID with target Compartment }
	@echo "OPTIONAL VARS: "
	@echo "- OCI_VAULT : secrets to be retrieved from OCI Vault. Default to false."

# OCI_COMPARTMENT_OCID  OCI Compartment OCID where to create it
.PHONY: .adb-create-compartment-patch
.adb-create-compartment-patch:
	@echo "===========> Attempting to replace compartment ocid $(OCI_COMPARTMENT_OCID)"
	@yq -e -i '.[0].value = "$(OCI_COMPARTMENT_OCID)"' $(OVERLAY_PATH)/$(PATCH_ADB_COMPARTMENT_FILE)


# DBNAME to spec/details/dbName Database Name assigned to CDB
.PHONY: $(OVERLAY_PATH)/$(PATCH_ADB_DBNAME_FILE)
$(OVERLAY_PATH)/$(PATCH_ADB_DBNAME_FILE):
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_ADB_DBNAME_FILE), $@)
	@$(call add-kind-patch,$(OVERLAY_PATH),"$(PATCH_ADB_DBNAME_FILE)",$(ADB_RESOURCE_NAME),$(ADB_KIND))	
	

## adb/rename: Patch database spec/details/dbName with DBNAME
.PHONY: adb/rename
adb/rename: kustomize $(OVERLAY_PATH)/$(PATCH_ADB_DBNAME_FILE)  ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Patching spec/details/dbname with $(DBNAME)"
	@yq -e -i '.spec.details.dbName = "$(DBNAME)"' $(OVERLAY_PATH)/$(PATCH_ADB_DBNAME_FILE)
	@echo "===========> Success patching dbName"


# adb/create: Create an Oracle Autonomous Database in OCI via DBOperator
# 			   	OCI_COMPARTMENT_OCID:  OCI Compartment ID to create ADB instance
#				OCI_VAULT: IF Secrets are stored in OCI Vault
#
.PHONY: adb/create
adb/create: kustomize  ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Creating an Oracle Autonomous Database Instance via DBOperator"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_KUSTOMIZE_CREATE_FILE), $(OVERLAY_PATH)/$(KUSTOMIZE_FILE))
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_ADB_COMPARTMENT_FILE), $(OVERLAY_PATH)/$(PATCH_ADB_COMPARTMENT_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),"$(PATCH_ADB_COMPARTMENT_FILE)",$(ADB_RESOURCE_NAME),$(ADB_KIND))	
	$(MAKE) .adb-create-compartment-patch

## adb/create/api: Creates an Autonomous Database via DB Operator
##               : Requires OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX 
adb/create/api: .deps-create adb/create oci/api adb/secrets adb/wallet

## adb/create/principal: Creates an Autonomous Database via DB Operator
##               : Requires OCI_COMPARTMENT_OCID=ocid1.compartment.oc1...XXXX 
adb/create/principal: .deps-create adb/create adb/secrets adb/wallet


#  #################### ADB BIND ################################

$(OVERLAY_PATH)/$(PATCH_ADB_OCID_FILE):
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(PATCH_ADB_OCID_FILE), $@)	

# OCI_ADB-OCID  OCI Compartment OCID where to create it
.adb-bind-ocid-patch: yq $(OVERLAY_PATH)/$(PATCH_ADB_OCID_FILE)
	@echo "===========> Patching /spec/details/autonomousDatabaseOCID $(OCI_ADB_OCID)"
	@yq -e -i '.[0].value = "$(OCI_ADB_OCID)"' $(OVERLAY_PATH)/$(PATCH_ADB_OCID_FILE)
	@echo "===========> Success patching dbName"


## adb/bind: Bind to an existing Oracle Autonomous Database in OCI via DBOperator
# 			   	OCI_ADB_OCID:  ADB Oracle Cloud Identifier
#				OCI_VAULT: IF Secrets are stored in OCI Vault (boolean)
.PHONY: adb/bind
adb/bind: kustomize .adb-bind-ocid-patch ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Binding to an existing Oracle Autonomous Database via DBOperator"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_KUSTOMIZE_BIND_FILE), $(OVERLAY_PATH)/$(KUSTOMIZE_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),$(PATCH_ADB_OCID_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))
	
	
## adb/unbind: Unbind to an existing Oracle Autonomous Database in OCI via DBOperator
.PHONY: adb/unbind
adb/unbind: kustomize ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Unbind from an existing Oracle Autonomous Database via DBOperator"
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl delete --ignore-not-found=$(ignore-not-found) -f -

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

#Secrets
.PHONY: $(OVERLAY_PATH)/$(OCI_CREDENTIALS)
$(OVERLAY_PATH)/$(OCI_CREDENTIALS): 
	./scripts/set-oci-credentials.sh run -output $(OVERLAY_PATH)/$(OCI_CREDENTIALS) -secret $(OVERLAY_PATH)/$(OCI_PRIV_KEY_PATH_YAML)


# adb/secrets: Set DB credentials and K8s Secret Name inside overlay
.PHONY: adb/secrets
adb/secrets:  
	./scripts/create-adb-secrets.sh run -wallet $(OVERLAY_PATH)/$(ADB_WALLET_PASS_ENV_FILE) -secret $(ADB_ADMIN_SECRET) -admin_path $(OVERLAY_PATH)/$(ADB_ADMIN_CREDENTIAL_PATH) 
	

## adb/wallet: Sets ADB wallet password in a secret
.PHONY: .oci-vault adb/wallet
adb/wallet:   # adb/secrets
	@echo "===========> Setting Oracle Autonomous Database Wallet"	
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add secret $(ADB_WALLET_SECRET_NAME) --from-file=$(ADB_WALLET_SECRET_NAME)=$(ADB_WALLET_PASS_ENV_FILE) --disableNameSuffixHash
	

.PHONY: .oci-no-api 
.oci-no-api:
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit remove configmap $(OCI_CREDS_CONFIGMAP) 2> /dev/null || echo "configmap not exist.. continuing"

## oci/api: Sets OCI API Private Key as ConfigMap
.PHONY: oci/api
oci/api: $(OVERLAY_PATH)/$(OCI_CREDENTIALS) .oci-no-api
	@echo "===========> Authenticating to OCI via API Key"
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add configmap $(OCI_CREDS_CONFIGMAP) --behavior=replace --from-env-file=$(OCI_CREDENTIALS) --disableNameSuffixHash
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add component ../../components/oci/credentials
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add secret $(OCI_PRIV_KEY_SECRET_NAME) --from-file=privatekey=$(OCI_PRIV_KEY_PATH_YAML) --disableNameSuffixHash


## adb/bind/api: make DRY_RUN=false OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX 
##             : -> Optional Vars - DBNAME=(new name for database) 	
adb/bind/api: adb/bind oci/api adb/secrets adb/wallet 

## adb/bind/principal: make DRY_RUN=false OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX 
##             : -> Optional Vars - DBNAME=(new name for database) 	
adb/bind/principal: adb/bind adb/secrets adb/wallet .oci-no-api

## deploy: Kustomize build and apply 
# Note: deploy target defined in common.mk 

## undeploy: Undeploy 
# Note: undeploy target defined in common.mk 

## clean: Delete OVERLAY files and directory
# Note: clean target defined in common.mk 

## helm/build: Deploy customer Module
.PHONY: helm/build
helm/build: 
	@echo "===========> Generating helm chart.."
	$(MAKE) DRY_RUN=true helm-build 

.PHONY: helm/release
helm/release: export CHART_VERSION=0.0.1
	
helm/release: helm-package
	@echo "===========> Chart Details updated..."
