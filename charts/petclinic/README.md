# petclinic

Spring PetClinic Microservices on Kubernetes, with the architecture of its docker-compose.yml.

![Version: 0.1.0](https://img.shields.io/badge/Version-0.1.0-informational?style=flat-square) ![AppVersion: 4.1.2](https://img.shields.io/badge/AppVersion-4.1.2-informational?style=flat-square)

The chart moves the containers of `docker-compose.yml` into a cluster, without replacing
them by features of Kubernetes: Eureka still does the discovery, and Config Server still
serves the configuration. The images are the published ones, unmodified: `latest` by
default, like `docker-compose.yml`. The chart requires PetClinic 4 (Spring Boot 4).

```
Ingress (optional) ──► api-gateway ──► customers, visits, vets, genai (optional)
                            │                      │
                            └──────────┬───────────┘
                         discovery-server (Eureka) ◄── admin-server
                         config-server ──► configuration repository (GitHub)
```

| Container of `docker-compose.yml` | In the chart |
|---|---|
| config-server, discovery-server, customers, visits, vets, api-gateway, admin-server | Deployed |
| genai-service | `services.genaiService.enabled` (it needs an OpenAI key) |
| tracing-server | `zipkin.enabled` |
| prometheus-server | `prometheus.enabled`, scraping every pod through the headless Services `<name>-metrics` |
| grafana-server | `grafana.enabled`, with `prometheus.enabled` |

MySQL is not in `docker-compose.yml`, but PetClinic supports it: see `mysql.enabled`.

## Install

```sh
# From the root of the repository
helm install petclinic ./charts/petclinic --namespace petclinic --create-namespace
kubectl port-forward -n petclinic svc/api-gateway 8080:8080   # http://localhost:8080
helm test petclinic -n petclinic
```

Nothing else is required: no CRD, no operator, no storage, no right on the API of
Kubernetes. config-server needs to reach GitHub, or the repository set in
`configRepository.uri`.

Tested with `helm test`, under the `restricted` Pod Security Standard:

| Distribution | Kubernetes | Configuration |
|---|---|---|
| kind | 1.34 | Default; whole `docker-compose.yml` with MySQL, 2 pods of customers and vets, and a Traefik Ingress |
| kubeadm, Cilium, Longhorn | 1.35 | Whole `docker-compose.yml` with MySQL deployed or external, 2 pods of customers and vets, a Traefik Ingress over HTTPS |

## Examples

With a pinned release of PetClinic, instead of `latest`:

```yaml
image:
  tag: 4.1.2
```

With `latest`, the pods only pull a new release when they are recreated:

```sh
kubectl rollout restart deployment -n petclinic
```

With an Ingress over HTTPS:

```yaml
ingress:
  enabled: true
  className: traefik
  host: petclinic.example.com
  annotations:
    cert-manager.io/cluster-issuer: my-issuer
  tlsSecretName: petclinic-tls
```

With MySQL, deployed by the chart, and two pods of vets-service. The Secret has the keys
`password` and `root-password`:

```yaml
mysql:
  enabled: true
  existingSecret: my-mysql
services:
  vetsService:
    replicas: 2
```

On the command line, give the passwords with `--set-string`: `--set` reads `123456` as a
number and `y` as a boolean, which the chart refuses.

```sh
helm install petclinic ./charts/petclinic -n petclinic --create-namespace \
  --set mysql.enabled=true --set-string mysql.password=123456,mysql.rootPassword=654321
```

With genai-service, its OpenAI key in a Secret created from `$OPENAI_API_KEY`:

```sh
kubectl create namespace petclinic
kubectl create secret generic my-openai -n petclinic --from-literal=OPENAI_API_KEY="$OPENAI_API_KEY"
helm install petclinic ./charts/petclinic -n petclinic \
  --set services.genaiService.enabled=true --set genai.existingSecret=my-openai
```

With the whole `docker-compose.yml`:

```yaml
services:
  genaiService:
    enabled: true
genai:
  existingSecret: my-openai # key OPENAI_API_KEY
zipkin:
  enabled: true
prometheus:
  enabled: true
grafana:
  enabled: true
```

## Uninstall

```sh
helm uninstall petclinic -n petclinic
```

The volume of the MySQL deployed by the chart is kept, with its data: a new install uses
it again. To delete the data, delete the PersistentVolumeClaim. With a storage class whose
reclaim policy is `Retain`, such as the default one of Longhorn, the PersistentVolume and
its data are still kept: delete it too, then the volume in the storage (e.g. Longhorn).

```sh
kubectl delete pvc data-mysql-0 -n petclinic
kubectl get pv | grep petclinic/data-mysql-0   # with Retain: kubectl delete pv <name>
```

## Limits

- **One release per namespace.** The images and the configuration repository expect the
  names of `docker-compose.yml` (`config-server`, `discovery-server`...).
- **Data in memory by default.** Each pod has its own HSQLDB database: it is lost when the
  pod restarts, so customers, visits and vets run a single pod without MySQL.
- **Configuration read from GitHub when the pods start.** The `main` branch can change
  without the images: set `configRepository.label` to a commit to pin it.
- **One pod of config-server, discovery-server and admin-server**, whatever `replicas`.
  The chart does not cluster them, nor MySQL: the other services only survive the loss of
  a node with `replicas` of 2 or more.
- **Pods are added and removed slowly.** Eureka and its clients cache the list of pods, up to
  95 seconds: the gateway only sends requests to a new pod after that, and goes on sending
  some to a stopped one, where they fail. A rollout or a scale down therefore loses
  requests for up to 95 seconds: all of them with a single pod, a part with 2 or more.
- **Not protected.** Like PetClinic itself: no login, not even on Eureka, admin-server and
  Grafana. Only expose api-gateway.

## Troubleshooting

**config-server stays `0/1`, the other pods in `Init`.** config-server is only ready when it
can read the configuration repository, and the other services wait for it. Its logs give the
cause: an unreachable repository (no access to GitHub, wrong `configRepository.uri`) or an
unknown branch, tag or commit (`configRepository.label`).

```sh
kubectl logs deploy/config-server
```

**A service stays in `Init`, its container `wait-for-mysql` repeats `waiting for <host>:<port>`.**
MySQL does not accept connections: mysql-0 is still starting, or `mysql.host` and
`mysql.port` do not reach the external server.

**A service in `CrashLoopBackOff` with MySQL.** Once the port of MySQL is open, the
services connect at once and stop on an error, which their logs give, e.g. a wrong password:

```sh
kubectl logs deploy/customers-service --previous | grep -m1 "Access denied"
```

**`Fatal glibc error: CPU does not support x86-64-v2` in mysql-0.** The default image of
MySQL is built on Oracle Linux 9, which needs a CPU of the x86-64-v2 level. Some virtual
machines expose an older model, like `qemu64`, the default of Proxmox with Terraform. Give
them a newer CPU type (e.g. `x86-64-v2-AES` or `host` on Proxmox), or use an image built on
Oracle Linux 8. It is frozen at MySQL 8.4.0, without security updates:

```yaml
mysql:
  image: docker.io/library/mysql:8.4.0-oraclelinux8
```

## Values

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| configRepository.label | string | `""` | Branch, tag or commit of the repository. Defaults to `main`. |
| configRepository.uri | string | `""` | Git repository read by config-server. Defaults to the one set in its image (spring-petclinic-microservices-config, on GitHub). |
| defaults | object | `{"enabled":true,"env":[],"javaOptions":"-XX:MaxRAMPercentage=50","replicas":1,"resources":{"limits":{"memory":"768Mi"},"requests":{"cpu":"100m","memory":"768Mi"}}}` | Settings of every service. Each of them can be overridden in `services.<name>`. |
| defaults.enabled | bool | `true` | Whether the service is deployed. |
| defaults.env | list | `[]` | Extra environment variables of the container (list of EnvVar). |
| defaults.javaOptions | string | `"-XX:MaxRAMPercentage=50"` | Options of the JVM, in `JAVA_TOOL_OPTIONS`. The heap takes half of the memory limit: the other half holds the threads, the classes and the buffers. |
| defaults.replicas | int | `1` | Number of pods. config-server, discovery-server and admin-server always run one pod, and so do customers, visits and vets without MySQL: each pod would have its own HSQLDB database. |
| defaults.resources | object | `{"limits":{"memory":"768Mi"},"requests":{"cpu":"100m","memory":"768Mi"}}` | Resources of the container. The memory limit sizes the heap of the JVM: without it, the JVM would size it from the memory of the node. The 512M of docker-compose.yml are not enough under load. The request equals the limit, so that the nodes are not overcommitted. No CPU limit: the JVM takes more while it starts. |
| genai.existingSecret | string | `""` | Existing Secret with the key `OPENAI_API_KEY`, used instead of `genai.openaiApiKey`. |
| genai.openaiApiKey | string | `""` | OpenAI key of genai-service, stored in a Secret. |
| grafana.enabled | bool | `false` | Whether Grafana (grafana-server) is deployed, with the PetClinic dashboard. As in PetClinic, everybody is administrator without login: do not expose it. |
| grafana.image | string | `"docker.io/grafana/grafana:11.4.0"` | Image of Grafana. |
| grafana.resources | object | `{"limits":{"memory":"256Mi"},"requests":{"cpu":"50m","memory":"256Mi"}}` | Resources of Grafana. |
| image.pullPolicy | string | `""` | Pull policy of the PetClinic images. When empty, the one of Kubernetes: `Always` for `latest`, `IfNotPresent` for the other tags. |
| image.registry | string | `"docker.io"` | Registry that hosts the PetClinic images. |
| image.repositoryPrefix | string | `"springcommunity/spring-petclinic-"` | Prefix of the image names, followed by the name of the service. |
| image.tag | string | `"latest"` | Tag of the PetClinic images, common to all the services: `latest`, like docker-compose.yml, or a release such as `4.1.2` to pin it. The chart requires Spring Boot 4, i.e. 4.0.0 or later. |
| imagePullSecrets | list | `[]` | Secrets used to pull the images, e.g. `[{name: my-registry}]`. |
| ingress.annotations | object | `{}` | Annotations of the Ingress. |
| ingress.className | string | `""` | Class of the Ingress. Defaults to the one of the cluster. |
| ingress.enabled | bool | `false` | Whether the application (the api-gateway service) is exposed by an Ingress. |
| ingress.host | string | `"petclinic.local"` | Host name of the application. |
| ingress.tlsSecretName | string | `""` | Secret of the TLS certificate. HTTP only when empty. |
| managementPort | int | `8090` | Port of the actuators. It differs from the ports of the services: the gateway would otherwise expose them (environment, heap dump...) to its users. It is only in the headless Services `<name>-metrics`, scraped by Prometheus, never opened outside the cluster. |
| mysql.enabled | bool | `false` | Whether MySQL is used. Otherwise, each pod has its own HSQLDB database, in memory. |
| mysql.existingSecret | string | `""` | Existing Secret with the keys `password` and, for the MySQL deployed by the chart, `root-password`. Used instead of the two passwords. |
| mysql.host | string | `""` | Host of an existing server. When empty, the chart deploys MySQL (one pod). |
| mysql.image | string | `"docker.io/library/mysql:8.4"` | Image of the MySQL deployed by the chart. |
| mysql.jdbcParameters | string | `"allowPublicKeyRetrieval=true&useSSL=false"` | Parameters of the JDBC URL. |
| mysql.password | string | `""` | Password of the user, stored in a Secret. |
| mysql.persistence.size | string | `"2Gi"` | Size of the volume. It is kept when the chart is uninstalled. |
| mysql.persistence.storageClassName | string | `""` | Storage class of the volume. Defaults to the one of the cluster. |
| mysql.port | int | `3306` | Port of the MySQL server. |
| mysql.resources | object | `{"limits":{"memory":"768Mi"},"requests":{"cpu":"500m","memory":"768Mi"}}` | Resources of the MySQL deployed by the chart. |
| mysql.rootPassword | string | `""` | Password of root, only for the MySQL deployed by the chart. |
| mysql.username | string | `"petclinic"` | User of the services. It must have all the privileges on the `petclinic` database, whose name is set in the images. |
| podSecurityContext | object | `{"runAsGroup":1000,"runAsNonRoot":true,"runAsUser":1000,"seccompProfile":{"type":"RuntimeDefault"}}` | Security context of the PetClinic pods. Set it to `null` to remove it from every pod, including the optional components, and let the platform choose the user. |
| prometheus.enabled | bool | `false` | Whether Prometheus (prometheus-server) is deployed, without persistence. |
| prometheus.image | string | `"docker.io/prom/prometheus:v3.1.0"` | Image of Prometheus. |
| prometheus.resources | object | `{"limits":{"memory":"256Mi"},"requests":{"cpu":"50m","memory":"256Mi"}}` | Resources of Prometheus. |
| services | object | `{"adminServer":{},"apiGateway":{},"configServer":{},"customersService":{},"discoveryServer":{},"genaiService":{"enabled":false},"vetsService":{},"visitsService":{}}` | The services of docker-compose.yml, in camelCase: `vetsService` deploys vets-service. Their ports and dependencies are set by the images: they are not values. |
| test.image | string | `"docker.io/curlimages/curl:8.17.0"` | Image used by `helm test`. |
| zipkin.enabled | bool | `false` | Whether Zipkin (tracing-server) is deployed. Otherwise, tracing is disabled. |
| zipkin.image | string | `"docker.io/openzipkin/zipkin:3.6.1"` | Image of Zipkin. |
| zipkin.javaOptions | string | `"-XX:MaxRAMPercentage=60 -XX:+ExitOnOutOfMemoryError"` | Options of the JVM, in `JAVA_OPTS`. They replace those of the image, whose heap of 160m is filled by the traces in a few minutes under load. |
| zipkin.maxSpans | int | `100000` | Number of spans kept in memory. The oldest traces are dropped beyond it. Raise it with the memory limit. |
| zipkin.resources | object | `{"limits":{"memory":"512Mi"},"requests":{"cpu":"100m","memory":"512Mi"}}` | Resources of Zipkin. |

## Development

```sh
docker run --rm -v "$PWD":/apps helmunittest/helm-unittest:3.19.0-1.0.3 .   # unit tests
docker run --rm -v "$PWD":/helm-docs jnorwood/helm-docs:v1.14.2             # README.md
```

Edit `README.md.gotmpl`, not `README.md`.

The pull requests are linted by chart-testing, and the chart is installed on a kind cluster
and checked with `helm test` (`.github/workflows/helm-kind-test.yml`). To lint it locally:

```sh
cd ../.. && docker run --rm -v "$PWD":/repo -w /repo quay.io/helmpack/chart-testing:v3.12.0 ct lint --target-branch main --chart-dirs charts --check-version-increment=false --validate-maintainers=false
```
