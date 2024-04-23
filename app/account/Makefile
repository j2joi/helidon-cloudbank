# Copyright (c) 2024, Oracle and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/


ifeq ($(origin VERSION), undefined)
VERSION := $(shell git describe --abbrev=0 --dirty --always --tags | sed 's/-/./g')
endif

GIT_HASH ?= $(shell git log --format="%h" -n 1)

NS ?= cloudbank
IMG_NAME ?= account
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

## build/jar: build Jar File
.PHONY: build/jar 
build/jar: 
	@echo "===========> Building Jar file"
	mvn package -Dmaven.test.skip -Declipselink.weave.skip -Declipselink.weave.skip -DskipOpenApiGenerate
	#java -jar ${OUTPUT_DIR}/${IMG_NAME}.jar
	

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
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit set image account=${REMOTE_IMG}:debug
	cd base && $(KUSTOMIZE) edit add patch --path ../../../base/patch-image-pull-always.yaml --name account --kind Deployment
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl apply -f -

.PHONY: ci
ci: 
	@touch $(OVERLAY_PATH)/$(DB_CONN_ENV_FILE)

#Secrets
$(OVERLAY_PATH)/$(DB_CONN_ENV_FILE):
	@echo "===========> Creating configmap with DB connection settings $(K8S_DB_CONN_CONFIGMAP) file $@"
	./scripts/create-database-connection-secrets.sh run -output $@
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add secret $(K8S_DB_CONN_CONFIGMAP) --from-env-file=$(DB_CONN_ENV_FILE)

$(OVERLAY_PATH)/$(KUSTOMIZE_DB_VOLUME_MOUNT_PATCH_FILE):
	@echo "===========> Creating patch file mount volume wallet secret name"
	@echo "- op: replace" > $@
	@echo "  path: /spec/template/spec/volumes/0/secret/secretName" >> $@
	@echo "  value: $(K8S_DB_WALLET_SECRET)" >> $@
# - op: replace\\n\
#       path: /spec/volumes/[name=creds]/secret/secretName\\n\
#       value: $(K8S_DB_WALLET_SECRET) > $(OVERLAY_PATH)/$(KUSTOMIZE_DB_VOLUME_MOUNT_PATCH_FILE)
	

## db/settings:  Create Database secrets for DB connection
# .PHONY: db/settings
db/settings: .init_kustomize $(OVERLAY_PATH)/$(DB_CONN_ENV_FILE) $(OVERLAY_PATH)/$(KUSTOMIZE_DB_VOLUME_MOUNT_PATCH_FILE)
	@echo "===========> Order 5 - adding Mount volume Patch $(KUSTOMIZE_DB_VOLUME_MOUNT_PATCH_FILE) "
	@cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit add patch --kind Deployment --name account --path $(KUSTOMIZE_DB_VOLUME_MOUNT_PATCH_FILE)
	@echo "gone"


## deploy:  Kustomize build and apply 
deploy: kustomize kubectl
ifeq ($(DRY_RUN), false)
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH) | kubectl apply -f -
else
	@$(KUSTOMIZE) build $(KOPTIONS) $(OVERLAY_PATH)
endif

## undeploy: Undeploy Account Module
.PHONY: undeploy
undeploy: ## Undeploy module from the K8s cluster specified in ~/.kube/config. Call with ignore-not-found=true to ignore resource not found errors during deletion.
	$(KUSTOMIZE) build $(OVERLAY_PATH) | kubectl delete --ignore-not-found=$(ignore-not-found) -f -



## account/release: Update Manifests with released image
.PHONY: account/release
account/release: manifests kustomize .init_kustomize db/settings ## Deploy module to the K8s cluster specified in ~/.kube/config.
	@echo "===========> Deploying CloudBank Account Module with Container Image=${REMOTE_IMG}:${IMG_TAG}"
	cd $(OVERLAY_PATH) && $(KUSTOMIZE) edit set image account=${REMOTE_IMG}:${IMG_TAG}	
	

## install: Deploy to Kubernetes 
.PHONY: install
install: account/release deploy 

## clean: Delete OVERLAY files and directory


.PHONY: kustomize version
version: 
	$(KUSTOMIZE) version	
