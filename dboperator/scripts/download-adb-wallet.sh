#!/bin/bash
# Copyright (c) 2024, Oracle and/or its affiliates. 
# Licensed under the Universal Permissive License v 1.0 as shown at http://oss.oracle.com/licenses/upl.

# wallet location
DB_OCID=$1
WALLET_PASSWORD=$2
ENV_TEMP_DIR=$3

location="$ENV_TEMP_DIR/generated/wallet.zip"

# retrieve wallet on cloudshell
oci db autonomous-database generate-wallet --autonomous-database-id "$DB_OCID" --file "$location" --password "$WALLET_PASSWORD" --generate-type='ALL'
