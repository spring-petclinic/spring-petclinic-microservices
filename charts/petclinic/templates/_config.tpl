{{/*
Spring configuration of the kubernetes-native mode, in the ConfigMaps mounted under /config/
and imported by the `kubernetes` profile of the images. It carries over what config-server
serves from the configuration repository (spring-petclinic-microservices-config) in the
spring-cloud mode, without Eureka nor the obsolete properties.
*/}}

{{/*
application.yml, common to every service.
Usage: include "petclinic.config.shared" $
*/}}
{{- define "petclinic.config.shared" -}}
server:
  # Lets the requests in progress complete when the pod stops
  shutdown: graceful
spring:
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: none
  sql:
    init:
      schema-locations: classpath*:db/hsqldb/schema.sql
      data-locations: classpath*:db/hsqldb/data.sql
  boot:
    admin:
      client:
        {{- if include "petclinic.enabled" (dict "root" . "key" "adminServer") }}
        # Each pod registers itself, with its IP given by the Downward API: admin-server
        # shows every pod, without any right on the API of Kubernetes.
        url: http://admin-server:{{ include "petclinic.port" (dict "root" . "key" "adminServer") }}
        instance:
          service-base-url: http://${POD_IP}:${server.port}
          management-base-url: http://${POD_IP}:${management.server.port}
        {{- else }}
        enabled: false
        {{- end }}
management:
  endpoints:
    web:
      exposure:
        include: "*"
  tracing:
    sampling:
      probability: 1.0
    {{- if .Values.zipkin.enabled }}
    export:
      zipkin:
        endpoint: http://tracing-server:9411/api/v2/spans
    {{- end }}
---
spring:
  config:
    activate:
      on-profile: mysql
  # The URL, the user and the password are given by environment variables
  sql:
    init:
      schema-locations: classpath*:db/mysql/schema.sql
      data-locations: classpath*:db/mysql/data.sql
      mode: always
---
spring:
  config:
    activate:
      on-profile: chaos-monkey
management:
  endpoint:
    chaosmonkey:
      enabled: true
chaos:
  monkey:
    enabled: true
    watcher:
      component: false
      controller: false
      repository: false
      rest-controller: false
      service: false
{{- end -}}

{{/*
<name>.yml, specific to a service. The services that call others find them with the
SimpleDiscoveryClient of Spring Cloud: one instance per service, the Service of Kubernetes,
which balances the requests between its pods.
Usage: include "petclinic.config.service" (dict "root" $ "key" "apiGateway")
*/}}
{{- define "petclinic.config.service" -}}
{{- $root := .root -}}
{{- $calls := dict "apiGateway" (list "customersService" "visitsService" "vetsService" "genaiService") "genaiService" (list "customersService" "vetsService") -}}
{{- $targets := list -}}
{{- range (default (list) (get $calls .key)) -}}
{{- if include "petclinic.enabled" (dict "root" $root "key" .) -}}
{{- $targets = append $targets . -}}
{{- end -}}
{{- end -}}
server:
  port: {{ include "petclinic.port" . }}
  {{- if eq .key "apiGateway" }}
  compression:
    enabled: true
    mime-types: application/json,text/css,application/javascript
    min-response-size: 2048
  {{- end }}
{{- if eq .key "vetsService" }}
vets:
  cache:
    ttl: 60
    heap-size: 100
{{- end }}
{{- if or $targets (has .key (list "apiGateway" "adminServer")) }}
spring:
  {{- if eq .key "apiGateway" }}
  # Internationalization
  messages:
    basename: messages/messages
  {{- end }}
  {{- if eq .key "adminServer" }}
  # The services register themselves
  boot:
    admin:
      discovery:
        enabled: false
  {{- end }}
  {{- with $targets }}
  cloud:
    discovery:
      client:
        simple:
          instances:
            {{- range . }}
            {{ kebabcase . }}:
              - uri: http://{{ kebabcase . }}:{{ include "petclinic.port" (dict "root" $root "key" .) }}
            {{- end }}
  {{- end }}
{{- end }}
{{- end -}}

{{/*
Checksum of the configuration of a service, in an annotation of its pods: they are
replaced when it changes.
Usage: include "petclinic.config.checksum" (dict "root" $ "key" "apiGateway")
*/}}
{{- define "petclinic.config.checksum" -}}
{{- printf "%s\n---\n%s" (include "petclinic.config.shared" .root) (include "petclinic.config.service" .) | sha256sum -}}
{{- end -}}
