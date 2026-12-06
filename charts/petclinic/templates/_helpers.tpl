{{/*
Labels that never change, used by the selectors. "name" is the component: the name of
its resources, e.g. vets-service.
Usage: include "petclinic.selectorLabels" (dict "root" $ "name" "vets-service")
*/}}
{{- define "petclinic.selectorLabels" -}}
app.kubernetes.io/name: {{ .root.Chart.Name | quote }}
app.kubernetes.io/instance: {{ .root.Release.Name | quote }}
app.kubernetes.io/component: {{ .name | quote }}
{{- end -}}

{{/* Labels of a resource. Same usage. */}}
{{- define "petclinic.labels" -}}
{{ include "petclinic.selectorLabels" . }}
app.kubernetes.io/part-of: petclinic
app.kubernetes.io/managed-by: {{ .root.Release.Service | quote }}
helm.sh/chart: {{ printf "%s-%s" .root.Chart.Name .root.Chart.Version | replace "+" "_" | quote }}
{{- end -}}

{{/*
What the images and the configuration repository set, which the values do not change:
the port of each service, the services it waits for before starting (like `depends_on`
in docker-compose.yml), whether it has actuators, uses the database, and runs in a single
pod (the chart does not cluster config-server, Eureka and admin-server). The components of
Spring Cloud are only deployed in the spring-cloud mode.
*/}}
{{- define "petclinic.components" -}}
configServer: { port: 8888, waitFor: [], actuator: false, singleton: true, springCloud: true }
discoveryServer: { port: 8761, waitFor: [configServer], singleton: true, springCloud: true }
customersService: { port: 8081, database: true }
visitsService: { port: 8082, database: true }
vetsService: { port: 8083, database: true }
genaiService: { port: 8084 }
apiGateway: { port: 8080 }
adminServer: { port: 9090, singleton: true }
{{- end -}}

{{/* "true" in the kubernetes-native mode, without config-server and discovery-server. */}}
{{- define "petclinic.native" -}}
{{- if eq .Values.mode "kubernetes-native" -}}true{{- end -}}
{{- end -}}

{{/*
Settings of a service: "defaults" overridden by "services.<key>", then the components
above, in YAML. A single pod for the singletons, and for the services of the database
without MySQL: each pod would have its own HSQLDB database. In the kubernetes-native mode,
config-server and discovery-server are disabled, and the others wait for neither.
Usage: include "petclinic.service" (dict "root" $ "key" "vetsService") | fromYaml
*/}}
{{- define "petclinic.service" -}}
{{- $service := deepCopy .root.Values.defaults -}}
{{- $_ := mustMergeOverwrite $service (deepCopy (default dict (index .root.Values.services .key))) -}}
{{- /* set, not merge: a merge does not overwrite with false or [] */ -}}
{{- $c := index (include "petclinic.components" . | fromYaml) .key -}}
{{- $native := include "petclinic.native" .root -}}
{{- $_ = set $service "port" $c.port -}}
{{- $_ = set $service "waitFor" (ternary $c.waitFor (ternary (list) (list "configServer" "discoveryServer") (eq $native "true")) (hasKey $c "waitFor")) -}}
{{- $_ = set $service "actuator" (ternary $c.actuator true (hasKey $c "actuator")) -}}
{{- $_ = set $service "database" (default false $c.database) -}}
{{- $_ = set $service "singleton" (default false $c.singleton) -}}
{{- if and $native $c.springCloud -}}
{{- $_ = set $service "enabled" false -}}
{{- end -}}
{{- if or $service.singleton (and $service.database (not .root.Values.mysql.enabled)) -}}
{{- $_ = set $service "replicas" 1 -}}
{{- end -}}
{{- toYaml $service -}}
{{- end -}}

{{/*
The keys of the services, e.g. vetsService, sorted.
Usage: range (include "petclinic.keys" . | fromYamlArray)
*/}}
{{- define "petclinic.keys" -}}
{{- include "petclinic.components" . | fromYaml | keys | sortAlpha | toYaml -}}
{{- end -}}

{{/*
Port of a service.
Usage: include "petclinic.port" (dict "root" $ "key" "apiGateway")
*/}}
{{- define "petclinic.port" -}}
{{- (index (include "petclinic.components" .root | fromYaml) .key).port -}}
{{- end -}}

{{/*
Refuses the settings that would silently misbehave.
Usage: include "petclinic.validate" (dict "root" $ "key" "vetsService" "service" $service "waitFor" $waitFor)
*/}}
{{- define "petclinic.validate" -}}
{{- range .waitFor -}}
{{- if not (include "petclinic.service" (dict "root" $.root "key" .) | fromYaml).enabled -}}
{{- fail (printf "services.%s would wait forever for %s, which is disabled" $.key .) -}}
{{- end -}}
{{- end -}}
{{- /* It would start, but the chatbot would only answer that it is unavailable */}}
{{- if and (eq .key "genaiService") (not (or .root.Values.genai.openaiApiKey .root.Values.genai.existingSecret)) -}}
{{- fail "services.genaiService.enabled requires genai.openaiApiKey or genai.existingSecret" -}}
{{- end -}}
{{- /* Spring would serve the actuators on the port of the traffic, through the gateway */}}
{{- if and .service.actuator (eq (int .service.port) (int .root.Values.managementPort)) -}}
{{- fail (printf "managementPort %v is the port of services.%s: choose another one" .root.Values.managementPort .key) -}}
{{- end -}}
{{- end -}}

{{/* "true" when the chart deploys MySQL itself. */}}
{{- define "petclinic.mysql.deployed" -}}
{{- if and .Values.mysql.enabled (not .Values.mysql.host) -}}true{{- end -}}
{{- end -}}

{{- define "petclinic.mysql.secretName" -}}
{{- default "petclinic-mysql" .Values.mysql.existingSecret -}}
{{- end -}}

{{- define "petclinic.genai.secretName" -}}
{{- default "petclinic-genai" .Values.genai.existingSecret -}}
{{- end -}}

{{/*
"true" when the service is deployed, from "defaults" and "services.<key>".
Usage: include "petclinic.enabled" (dict "root" $ "key" "apiGateway")
*/}}
{{- define "petclinic.enabled" -}}
{{- if (include "petclinic.service" . | fromYaml).enabled -}}true{{- end -}}
{{- end -}}
