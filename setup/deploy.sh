#!/usr/bin/env bash
# Copyright (c) 2024, Oracle and/or its affiliates. 
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.

set -euo pipefail

# Temporary directory for customisations
TEMPDIR=$(mktemp -d env.tmp.k8s.cloudbank)

# Delete the temporary directory when the script exits
delete_temp_dir() {
    if [ -d "${TEMPDIR}" ]; then
        rm -r "${TEMPDIR}"
    fi
}
trap delete_temp_dir EXIT

# Parse command line arguments
POSITIONAL=()
while [[ $# -gt 0 ]]; do
  option_key="$1"

  case $option_key in
    #   run)
    #   COMMAND="$1"
    #   shift # past argument
    #   ;;
      -db)
      DB_OPTION="$2"
      shift # past argument
      shift # past value
      ;;
      -app)
      APP_OPTION="$2"
      shift # past argument
      shift # past value
      ;;
      -n|-namespace)
      NAMESPACE="$2"
      shift # past argument
      shift # past value
      ;;      
    #   -profile)
    #   PROFILE="$2"
    #   shift # past argument
    #   shift # past value
    #   ;;
      -h|-help)
      cat <<EOF
Set up Helidon Cloudbank in Kubernetes.
Usage:
  deploy [options]

Options:
  -db    Database deployment type. adb|bind-adb|standalone. 
  -app   Deploy all or single Application module.  all|account|customer|lra|transfer
  -n|-namespace Namespace for the resources in Kubernetes. Default is "default".  
EOF
      exit 0
      ;;
      *)    # unknown command
      echo "Unknown command. Use [deploy.sh -h] for help."
      exit 1
      shift # past argument
      ;;
  esac
done
set -- "${POSITIONAL[@]}" # restore positional parameters

# # Verify command before we start
# if [[ -z "$COMMAND"  ]] || [[ "$COMMAND" -ne "run" ]] ; then
#   echo "Unknown command. Check [set_ocicredentials -h] for usage."
#   exit 0
# fi

init() {
  # Set Database Option Selected
  if [ -z $DB_OPTION ]; then
    DB_OPTION="adb"
  fi

  # Set Application Module to deploy
  if [ -z $APP_OPTION ]; then
    APP_OPTION="all"
  fi  
}; init

#1. Get DB Details : conect to existing DB, create ADB or bind ADB
configure_db() {
    local DB_OPERATOR_PATH=dboperator
    case $DB_OPTION in
        bind-adb)

        ;;
        standalone)

        ;;
        *) #adb or other option will create an ADB
            $DB_OPERATOR_PATH/make adb/create) || return
            # $DB_OPERATOR_PATH/scripts/download-adb-wallet.sh || return
            $DB_OPERATOR_PATH/scripts/download-adb-wallet.sh || return
        ;;
    esac    

}; configured_db

#2. Deploy App :   

# Check if kustomize CLI tool exists
if command -v kustomize >/dev/null; then
    (
        cd "${TEMPDIR}"
        kustomize create --resources ../k8s-base
        kustomize edit set image "account=account:${IMAGE_TAG}"
        kustomize build
    )
    exit
fi
 
# If the kustomize CLI tool doesn't exist,
# we create the temporary project using plain files instead.

# Create a kustomization.yaml file that uses
# the other Kustomize directory as a base.
cat <<EOF > "${TEMPDIR}/kustomization.yaml"
bases:
- ../k8s-base
images:
- name: myapp
  newName: account
  newTag: "${IMAGE_TAG}"
EOF

# Render the temporary Kustomize directory as YAML manifests.
# These can be piped directory to kubectl apply -f
kubectl kustomize "${TEMPDIR}"


