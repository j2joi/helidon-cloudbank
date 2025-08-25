#!/usr/bin/env bash

kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/controller-v1.10.1/deploy/static/provider/cloud/deploy.yaml  
export INGRESS_IP='kubectl get services ingress-nginx-controller -n ingress-nginx -o jsonpath="{.status.loadBalancer.ingress[0].ip}"'
DEMO_CERT_PATH="demo_cert"
mkdir $DEMO_CERT_PATH
DEMO_CERT_KEY="tls.key"
DEMO_CERT="tls.ctr"
NAMESPACE="-n cloudbank"
HOST=cloudbank.$INGRESS_IP.nip.io
# openssl req -x509 -nodes -days 365 -newkey rsa:2048 -keyout $DEMO_CERT_PATH/$DEMO_CERT_KEY -out $DEMO_CERT_PATH/$DEMO_CERT -subj "/CN=nginxsvc/O=nginxsvc"
openssl req -x509 -nodes -days 365 -newkey rsa:2048 -keyout $DEMO_CERT_PATH/$DEMO_CERT_KEY -out $DEMO_CERT_PATH/$DEMO_CERT -subj "/CN=${HOST}/O=${HOST}" -addext "subjectAltName = DNS:${HOST}"
kubectl $NAMESPACE create secret tls tls-secret --key $DEMO_CERT_PATH/$DEMO_CERT_KEY --cert $DEMO_CERT_PATH/$DEMO_CERT