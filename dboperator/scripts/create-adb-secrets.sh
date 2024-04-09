#!/bin/sh
# cd "${0%/*}"
# Parse command line arguments
POSITIONAL=()
while [[ $# -gt 0 ]]; do
  option_key="$1"

  case $option_key in
      run)
      COMMAND="$1"
      shift # past argument
      ;;
      -wallet)
      ADB_WALLET_PASS_ENV="$2"
      shift # past argument
      shift # past value
      ;;
      -secret)
      ADB_ADMIN_SECRETS="$2"
      shift # past argument
      shift # past value
      ;;      
      -admin_path)
      ADB_ADMIN_CREDENTIAL_PATH="$2"
      shift # past argument
      shift # past value
      ;;
      -h|-help)
      cat <<EOF
Set up ADB credentials
Usage:
  create-adb-secrets.sh run [options]

Options:
  -wallet       Filename to store Wallet's password. File is a Env type file
  -secret       Kubernetes metadata name to store Admin's password
  -admin_path   Filename to store DB admin credential. File is a Env type file
EOF
      exit 0
      ;;
      *)    # unknown command
      echo "Unknown command. Use [create-adb-secrets.sh -h] for help."
      exit 1
      shift # past argument
      ;;
  esac
done
set -- "${POSITIONAL[@]}" # restore positional parameters

# Verify command before we start
if [[ -z "$COMMAND"  ]] || [[ "$COMMAND" -ne "run" ]] ; then
  echo "Unknown command. Check [create-adb-secrets.sh -h] for usage."
  exit 0
fi

init_adb_secrets() {
  # Set ADB ENV file with secrets.
  if [ -z $ADB_ADMIN_CREDENTIAL_PATH ]; then
    ADB_ADMIN_CREDENTIAL_PATH="db-admin.env"
  fi

  # Set ADB secret name
  if [ -z $ADB_ADMIN_SECRET ]; then
    ADB_ADMIN_SECRET="cloudbankdb-admin-password"
  fi

  # Set ADB WALLET ENV file 
  if [ -z $ADB_WALLET_PASS_ENV ]; then
    ADB_WALLET_PASS_ENV="wallet.env"
  fi
  
  READ_TOOL=systemd-ask-password

}; init_adb_secrets


create_db_admin_file() {
  CURRENT_TIME=$( date '+%F_%H:%M:%S' )
  echo "Autonomous Database (ADB) credentials"
  PASSWORD="$($READ_TOOL "Enter Admin's password:")"
  echo -n "$ADB_ADMIN_SECRET=$PASSWORD" > $ADB_ADMIN_CREDENTIAL_PATH
}; create_db_admin_file

create_wallet_pass_file() {
  # Wallet Password
  echo "Autonomous Database (ADB) Wallet"
  DB_WALLET_PASSWORD="$($READ_TOOL "Enter Wallet password:")"
  echo -n "$DB_WALLET_PASSWORD" > $ADB_WALLET_PASS_ENV
  CURRENT_TIME=$( date '+%F_%H:%M:%S' )
}; create_wallet_pass_file