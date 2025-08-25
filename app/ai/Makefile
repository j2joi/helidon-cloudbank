# Copyright (c) 2024, Oracle and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/


ifeq ($(origin VERSION), undefined)
VERSION := $(shell git describe --abbrev=0 --dirty --always --tags | sed 's/-/./g')
endif

GIT_HASH ?= $(shell git log --format="%h" -n 1)

NS ?= cloudbank
IMG_NAME ?= ai
# BUILDFILE = "Dockerfile.agent"
# BUILDFILE = "Dockerfile.ai"
BUILDFILE = "Dockerfile.python"
# BUILDFILE = "Dockerfile.graalvm"
# BUILDFILE = "Dockerfile.ubuntu"
CONTAINER_IMG := $(or $(IMG),${NS}/${IMG_NAME})
REMOTE_IMG := $(or $(OCIR_IMG),${REGISTRY_REPO}/${NAMESPACE}/${CONTAINER_IMG})
IMG_TAG := $(or $(TAG),${GIT_HASH})

APP ?= agent
CHART_VERSION ?= 0.0.1
DRY_RUN ?= false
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

## build/jar: Build local ai jar file
.PHONY: build/jar
build/jar: ## Build local ai jar file
	@echo "===========> Building Jar file"
	mvn package -DHELIDON_PROGRAM=$(APP)  -Dmaven.test.skip -Declipselink.weave.skip -Declipselink.weave.skip -DskipOpenApiGenerate
	#mvn clean install -DskipTests -pl server $(ARGS)

## run/local: Run ai jar locally
.PHONY: run/local
run/local: build/jar
	@echo "===========> Running $(APP) module"
	mvn exec:exec -DHELIDON_PROGRAM=$(APP)
	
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
debug/image: manifests kustomize
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit set image ai=${REMOTE_IMG}:debug
	cd base && $(KUSTOMIZE) edit add patch --path ../../../base/patch-image-pull-always.yaml --name ai --kind Deployment
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl apply -f -

# TODO patch to use loadbalancer. 

## ai/release: Deploy ai Module
.PHONY: ai/release
ai/release: manifests kustomize .init_kustomize ## Deploy module to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Deploying CloudBank ai Module with Container Image=${REMOTE_IMG}:${IMG_TAG}"
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit set image cloudbank/ai=${REMOTE_IMG}:${IMG_TAG}		

## helm/validate: Validate helm chart 
.PHONY: helm/validate
helm/validate:
	@echo "===========> Validating helm chart"
	cd charts/cbai && $(HELM) template ai ./ --dry-run -f values.yaml --debug

## helm/build: Build kustomize helm chart
.PHONY: helm/build
helm/build: ai/release helm-build | overlay-home
	@echo "===========> Generate Helm chart .."
			
## helm/install: Install helm chart
.PHONY: helm/install
helm/install:
	@echo "===========> Installing Helm chart .."
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) --enable-helm

.PHONY: helm/package
helm/package: | helm
	$(HELM) package --version $(CHART_VERSION) charts/${APP}
	mkdir -p charts/releases && mv ${APP}-*.tgz charts/releases
	$(HELM) repo index --url https://charts.helidon.io/charts charts
	mv charts/index.yaml charts/${APP}/index.yaml	


helm/release: helm-package
	@echo "===========> Chart Details updated..."



# Defined in Common Makefile.  Do not remove. 
## deploy:  Kustomize build and apply 

## undeploy: Undeploy customer Module

## clean:  Delete OVERLAY files and directory	

#mvn tidy:pom