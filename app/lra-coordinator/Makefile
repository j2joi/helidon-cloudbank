# Copyright (c) 2024, Oracle and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/


ifeq ($(origin VERSION), undefined)
VERSION := $(shell git describe --abbrev=0 --dirty --always --tags | sed 's/-/./g')
endif

GIT_HASH ?= $(shell git log --format="%h" -n 1)

NS ?= cloudbank
IMG_NAME ?= lra-coordinator
BUILDFILE = "Dockerfile"
CONTAINER_IMG := $(or $(IMG),${NS}/${IMG_NAME})
REMOTE_IMG := $(or $(OCIR_IMG),${REGISTRY_REPO}/${NAMESPACE}/${CONTAINER_IMG})
IMG_TAG := $(or $(TAG),${GIT_HASH})


#Common Makefiles
include ../../setup/common.mk


default: help

.PHONY: all
all: build

## help: Show this help info.
.PHONY: help
help: Makefile
	@printf "\n\033[1mUsage: make <TARGETS> ...\033[0m\n\n\\033[1mTargets:\\033[0m\n\n"
	@sed -n 's/^##//p' $< | awk -F':' '{printf "\033[36m%-28s\033[0m %s\n", $$1, $$2}' | sed -e 's/^/ /'


.PHONY: manifests
manifests: #module-gen ## Generate WebhookConfiguration, ClusterRole and CustomResourceDefinition objects.
	@echo "===========> Generating manifests.. future use option"
	

## container/build: build container image
.PHONY: container/build
container/build: deps 
	@echo "===========> Building container image"    
	${CONTAINER_RT} buildx build --build-arg=VERSION="$$(git describe --always)" --build-arg=COMMIT="$$(git rev-parse --short HEAD)" --build-arg DATE="$$(date +%FT%TZ)" --platform="linux/amd64" -t ${CONTAINER_IMG}:${IMG_TAG} -f ${BUILDFILE} . 


## container/tag: Tag container image $> make container/push TAG=make
.PHONY: container/tag
container/tag: deps repo/login
	@echo "===========> Tagging container image"
	${CONTAINER_RT} tag ${CONTAINER_IMG}:${IMG_TAG} ${REMOTE_IMG}:${IMG_TAG}
	${CONTAINER_RT} tag ${CONTAINER_IMG}:${IMG_TAG} ${CONTAINER_IMG}:latest
	${CONTAINER_RT} tag ${CONTAINER_IMG}:${IMG_TAG} ${REMOTE_IMG}:latest
	

## container/push: build container image 
.PHONY: container/push
container/push: deps repo/login
	@echo "===========> Pushing container image to ${REGISTRY_REPO}"
	${CONTAINER_RT} push ${REMOTE_IMG}:${IMG_TAG}
	${CONTAINER_RT} push ${REMOTE_IMG}:latest
	
## container/release: build, tag, and push image to REGISTRY.
.PHONY: container/release
container/release: | container/build container/tag container/push
	@echo "===========> Built, Tagged and pushed container image to ${REGISTRY_REPO}"

## debug/image : Patch container with imagePullPolicy: Always
debug/image: manifests kustomize .init_kustomize
	$(MAKE) TAG=debug container/release
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit set image lra-coordinator=${REMOTE_IMG}:debug
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add patch --path ../../base/patch-image-pull-always.yaml --name lra-coordinator --kind Deployment
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl apply -f -


## deploy:  Kustomize build and apply 
deploy: kustomize kubectl
ifeq ($(DRY_RUN), false)
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) | kubectl apply -f -
else
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH)
endif

## undeploy: Undeploy lra-coordinator Module
.PHONY: undeploy
undeploy: ## Undeploy module from the K8s cluster specified in ~/.kube/config. Call with ignore-not-found=true to ignore resource not found errors during deletion.
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl delete --ignore-not-found=$(ignore-not-found) -f -


## lra-coordinator/release: Deploy lra-coordinator Module
.PHONY: lra-coordinator/release
lra-coordinator/release: manifests kustomize .init_kustomize ## Deploy module to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Deploying CloudBank lra-coordinator Module with Container Image=${REMOTE_IMG}:${IMG_TAG}"
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit set image lra-coordinator=${REMOTE_IMG}:${IMG_TAG}
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add label app:lra-coordinator -f
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add label version:$(IMG_TAG) -f
	$(MAKE) deploy

## clean:  Delete OVERLAY files and directory

.PHONY: kustomize version
version: 
	$(KUSTOMIZE) version	
