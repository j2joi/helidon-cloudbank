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

ADB_KIND = AutonomousDatabase
ADB_RESOURCE_NAME = cloudbank-adb
ADB_COMPARTMENT_PATCH_FILE=patch-adb-create-compartment.yaml
ADB_OCID_PATCH_FILE=adb-bind-ocid.yaml
ADB_KUSTOMIZE_BIND_FILE=kustomization-bind.yaml
ADB_KUSTOMIZE_CREATE_FILE=kustomization-create.yaml
ADB_PATCH_TERMINATE_FILE=patch-adb-instance-delete.yaml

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
ADB_ADMIN_SECRET=admin-password
ADB_WALLET_SECRET_NAME=db-wallet-secret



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


## manifests: build overlays/oke
.PHONY: manifests
manifests: kustomize #controller-gen ## Generate WebhookConfiguration, ClusterRole and CustomResourceDefinition objects.
	@echo "===========> Generating manifests.. future use option"
	cd base 
	$(KUSTOMIZE) build overlays/oke


# OCI_COMPARTMENT_OCID  OCI Compartment OCID where to create it
.PHONY: .adb-create-compartment-patch
.adb-create-compartment-patch:
	@echo "===========> Attempting to replace compartment ocid $(OCI_COMPARTMENT_OCID)"
	@yq -e -i '.[0].value = "$(OCI_COMPARTMENT_OCID)"' $(OVERLAY_PATH)/$(ADB_COMPARTMENT_PATCH_FILE)

## adb/create: Create an Oracle Autonomous Database in OCI via DBOperator
# 			   	OCI_COMPARTMENT_OCID:  OCI Compartment ID to create ADB instance
#				OCI_VAULT: IF Secrets are stored in OCI Vault
#
.PHONY: adb/create
adb/create: kustomize  ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Creating an Oracle Autonomous Database Instance via DBOperator"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_KUSTOMIZE_CREATE_FILE), $(OVERLAY_PATH)/$(KUSTOMIZE_FILE))
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_COMPARTMENT_PATCH_FILE), $(OVERLAY_PATH)/$(ADB_COMPARTMENT_PATCH_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),"$(ADB_COMPARTMENT_PATCH_FILE)",$(ADB_RESOURCE_NAME),$(ADB_KIND))	
	$(MAKE) .adb-create-compartment-patch


# OCI_ADB-OCID  OCI Compartment OCID where to create it
.adb-bind-ocid-patch:
	@echo "- op: replace" > $(OVERLAY_PATH)/$(ADB_OCID_PATCH_FILE)
	@echo "  path: /spec/details/autonomousDatabaseOCID" >> $(OVERLAY_PATH)/$(ADB_OCID_PATCH_FILE)
	@echo "  value: $(OCI_ADB_OCID)" >> $(OVERLAY_PATH)/$(ADB_OCID_PATCH_FILE)


## adb/bind: Bind to an existing Oracle Autonomous Database in OCI via DBOperator
# 			   	OCI_ADB_OCID:  ADB Oracle Cloud Identifier
#				OCI_VAULT: IF Secrets are stored in OCI Vault (boolean)
.PHONY: adb/bind
adb/bind: kustomize .adb-bind-ocid-patch ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Binding to an existing Oracle Autonomous Database via DBOperator"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_KUSTOMIZE_BIND_FILE), $(OVERLAY_PATH)/$(KUSTOMIZE_FILE))
	#@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_OCID_PATCH_FILE), $(OVERLAY_PATH)/$(ADB_OCID_PATCH_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),$(ADB_OCID_PATCH_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))
	
	
## adb/unbind: Unbind to an existing Oracle Autonomous Database in OCI via DBOperator
.PHONY: adb/unbind
adb/unbind: kustomize ## Deployed to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Unbind from an existing Oracle Autonomous Database via DBOperator"
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl delete --ignore-not-found=$(ignore-not-found) -f -

## adb/terminate: Terminate and existing Oracle Autonomous Database in OCI via DBOperator
.PHONY: adb/terminate
adb/terminate: kustomize 
	@echo "===========> Terminate an existing Oracle Autonomous Database via DBOperator"
	@$(call copy-to-overlay,$(TEMPLATE_PATH)/$(ADB_PATCH_TERMINATE_FILE), $(OVERLAY_PATH)/$(ADB_PATCH_TERMINATE_FILE))
	@$(call add-kind-patch,$(OVERLAY_PATH),$(ADB_PATCH_TERMINATE_FILE),$(ADB_RESOURCE_NAME),$(ADB_KIND))
	$(MAKE) deploy
	$(MAKE) undeploy

#Secrets
.PHONY: $(OVERLAY_PATH)/$(OCI_CREDENTIALS)
$(OVERLAY_PATH)/$(OCI_CREDENTIALS): 
	./scripts/set-oci-credentials.sh run -output $(OVERLAY_PATH)/$(OCI_CREDENTIALS) -secret $(OVERLAY_PATH)/$(OCI_PRIV_KEY_PATH_YAML)

## adb/secrets: Set DB credentials and K8s Secret Name inside overlay
.PHONY: adb/secrets
adb/secrets:  
	./scripts/create-adb-secrets.sh run -wallet $(OVERLAY_PATH)/$(ADB_WALLET_PASS_ENV_FILE) -secret $(ADB_ADMIN_SECRET) -admin_path $(OVERLAY_PATH)/$(ADB_ADMIN_CREDENTIAL_PATH) 
	
## adb/wallet: Download ADB wallet
.PHONY: .oci-vault adb/wallet
adb/wallet:   # adb/secrets
	@echo "===========> Setting Oracle Autonomous Database Wallet"	
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add secret $(ADB_WALLET_SECRET_NAME) --from-file=$(ADB_WALLET_SECRET_NAME)=$(ADB_WALLET_PASS_ENV_FILE) --disableNameSuffixHash
	# scripts/download-adb-wallet.sh

## oci/api:  Sets OCI API Private Key as ConfigMap
.PHONY: oci/api
oci/api: $(OVERLAY_PATH)/$(OCI_CREDENTIALS)
	@echo "===========> Authenticating to OCI via API Key"
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit delete configmap $(OCI_CREDS_CONFIGMAP)
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add configmap $(OCI_CREDS_CONFIGMAP) --behavior=replace --from-env-file=$(OCI_CREDENTIALS) --disableNameSuffixHash
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add component ../../components/oci/credentials
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add secret $(OCI_PRIV_KEY_SECRET_NAME) --from-file=privatekey=$(OCI_PRIV_KEY_PATH_YAML) --disableNameSuffixHash

## adb/bind/api:  make DRY_RUN=false adb/bind OCI_ADB_OCID=ocid1.autonomousdatabase.XXXX oci/api adb/wallet adb/deploy
adb/bind/api: adb/bind oci/api adb/secrets adb/wallet deploy

## deploy:  Kustomize build and apply 
deploy: kustomize kubectl
ifeq ($(DRY_RUN), false)
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) | kubectl apply -f -
else
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH)
endif

## undeploy: Undeploy 
.PHONY: undeploy
undeploy: ## Undeploy DB from the K8s cluster specified in ~/.kube/config. Call with ignore-not-found=true to ignore resource not found errors during deletion.
ifeq ($(DRY_RUN), false)
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) | kubectl delete --ignore-not-found=$(ignore-not-found) -f -
else
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH)
endif