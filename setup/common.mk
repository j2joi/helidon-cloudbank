# Copyright (c) 2024, Oracle and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

#####

K8S_KIND = Deployment
K8S_RESOURCE_NAME = account
ADB_RESOURCE_NAME = cloudbank-adb
OVERLAY_K8S_SECRETS_DIR = k8s
OVERLAY_OCI_VAULT_DIR = oci-vault
OVERLAY_DIR ?= overlays/$(OVERLAY_K8S_SECRETS_DIR)
OVERLAY_K8S_SECRETS_PATH =$(OVERLAY_DIR)/$(OVERLAY_K8S_SECRETS_DIR)
OVERLAY_OCI_VAULT_PATH =$(OVERLAY_DIR)/$(OVERLAY_OCI_VAULT_DIR)
PATCH_DIR= patches
OVERLAY_PATH ?= $(OVERLAY_DIR)
K8S_DB_CONN_CONFIGMAP=cloudbank-atp
DB_CONN_ENV_FILE=db_credentials.env
KUSTOMIZE_FILE=kustomization.yaml
KUSTOMIZE_DB_VOLUME_MOUNT_PATCH_FILE=mount_patch.yaml
ORACLE_JDBC_CLASSNAME=oracle.jdbc.pool.OracleDataSource
K8S_DB_WALLET_SECRET=cloudbank-db-wallet



# ================
# TODO replace with another strategy to get OS and ARCH
GOOS ?= $(shell go env GOOS)
GOARCH ?= $(shell go env GOARCH)


DRY_RUN ?= false # True,  will not create resources in the Kubernetes cluster



# ==============================================================================
# define the default goal
#
# include the common makefile
COMMON_SELF_DIR := $(dir $(lastword $(MAKEFILE_LIST)))

ROOT_PACKAGE=github.com/helidon-io/helidon-cloudbank
SHELL := /bin/bash
# ROOT_DIR: root directory of the code base
ifeq ($(origin ROOT_DIR),undefined)
ROOT_DIR := $(abspath $(shell cd $(COMMON_SELF_DIR)/. && pwd -P))
endif
# OUTPUT_DIR: The directory where the build output is stored.
ifeq ($(origin OUTPUT_DIR),undefined)
OUTPUT_DIR := $(ROOT_DIR)/target
$(shell mkdir -p $(OUTPUT_DIR))
endif

# Tool Versions
KUSTOMIZE_VERSION ?= v5.3.0
# Location to install dependencies to
LOCALBIN ?= $(ROOT_DIR)/../bin
$(LOCALBIN):
	mkdir -p $(LOCALBIN)

# Tool Binaries
KUSTOMIZE ?= $(LOCALBIN)/kustomize
CONTAINER_RT ?= /usr/bin/docker
DIRS=$(shell ls)


###########
# utility to print var value
print-%: ; @echo $* = $($*)

# utility to print all variables
printvars:
	@$(foreach V,$(sort $(.VARIABLES)),            \
	$(if $(filter-out environ% default automatic,  \
	$(origin $V)),$(info $V=$($V) ($(value $V)))))

###Define
define add-kind-patch
	@cd $(1) || exit 1 && \
		$(KUSTOMIZE) edit add patch --path $(2) --name $(3) --kind $(4) &> /dev/null
endef

define copy-to-overlay
	@cp $(1) $(2) || exit 1	
endef

ifndef ignore-not-found
  ignore-not-found = false
endif


# Targets
.DEFAULT_GOAL := help

deps:
	@which ${CONTAINER_RT} 

# manifests: build overlays/oke
.PHONY: manifests
manifests: kustomize #controller-gen ## Generate WebhookConfiguration, ClusterRole and CustomResourceDefinition objects.
	@echo "===========> Generating manifests.. future use option"
	


## repo/login: Auto login to a Container Repository.
repo/login: .check-env-vars
	@echo "logging into Container Repository" 
	@echo $(REG_PASS) | ${CONTAINER_RT} login --password-stdin -u $(REG_USER) $(REGISTRY_REPO)

.PHONY: overlay-home
overlay-home:
	@mkdir -p $(OVERLAY_PATH)

.init_kustomize: overlay-home
	@echo "Creating Overlay $(OVERLAY_PATH)"
ifeq (,$(wildcard $(OVERLAY_PATH)/$(KUSTOMIZE_FILE)))
	@cd $(OVERLAY_PATH) || exit 1 && $(KUSTOMIZE) create && $(KUSTOMIZE) edit add base ../../base
endif
	
# HELPERS
.check-env-vars:
	@test $${REG_USER?Please set env var REG_USER with the container repository username }
	@test $${REG_PASS?Please set env var REG_PASS with the container repository password }
	@test $${REGISTRY_REPO?Please set env var REGISTRY_REPO to container repo name}
	@test $${NAMESPACE?Please set env var NAMESPACE to Ocir container registry namespace}
		

KUSTOMIZE_INSTALL_SCRIPT ?= "https://raw.githubusercontent.com/kubernetes-sigs/kustomize/master/hack/install_kustomize.sh"
.PHONY: kustomize
kustomize: $(KUSTOMIZE)
$(KUSTOMIZE): $(LOCALBIN)
	@echo "Value of $(KUSTOMIZE)"
	@if test -x $(LOCALBIN)/kustomize && ! $(LOCALBIN)/kustomize version | grep -q $(KUSTOMIZE_VERSION); then \
		echo "$(LOCALBIN)/kustomize version differs from $(KUSTOMIZE_VERSION). Removing it before installing."; \
		rm -rf $(LOCALBIN)/kustomize; \
	fi
	test -s $(LOCALBIN)/kustomize || { curl -Ss $(KUSTOMIZE_INSTALL_SCRIPT) | bash -s -- $(subst v,,$(KUSTOMIZE_VERSION)) $(LOCALBIN); }

.PHONY: envdebug
envdebug:  
	@echo "===========> ENV VARS"
	@echo "GH: ${GIT_HASH}"
	@echo "V: ${VERSION}"
	@echo "IMG: ${IMG}"
	@echo "TAG: ${TAG}"
	@echo "R_D: ${ROOT_DIR}"
	@echo "O_D: ${OUTPUT_DIR} $(origin OUTPUT_DIR)"
	@echo "D: ${DIRS} "
	@echo "COMMON_SELF_DIR: ${COMMON_SELF_DIR}"
	@echo "localbin: ${LOCALBIN}"

# YAML editing
yq:
ifeq (, $(shell command -v yq 2> /dev/null))
	@GO111MODULE=on go install github.com/mikefarah/yq/v3
YQ=$(GOBIN)/yq
else
YQ=$(shell command -v yq 2> /dev/null)
endif


kubectl:
ifeq (, $(shell command -v kubectl 2> /dev/null))
	$(error "No kubectl found in PATH. Please install and re-run")
endif

.PHONY: clean
clean: 
	@rm $(OVERLAY_PATH)/*.* 2> /dev/null || echo "no files in OVERLAY"
	@rm $(OVERLAY_PATH)/chart/*.* 2> /dev/null || echo "no files in CHART"
	@rm $(OVERLAY_PATH)/output/*.* 2> /dev/null || echo "no files in Output"
	@rmdir $(OVERLAY_PATH)/output 2> /dev/null || echo "no output dir"
	@rmdir $(OVERLAY_PATH)/chart 2> /dev/null || rmdir $(OVERLAY_PATH)
	@echo "===========>  $(OVERLAY_PATH) contents deleted."

deploy: kustomize kubectl
ifeq ($(DRY_RUN), false)
	@echo "===========>  $(OVERLAY_PATH) resources will be created in K8s cluster specified in ~/.kube/config"
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) | kubectl apply -f -
else
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) 
endif

.PHONY: undeploy
undeploy: ## Undeploy DB from the K8s cluster specified in ~/.kube/config. Call with ignore-not-found=true to ignore resource not found errors during deletion.
ifeq ($(DRY_RUN), false)
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) | kubectl delete --ignore-not-found=$(ignore-not-found) -f -
else
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH)
endif

HELM_VERSION ?= v3.14.4
.PHONY: helm
$(HELM): $(LOCALBIN) ## Download helm locally if necessary.
ifeq (, $(shell command -v helm 2> /dev/null))
curl -L https://get.helm.sh/helm-$(HELM_VERSION)-$(OS)-$(ARCH).tar.gz | tar xz; \
mv $(OS)-$(ARCH)/helm $(OUTPUT_DIR)/helm-$(OS)-$(ARCH); \
chmod +x $(OUTPUT_DIR)/helm-$(OS)-$(ARCH); \
rm -rf ./$(OS)-$(ARCH)/; \
HELM=$(OUTPUT_DIR)/helm-$(OS)-$(ARCH)
else
	echo "validating helm"
HELM=$(shell command -v helm 2> /dev/null)
endif	


HELMIFY ?= $(LOCALBIN)/helmify


.PHONY: helmify
helmify: export DRY_RUN=true
helmify: $(HELMIFY) ## Download helmify locally if necessary.
$(HELMIFY): $(LOCALBIN)
	test -s $(LOCALBIN)/helmify || GOBIN=$(LOCALBIN) go install github.com/arttor/helmify/cmd/helmify@latest
   
.PHONY: helm-build
helm-build: helm helmify manifests kustomize
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) | $(HELMIFY) charts/$(APP)

.PHONY: helm-package
helm-package: helm manifests
	$(HELM) package --version $(CHART_VERSION) charts/$(APP)/
	mkdir -p charts/releases && mv helidon-cloudbank-$(APP)-*.tgz charts/releases
	$(HELM) repo index --url https://cloudbank.helidon.io/charts/cloudbank/$(APP) charts/$(APP)/
	mv charts/$(APP)/index.yaml index.yaml

