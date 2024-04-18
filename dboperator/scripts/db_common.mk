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


# ##################
#  #############
# Actions
# #############

# TODO
.check-dboperator: kubectl
	@output=$$(kubectl get crd autonomousdatabases.database.oracle.com 2>&1) || (echo "****" && echo "**** ERROR: Cannot continue CRDs not installed ****" && echo "****"; exit 1)
	@output=$$(kubectl get pods -n oracle-database-operator-system -lcontrol-plane=controller-manager |grep -i Running 2>&1) || (echo "****" && echo "**** ERROR: Cannot continue Oracle DB pods not running ****" && echo "****"; exit 1)
	@echo "DB operator is Up and Running"