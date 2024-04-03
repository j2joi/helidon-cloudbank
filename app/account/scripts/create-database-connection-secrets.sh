#!/bin/sh
# cd "${0%/*}"
# Parse command line arguments
POSITIONAL=()
while [[ $# -gt 0 ]]; do
  option_key="$1"

  case $option_key in
      discover)
      COMMAND="$1"
      shift # past argument
      ;;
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
      -output)
      DB_CONN_ENV_FILE="$2"
      shift # past argument
      shift # past value
      ;;
      -h|-help)
      cat <<EOF
Set up ADB credentials
Usage:
  create-database-connection-secrets.sh run|discover [options]

Options:
  -wallet       Filename to store Wallet's password. File is a Env type file
  -secret       Kubernetes metadata name to store Admin's password
  -output       Filename to store DB credentials. File is a Env type file
EOF
      exit 0
      ;;
      *)    # unknown command
      echo "Unknown command. Use [create-database-connection-secrets.sh -h] for help."
      exit 1
      shift # past argument
      ;;
  esac
done
set -- "${POSITIONAL[@]}" # restore positional parameters

# Verify command before we start
if [[ -z "$COMMAND"  ]] || [[ "$COMMAND" -ne "discover" ]] && [[ "$COMMAND" -ne "run" ]] ; then
  echo "Unknown command. Check [create-database-connection-secrets.sh -h] for usage."
  exit 0
fi

init_db_settings() {
  
  # Set DB K8s resource name
  if [ -z $DB_K8S_RESOURCE ]; then
    DB_K8S_RESOURCE="autonomousdatabase.database.oracle.com/cloudbank-adb"
  fi

  # Set DB Credentials ENV file 
  if [ -z $DB_CONN_ENV_FILE ]; then
    DB_CONN_ENV_FILE="db_credentials.env"
  fi
  
  if [ -z $ORACLE_JDBC_CLASSNAME ]; then
    ORACLE_JDBC_CLASSNAME="oracle.jdbc.pool.OracleDataSource"
  fi  
  
  READ_TOOL=systemd-ask-password

}; init_db_settings


create_db_conn_env_file() {
  CURRENT_TIME=$( date '+%F_%H:%M:%S' )
#   secretGenerator:
# - literals:
#   - user=cloudbank
#   - password=XXXXX
#   - url="jdbc:oracle:thin:@<DB_NAME>_tp?TNS_ADMIN=/opt/creds"
#   - className=oracle.jdbc.pool.OracleDataSource
  echo "Generating Kubernetes env file with DB Connection Settings  \"$DB_CONN_ENV_FILE\"$cat_str. "
  echo "Database connection settings: $COMMAND"
  DB_USERNAME="$($READ_TOOL --echo "Enter cloudbank database username:")"
  DB_USER_PASSWORD="$($READ_TOOL "Enter cloudbank database password:")"
  local DB_NAME="cloudbank"
  [ "$COMMAND" = "discover" ] && echo "TODO"
    # DB_NAME= kubectl get $DB_K8S_RESOURCE -o json |
    # TODO

  cat <<EOF > $DB_CONN_ENV_FILE
username=$DB_USERNAME
password=$DB_USER_PASSWORD
url=jdbc:oracle:thin:@${DB_NAME}_tp?TNS_ADMIN=/opt/creds
className=$ORACLE_JDBC_CLASSNAME
EOF

  echo ""
}; create_db_conn_env_file
