# Copyright (c) 2024, Oracle and/or its affiliates.
# Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

# ##################
# Definitions


## setup-prereqs: Deploys DB Operator Prequisites in K8s cluster specified in ~/.kube/config.
setup-prereqs:   
	kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.12.0/cert-manager.yaml

## dboperator: Configures Oracle Database Operator in K8s cluster specified in ~/.kube/config.
dboperator:
	kubectl apply -f https://raw.githubusercontent.com/oracle/oracle-database-operator/main/oracle-database-operator.yaml
