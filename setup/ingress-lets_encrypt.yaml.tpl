apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: cloudbank-ingress
  annotations:
    cert-manager.io/issuer: "letsencrypt-staging"
    nginx.ingress.kubernetes.io/proxy-body-size: 1g
spec:
  ingressClassName: nginx
  tls:
  - hosts:
    - cloudbank.$INGRESS_IP.nip.io
    secretName: tls-secret
  rules:
  - host: cloudbank.$INGRESS_IP.nip.io
    http:
      paths:
        - path: /bank
          pathType: Prefix
          backend:
            service:
              name: cloudbank-bankfacade-module-bankfacade
              port:
                number: 3000
        - path: /api/chat
          pathType: Prefix
          backend:
            service:
              name: ai-cbai-svc
              port:
                number: 8080
        - path: /
          pathType: Prefix
          backend:
            service:
              name: react-ui-reactui-reactui
              port:
                number: 8085
        # - path: /management
        #   pathType: Prefix
        #   backend:
        #     service:
        #       name: cloudbank-management
        #       port:
        #         number: 30000