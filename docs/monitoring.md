# AtlasMatch Monitoring

## Monitoring TODO

### 01 — Spring Boot Actuator + Prometheus Metrics

* [ ] Add Spring Boot Actuator
* [ ] Add Micrometer Prometheus registry
* [ ] Configure Actuator
* [ ] Expose `/actuator/health`
* [ ] Expose `/actuator/prometheus`
* [ ] Verify Prometheus metrics are returned
* [ ] Test the endpoint with `curl`
* [ ] Verify the API still starts correctly

↓

### 02 — Prometheus Configuration

* [ ] Create `monitoring/prometheus/prometheus.yml`
* [ ] Configure scrape interval
* [ ] Add Atlas API as a scrape target
* [ ] Add Prometheus to Docker Compose
* [ ] Start Prometheus
* [ ] Verify Prometheus is reachable
* [ ] Verify Atlas API target is `UP`

↓

### 03 — PostgreSQL Exporter

* [ ] Add PostgreSQL exporter
* [ ] Configure PostgreSQL connection
* [ ] Add exporter to Docker Compose
* [ ] Configure Prometheus to scrape the exporter
* [ ] Verify PostgreSQL metrics
* [ ] Monitor database connections
* [ ] Monitor database activity
* [ ] Monitor database size

↓

### 04 — Docker / cAdvisor

* [x] Add cAdvisor
* [x] Configure cAdvisor in Docker Compose
* [x] Configure Prometheus to scrape cAdvisor
* [x] Monitor container CPU
* [x] Monitor container memory
* [x] Monitor container network
* [x] Monitor container status

↓

### 05 — Grafana

* [x] Add Grafana to Docker Compose
* [x] Configure persistent Grafana storage
* [x] Start Grafana
* [x] Verify Grafana is reachable
* [x] Configure administrator credentials

↓

### 06 — Grafana → Prometheus

* [ ] Add Prometheus as a Grafana data source
* [ ] Configure the Prometheus URL
* [ ] Test the connection
* [ ] Run a basic PromQL query
* [ ] Verify Grafana receives Prometheus metrics

↓

### 07 — Custom Grafana Dashboards

* [ ] Create AtlasMatch monitoring dashboard
* [ ] Add API availability panel
* [ ] Add HTTP requests/second panel
* [ ] Add 4xx error panel
* [ ] Add 5xx error panel
* [ ] Add response latency panel
* [ ] Add JVM memory panel
* [ ] Add CPU usage panel
* [ ] Add PostgreSQL panels
* [ ] Add Docker/container panels

↓

### 08 — Alert Rules

* [ ] Create API-down alert
* [ ] Create high 5xx error-rate alert
* [ ] Create high response-latency alert
* [ ] Create high CPU alert
* [ ] Create high memory alert
* [ ] Create PostgreSQL-down alert
* [ ] Create container-down alert
* [ ] Test alert conditions

↓

### 09 — Alert Notifications

* [ ] Configure Grafana alerting
* [ ] Configure notification channels
* [ ] Configure contact points
* [ ] Configure notification policies
* [ ] Test alert delivery
* [ ] Test recovery notifications

↓

### 10 — Grafana Security

* [ ] Change default Grafana credentials
* [ ] Configure strong authentication
* [ ] Restrict Grafana access
* [ ] Configure HTTPS for production
* [ ] Keep Prometheus internal
* [ ] Keep PostgreSQL internal
* [ ] Protect monitoring credentials
* [ ] Use environment variables/secrets
* [ ] Test unauthorized access
* [ ] Verify only authorized users can access Grafana
