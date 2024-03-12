# REGISTRY_ENV_PATH ?=$(shell pwd)
# dpl ?= $(REGISTRY_ENV_PATH)/deploy.env
# include $(dpl)

# Tool Versions
KUSTOMIZE_VERSION ?= v3.8.7

# Tool Binaries
KUSTOMIZE ?= $(LOCALBIN)/kustomize

# ==============================================================================
# define the default goal
#
ROOT_PACKAGE=github.com/helidon-io/helidon-cloudbank
SHELL := /bin/bash# ROOT_DIR: root directory of the code base
ifeq ($(origin ROOT_DIR),undefined)
ROOT_DIR := $(abspath $(shell cd $(COMMON_SELF_DIR)/. && pwd -P))
endif
# OUTPUT_DIR: The directory where the build output is stored.
ifeq ($(origin OUTPUT_DIR),undefined)
OUTPUT_DIR := $(ROOT_DIR)/bin
$(shell mkdir -p $(OUTPUT_DIR))
endif

ifeq ($(origin VERSION), undefined)
VERSION := $(shell git describe --abbrev=0 --dirty --always --tags | sed 's/-/./g')
endif

DIRS=$(shell ls)

.DEFAULT_GOAL := help

# include the common makefile
COMMON_SELF_DIR := $(dir $(lastword $(MAKEFILE_LIST)))

#TODO Update Image with Vars. 
TAG ?= "v0.0.1"
NS ?= helidon
IMG_NAME ?= account
IMG ?= ${REGISTRY_REPO}/$(NAMESPACE)/cloudbank/account:$(TAG)



# BUILDFILE = ""
BUILDAPP = "$(OUTPUT_DIR)/cloud-bank"

deps:
	@which docker 

default: help

.PHONY: all
all: build

## help: Show this help info.
.PHONY: help
help: Makefile
	@printf "\n\033[1mUsage: make <TARGETS> ...\033[0m\n\n\\033[1mTargets:\\033[0m\n\n"
	@sed -n 's/^##//p' $< | awk -F':' '{printf "\033[36m%-28s\033[0m %s\n", $$1, $$2}' | sed -e 's/^/ /'

#@ Deployment

ifndef ignore-not-found
  ignore-not-found = false
endif

.PHONY: manifests
manifests: #controller-gen ## Generate WebhookConfiguration, ClusterRole and CustomResourceDefinition objects.
	@echo "===========> Generating manifests.. future use option"

## build/package: build Jar File
.PHONY: build/jar 
build/jar: 
	@echo "===========> Building Jar file"
	mvn package -Dmaven.test.skip -Declipselink.weave.skip -Declipselink.weave.skip -DskipOpenApiGenerate
	java -jar target/account.jar
	

## build/docker: build container image
.PHONY: build/docker
build/docker: deps
	@echo "===========> Building docker image"
    #mvn -Pnative-image install -DskipTests
	docker buildx build --build-arg=VERSION="$$(git describe --always)" --build-arg=COMMIT="$$(git rev-parse --short HEAD)" --build-arg DATE="$$(date +%FT%TZ)" --platform="linux/amd64" -t ${IMG} -f Dockerfile . 

## build: build container image and pushes to container repository
.PHONY: build
build: deps repo/login
	@echo "===========> Building docker image"
    #mvn -Pnative-image install -DskipTests
	docker buildx build --build-arg=VERSION="$$(git describe --always)" --build-arg=COMMIT="$$(git rev-parse --short HEAD)" --build-arg DATE="$$(date +%FT%TZ)" --platform="linux/amd64" -t ${IMG} -f Dockerfile . 

## push/ocir: build container image
.PHONY: push/ocir
push/ocir: deps repo/login
	docker push ${IMG}


## deploy: Deploy lra-coordinator
.PHONY: deploy
deploy: manifests kustomize ## Deploy controller to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Deploying TMM with Image=${IMG}"
	cd base && $(KUSTOMIZE) edit set image lra-coordinator=${IMG}
	$(KUSTOMIZE) build overlays/oke | kubectl apply -f -

## undeploy: Undeploy lra-coordinator
.PHONY: undeploy
undeploy: ## Undeploy controller from the K8s cluster specified in ~/.kube/config. Call with ignore-not-found=true to ignore resource not found errors during deletion.
	$(KUSTOMIZE) build overlays/oke | kubectl delete --ignore-not-found=$(ignore-not-found) -f -


# .PHONY: helm-build
# helm-build: helm helmify manifests kustomize
# 	cd config/manager && $(KUSTOMIZE) edit set image controller=$(IMG) && cd ../../
# 	$(KUSTOMIZE) build config/default | $(HELMIFY) 

# helm-package: generate manifests
# 	$(HELM) package --version $(CHART_VERSION) chart/otmm/
# 	mkdir -p charts && mv cloud-bank-lra-coordinator-*.tgz charts
# 	$(HELM) repo index --url https://charts.helidon.io/charts charts
# 	mv charts/lra-coordinator/index.yaml index.yaml


# HELPERS
.check-env-vars:
	@test $${REG_USER?Please set env var REG_USER with the container repository username }
	@test $${REG_PASS?Please set env var REG_PASS with the container repository password }
	@test $${REGISTRY_REPO?Please set env var REGISTRY_REPO to docker repo name}
	@test $${NAMESPACE?Please set env var NAMESPACE to Ocir container registry namespace}


## repo/login: Auto login to a Container Repository.
repo/login: .check-env-vars
	@(test -e $(OCIR_CRED_PATH) \
					&& echo "logging into docker" \
					&& tail -n 1 $(OCIR_CRED_PATH) \
					| $(DOCKER) login --password-stdin -u $(shell head -n 1 $(OCIR_CRED_PATH)) $(DOCKER_REPO)) \
                || true		

KUSTOMIZE_INSTALL_SCRIPT ?= "https://raw.githubusercontent.com/kubernetes-sigs/kustomize/master/hack/install_kustomize.sh"
.PHONY: kustomize
kustomize: $(KUSTOMIZE) ## Download kustomize locally if necessary. If wrong version is installed, it will be removed before downloading.
$(KUSTOMIZE): $(LOCALBIN)
	@if test -x $(LOCALBIN)/kustomize && ! $(LOCALBIN)/kustomize version | grep -q $(KUSTOMIZE_VERSION); then \
		echo "$(LOCALBIN)/kustomize version is not expected $(KUSTOMIZE_VERSION). Removing it before installing."; \
		rm -rf $(LOCALBIN)/kustomize; \
	fi
	test -s $(LOCALBIN)/kustomize || { curl -Ss $(KUSTOMIZE_INSTALL_SCRIPT) | bash -s -- $(subst v,,$(KUSTOMIZE_VERSION)) $(LOCALBIN); }

# Location to install dependencies to
LOCALBIN ?= $(shell pwd)/../../bin
$(LOCALBIN):
	mkdir -p $(LOCALBIN)


