# Monitoring

![Cloudbank Monitoring](../assets/cloudbank-monitoring.png)

## Install Thanos in Dev

1. Create a namespace:

```
kubectx dev
kubectl create namespace monitoring
```

2. Create a secret that will hold the Thanos storage configuration for the dev environment:

```
kubectl -n monitoring create secret generic thanos-objstore-config --from-file=objstore.yml=thanos_dev_storage.yaml
```
3. Add the bitnami Thanos helm chart

```
helm repo add bitnami https://charts.bitnami.com/bitnami
helm repo update
```

4. Deploy Thanos:

```
kubectx dev
helm install thanos bitnami/thanos --namespace monitoring -f thanos_dev.yaml
```

## Install Kube Prometheus Stack in Dev

```
helm repo add kps https://prometheus-community.github.io/helm-charts
helm repo update
helm install prometheus kps/kube-prometheus-stack --namespace monitoring -f kps_dev.yaml
```

## Install Thanos in Hub

1. Create a namespace:

```
kubectx hub
kubectl create namespace monitoring
```

2. Create a secret that will hold the Thanos storage configuration for the hub environment:

```
kubectl -n monitoring create secret generic thanos-objstore-config --from-file=objstore.yml=thanos_hub_storage.yaml
```

3. TODO: Configure Querier

4. Deploy Thanos:

```
kubectx hub
helm install thanos bitnami/thanos --namespace monitoring -f thanos_hub.yaml
```

## Visualizing performance in Grafana
