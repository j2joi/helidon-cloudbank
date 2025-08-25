#!/usr/bin/env bash
#
# Copyright (c) 2000, 2024, Oracle and/or its affiliates.
#
# Licensed under the Universal Permissive License v 1.0 as shown at
# https://oss.oracle.com/licenses/upl.
#

# ---------------------------------------------------------------------------
# This script uses Buildah to build a multi-architecture Coherence image.
# The architectures built are linux/amd64 and linux/arm64.
# The images are pushed to the local Docker daemon unless NO_DAEMON=true.
# ---------------------------------------------------------------------------
set -x -e

BASEDIR=$(dirname "$0")

# Ensure the IMAGE_NAME has been set - this is the name of the image to build
if [ "${IMAGE_NAME}" == "" ]
then
  echo "ERROR: No IMAGE_NAME environment variable has been set"
  exit 1
fi
# Ensure the AMD_BASE_IMAGE has been set - this is the name of the base image for amd64
if [ "${AMD_BASE_IMAGE}" == "" ]
then
  echo "ERROR: No AMD_BASE_IMAGE environment variable has been set"
  exit 1
fi
# Ensure the ARM_BASE_IMAGE has been set - this is the name of the base image for arm64
if [ "${ARM_BASE_IMAGE}" == "" ]
then
  echo "ERROR: No ARM_BASE_IMAGE environment variable has been set"
  exit 1
fi

# Ensure there is a default architecture - if not set we assume amd64
if [ "${IMAGE_ARCH}" == "" ]
then
  IMAGE_ARCH="amd64"
fi

# Ensure there is a http port set
if [ "${PORT_HTTP}" == "" ]
then
  PORT_HTTP=3000
fi

# we must use docker format to use health checks
export BUILDAH_FORMAT=docker

# The command line
CMD=""
CMD="${CMD} server.js"


# Build the environment variable options
ENV_VARS=""
ENV_VARS="${ENV_VARS} -e PORT=${PORT_HTTP}"
ENV_VARS="${ENV_VARS} -e HOSTNAME=0.0.0.0"
ENV_VARS="${ENV_VARS} -e LANG=en_US.UTF-8"


# Build the exposed port list
PORT_LIST=""
PORT_LIST="${PORT_LIST} -p ${PORT_HTTP}"

# The image creation date
CREATED=$(date)

# Common image builder function
# param 1: the image architecture, e.g. amd64 or arm64
# param 2: the image o/s e.g. linux
# param 3: the base image
# param 4: the image name
# param 5: the Java EA download URL prefix
common_image(){
  # make sure the old container is removed
  buildah rm "container-${1}" || true

  # Create the container from the base image, setting the architecture and O/S
  # The "buildah from" command will pull the base image if not present, this will
  # be retried a maximum of five times as there are occasional timeouts for large
  # base images such as Graal
  exitCode=0
  for i in $(seq 1 5); do buildah from --arch "${1}" --os "${2}" --name "container-${1}" "${3}" \
    && exitCode=0 && break || exitCode=$? \
    && echo "The command 'buildah from...' failed. Attempt ${i} of 5" \
    && sleep 10; done;

  if [ ${exitCode} != 0 ]; then
    exit 1
  fi

  buildah config --arch "${1}" --os "${2}" \
      --cmd "${CMD} ${MAIN_CLASS}" \
      ${ENV_VARS} ${ENV_VARS_JAVA_HOME} ${PORT_LIST} \
      --annotation "org.opencontainers.image.created=${CREATED}" \
      --annotation "org.opencontainers.image.url=https://github.com/oracle/coherence/pkgs/container/coherence-ce" \
      --annotation "org.opencontainers.image.version=${CURRENT_VERSION}" \
      --annotation "org.opencontainers.image.source=http://github.com/oracle/coherence" \
      --annotation "org.opencontainers.image.vendor=${PROJECT_VENDOR}" \
      --annotation "org.opencontainers.image.title=${PROJECT_DESCRIPTION} ${CURRENT_VERSION} UI" \
      --label "org.opencontainers.image.created=${CREATED}" \
      --label "org.opencontainers.image.url=https://github.com/oracle/coherence/pkgs/container/coherence-ce" \
      --label "org.opencontainers.image.version=${CURRENT_VERSION}" \
      --label "org.opencontainers.image.source=http://github.com/oracle/coherence" \
      --label "org.opencontainers.image.vendor=${PROJECT_VENDOR}" \
      --label "org.opencontainers.image.title=${PROJECT_DESCRIPTION} ${CURRENT_VERSION} UI" \
      "container-${1}"

  # Copy files into the container
  buildah copy "container-${1}" "${BASEDIR}/public/"           ./public
  buildah copy "container-${1}" "${BASEDIR}/.next/standalone"  ./
  buildah copy "container-${1}" "${BASEDIR}/.next/static"      ./.next/static

  # Commit the container to an image
  buildah commit "container-${1}" "coherence:${1}"
  buildah tag "coherence:${1}" "${4}"

  # Export the image to the Docker daemon unless NO_DAEMON is true
  if [ "${NO_DAEMON}" != "true" ]
  then
    buildah push -f v2s2 "coherence:${1}" "docker-daemon:${REGISTRY_NAME}/${4}"
    echo "Pushed ${2}/${1} image ${4} to Docker daemon"
  fi
}

buildah version

# Build the amd64 image
common_image amd64 linux "${AMD_BASE_IMAGE}" "${IMAGE_NAME}-amd64"

# Build the arm64 image
common_image arm64 linux "${ARM_BASE_IMAGE}" "${IMAGE_NAME}-arm64"

# Push the relevant image to the docker daemon base on the build machine's o/s architecture
if [ "${NO_DAEMON}" != "true" ]
then
  buildah push -f v2s2 "coherence:${IMAGE_ARCH}" "docker-daemon:${REGISTRY_NAME}/${IMAGE_NAME}"
  echo "Pushed linux/${IMAGE_ARCH} image ${IMAGE_NAME} to Docker daemon"
else
  buildah tag "coherence:${IMAGE_ARCH}" "${IMAGE_NAME}"
  if [ "${PODMAN_IMPORT}" == "true" ]
  then
    TAR_NAME="${BASEDIR}/target/coherence-image.tar"
    buildah push -f v2s2 -q "coherence:${IMAGE_ARCH}" "oci-archive:${TAR_NAME}:${IMAGE_NAME}"
    podman import "${TAR_NAME}" "${IMAGE_NAME}"
  fi
fi

# Clean-up
buildah rm "container-amd64" || true
buildah rmi "coherence:amd64" || true
buildah rm "container-arm64" || true
buildah rmi "coherence:arm64" || true


