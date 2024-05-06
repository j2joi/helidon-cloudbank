{{/*
Expand the name of the chart.
*/}}
{{- define "cloudbankdb.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Create a default fully qualified app name.
We truncate at 63 chars because some Kubernetes name fields are limited to this (by the DNS naming spec).
If release name contains chart name it will be used as a full name.
*/}}
{{- define "cloudbankdb.fullname" -}}
{{- if .Values.fullnameOverride }}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- $name := default .Chart.Name .Values.nameOverride }}
{{- if contains $name .Release.Name }}
{{- .Release.Name | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" }}
{{- end }}
{{- end }}
{{- end }}

{{/*
Create chart name and version as used by the chart label.
*/}}
{{- define "cloudbankdb.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Common labels
*/}}
{{- define "cloudbankdb.labels" -}}
helm.sh/chart: {{ include "cloudbankdb.chart" . }}
{{ include "cloudbankdb.selectorLabels" . }}
{{- if .Chart.AppVersion }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}

{{/*
Selector labels
*/}}
{{- define "cloudbankdb.selectorLabels" -}}
app.kubernetes.io/name: {{ include "cloudbankdb.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{/*
Create the name of the service account to use
*/}}
{{- define "cloudbankdb.serviceAccountName" -}}
{{- if .Values.serviceAccount.create }}
{{- default (include "cloudbankdb.fullname" .) .Values.serviceAccount.name }}
{{- else }}
{{- default "default" .Values.serviceAccount.name }}
{{- end }}
{{- end }}


{{- /* OCI Vault adminPassword Secret */ -}}
{{- define "oadb.adminPassword.secrets" -}}
{{- $backend  := default dict .Values.secrets.backend -}}
# adminPassword:
      # k8sSecret:
      #   name: cloudbankdb-admin-password
adminPassword:
{{- if not (empty $backend) -}}
{{- if eq $backend "oci" }}
  ociSecret:
    ocid: {{ .Values.secrets.adminPasswordSecret}}
{{- else }}
  k8sSecret:
    name: {{ .Values.secrets.adminPasswordSecret}}
{{- end -}}
{{- else }}
  k8sSecret:
    name: cloudbankdb-adminpassword-secret
{{- end -}}
{{- end -}}

{{- /* OCI Vault Wallet Password Secret */ -}}
{{- define "oadb.walletPassword.secrets" -}}
{{- $backend  := default dict .Values.secrets.backend -}}
wallet:
    name: {{ .Values.walletName }}
    password:
{{- if not (empty $backend) }}
{{- if eq $backend "oci" }}
      ociSecret:
        ocid: {{ .Values.secrets.walletPasswordSecret }}
{{- else }}
      k8sSecret:
        name: {{ .Values.secrets.walletPasswordSecret }}
{{- end }}
{{- else }}
      k8sSecret:
        name: cloudbankdb-walletpassword-secret
{{- end }}
{{- end -}}

{{- /* OCI API ConfigMap and Secret */ -}}
{{- define "oci.api.settings" -}}
{{- if not (empty .Values.ociConfig) -}}
ociConfig:
    configMapName: {{ .Values.ociConfig.configMapName | required "ociConfig.configMapName is required.  ConfigMap inludes tenancy, user, fingerprint, region" }}
    secretName: {{ .Values.ociConfig.secretName | required "ociConfig.secretName is required. Secret includes api private key. " }}
{{- end -}}
{{- end -}}
