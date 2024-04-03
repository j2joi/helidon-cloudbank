#!/bin/bash
# Copyright (c) 2022, Oracle and/or its affiliates. 
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.


# Parse command line arguments
POSITIONAL=()
while [[ $# -gt 0 ]]; do
  option_key="$1"
  echo "$option_key"
  case $option_key in
      run)
      COMMAND="$1"
      shift # past argument
      ;;
      -configmap)
      CONFIGMAP_NAME="$2"
      shift # past argument
      shift # past value
      ;;
      -secret)
      OCI_PRIV_KEY_PATH="$2"
      shift # past argument
      shift # past value
      ;;      
      -path)
      OCI_PATH="$2"
      shift # past argument
      shift # past value
      ;;
      -profile)
      PROFILE="$2"
      shift # past argument
      shift # past value
      ;;
      -output)
      SECRET_ENV_PATH="$2"
      shift # past argument
      shift # past value
      ;;
      -h|-help)
      cat <<EOF
Set up OCI credentials as secrets in Kubernetes.
Usage:
  set_ocicredentials run [options]

Options:
  -configmap    Name of the ConfigMap which contains OCI credentials. Default is "oci-cred"
  -secret       Name of the Secret of OCI privatekey. Default is "oci-privatekey"  
  -path         Path of the OCI config file. Default is ~/.oci/config.
  -profile      Specify which profile in the config file should be used.
  -output      Specify which profile in the config file should be used.
EOF
      exit 0
      ;;
      *)    # unknown command
      echo "Unknown command. Use [set_ocicredentials -h] for help."
      exit 1
      shift # past argument
      ;;
  esac
done
set -- "${POSITIONAL[@]}" # restore positional parameters

# Verify command before we start
if [[ -z "$COMMAND"  ]] || [[ "$COMMAND" -ne "run" ]] ; then
  echo "Unknown command. Check [set_ocicredentials -h] for usage."
  exit 0
fi

init() {
  # Set ConfigMap name
  if [ -z $CONFIGMAP_NAME ]; then
    CONFIGMAP_NAME="oci-cred"
  fi

  # Set Secret ENV file 
  if [ -z $OCI_PRIV_KEY_PATH ]; then
    OCI_PRIV_KEY_PATH="oci-privatekey.yaml"
  fi

  # Set OCI config path
  if [ -z $OCI_PATH ]; then
    OCI_PATH=$HOME/.oci/config
  fi

  # Set profile
  if [ -z $PROFILE ]; then
    PROFILE="DEFAULT"
  fi

  # Set Secret ENV file 
  if [ -z $SECRET_ENV_PATH ]; then
    SECRET_ENV_PATH="oci-cred-config.env"
  fi

  
}; init

echo "Parsing OCI config file $OCI_PATH..."
echo ""
echo "Using profile $PROFILE"
echo ""
echo "Tenancy, user, fingerprint, region and passphrase will be stored in the \"$CONFIGMAP_NAME\" ConfigMap; privatekey will be stored in the \"$SECRET_NAME\" Secret."
echo ""

parse() {
  # Start parsing the oci config file
  file=$OCI_PATH
  found=false

  # While loop to read line by line
  while IFS= read -r line; do

    # Find the target PROFILE section and parse the data
    if [[ "$line" =~ ^"[$PROFILE]" ]] ; then
      found=true
      while IFS= read -r line; do

        # Exit if reaches the next profile section
        if [[ "$line" =~ ^\[(.*)\] ]]; then
          break
        fi

        IFS="=" read key value <<< "$line"
				# trim both the key and value:
        key="${key/ }"
				value="${value/ }"

        case "$key" in
          "tenancy") tenancy="$value";;
          "user") user="$value";;
          "fingerprint") fingerprint="$value";;
          "region") region="$value";;
          "key_file") key_file="$value";;
          "passphrase") passphrase="$value";;
        esac
      done

      # Return when exit from the inner loop
      break
    fi
  done < "$file"

  if [[ $found != true ]]; then
    echo "Profile $PROFILE not found; exit the program."
    exit 1
  fi
}; parse


create_env_file() {
  echo "Generating Kubernetes env file with OCI API Secrets  \"$SECRET_ENV_PATH\"$cat_str. Next, when you populate the .yaml file for the AutonomousDatabase, use this value for the ociConfig.configMapName attribute."
  echo ""
cat <<EOF > $SECRET_ENV_PATH
tenancy=$tenancy
user=$user
fingerprint=$fingerprint
region=$region
EOF


  # Concat the passphrase if exists
  if [ ! -z $passphrase ]; then    
    echo "passphrase=$passphrase" >> $SECRET_ENV_PATH
  fi

  echo ""
}; create_env_file

create_secret() {
  echo "Copying OCI API key to \"$OCI_PRIV_KEY_PATH\"$cat_str. Path is accessible to Kustomize"
  echo ""

  key_file="${key_file//\~/$HOME}"
  priv_key=`cat $key_file`
  
#EXT_DB/secrets/oci-privatekey.yaml
cat <<EOF >$OCI_PRIV_KEY_PATH
$priv_key
EOF

  echo ""
}; create_secret