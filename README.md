# Payment Service: secure AWS delivery sample

This Java 21 / Spring Boot application demonstrates a secure CI-to-GitOps delivery path for EKS. The API is an **in-memory demo only**: it does not move money, persist data, or implement a real payment processor. Replace the storage and business logic before any production use.

## Run and test locally

```shell
mvn spring-boot:run
mvn verify
```

Create a demo payment:

```shell
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -d '{"amount":12.50,"currency":"USD"}'
```

The API responds with a generated ID and `RECEIVED` status. Retrieve it with `GET /api/payments/{id}`. Health probes are at `/actuator/health/liveness` and `/actuator/health/readiness`; Prometheus metrics are at `/actuator/prometheus`.

## Delivery stages

### 1. Developer laptop and pull request gate

`.pre-commit-config.yaml` blocks commits containing detected secrets using Gitleaks. The PR workflow runs unit/API tests with a JaCoCo line-coverage minimum of 80%, SonarQube analysis/quality-gate evaluation, Gitleaks, and GitHub dependency review. Protect `main` with required status checks and at least one peer approval. Configure `SONAR_HOST_URL` and `SONAR_TOKEN` as repository secrets and configure the SonarQube quality gate for security analysis and coverage.

**தமிழ்:** உள்ளூர் commit-இல் Gitleaks ரகசியங்களைத் தடுக்கிறது. Pull Request-இல் tests, 80% line coverage, SonarQube, secret scan, dependency review ஆகியவை இயங்கும். `main` branch-க்கு required checks மற்றும் குறைந்தது ஒரு peer approval அமைக்கவும்.

### 2. OIDC, distroless image, and ECR

On a push to `main`, `ci-build.yml` tests and packages the app, assumes the AWS role through GitHub OIDC, builds a non-root distroless image, fails on detected CRITICAL Trivy vulnerabilities, and pushes the image tagged with the full Git SHA. Create the ECR repository with immutable tags and configure registry/repository scanning.

Create the GitHub OIDC provider and IAM role from `deploy/aws/github-actions-ecr-trust-policy.json` and `deploy/aws/github-actions-ecr-policy.json`. Replace `ORG`, `REPOSITORY`, account ID, and region values. Set repository variables `AWS_ROLE_ARN`, `AWS_REGION`, `ECR_REPOSITORY`; no static AWS keys are needed.

**தமிழ்:** `main`-க்கு merge ஆனதும் GitHub OIDC தற்காலிக AWS அனுமதியைப் பெறுகிறது. Distroless image உருவாக்கி, Trivy CRITICAL CVE-களைச் சரிபார்த்து, மாற்ற முடியாத commit-SHA tag-உடன் ECR-க்கு push செய்கிறது.

### 3. GitOps and staging

`gitops/` contains the sample GitOps repository contents. Copy it into a **separate** Git repository and update the Argo CD `repoURL` values. Configure repository variable `GITOPS_REPOSITORY` as `ORG/REPOSITORY` and secret `GITOPS_TOKEN` with permission to open pull requests there. The image pipeline opens a staging-values PR; enable auto-merge with required checks in that GitOps repository if staging updates should merge automatically. Argo CD syncs staging from the merged GitOps state.

Run API and integration checks against staging before promoting. The sample promotion workflow is manually triggered with a verified 40-character commit SHA and opens a production GitOps PR; configure the `staging-verified` GitHub Environment and production branch protection/reviewers.

**தமிழ்:** தனி GitOps repository-யில் உள்ள staging values-ஐ CI pull request மூலம் மாற்றுகிறது. Merge செய்யப்பட்ட மாற்றத்தை Argo CD staging EKS-க்கு deploy செய்கிறது. Staging சோதனைகள் வெற்றிபெற்ற பின்னர், சரிபார்க்கப்பட்ட SHA-ஐக் கொண்டு production promotion workflow-ஐ இயக்கி, production approval தேவைப்படும் PR உருவாக்கவும்.

### 4. Production canary and runtime secrets

The Helm chart uses Argo Rollouts with ALB weighted routing (10%, analysis, 50%, analysis, then 100%), readiness/liveness probes, resource limits, and a non-root/read-only-root-filesystem security context. Verify the AWS Load Balancer Controller and Argo Rollouts versions support the ALB traffic-routing integration and install their CRDs before syncing the chart.

The chart's `ExternalSecret` reads a JSON object from AWS Secrets Manager (for example `payment-service/production`) into Kubernetes Secret `payment-runtime-secrets`. Apply `deploy/aws/external-secrets-secret-store.yaml` in each workload namespace and configure the External Secrets Operator ServiceAccount using `deploy/aws/external-secrets-service-account.yaml` (or equivalent Helm values). The supplied `external-secrets-eks-trust-policy.json` and read policy are templates: replace the EKS OIDC ID, account, region, KMS key, and secret ARNs. Keep database schema changes backward-compatible with an expand/contract migration.

**தமிழ்:** Argo Rollouts ALB வழியாக முதலில் 10% canary traffic-ஐ அனுப்பி metrics சரிபார்க்கிறது; பின்னர் 50%, இறுதியில் 100%-ஆக உயர்த்துகிறது. External Secrets Operator, AWS Secrets Manager-லிருந்து runtime secrets-ஐ IRSA மூலம் பெறுகிறது. Database மாற்றங்களுக்கு backward-compatible expand/contract முறையைப் பயன்படுத்தவும்.

### 5. Prometheus rollback and logs

`AnalysisTemplate` checks the canary 5xx rate and fails analysis when it exceeds 2%; Argo Rollouts then aborts and routes traffic back to stable. The `ServiceMonitor` scrapes the app's Prometheus endpoint. Configure Prometheus Operator to select this ServiceMonitor (`release: prometheus`) and confirm the scrape labels match the query. `abortScaleDownDelaySeconds` retains the failed ReplicaSet temporarily for investigation.

Install and configure Slack notifications for Argo Rollouts analysis failures. Install Fluent Bit and configure Elasticsearch/Kibana (or your approved log platform) separately; credentials and cluster-specific settings are deliberately not embedded in this sample.

**தமிழ்:** Canary 5xx பிழை விகிதம் 2%-ஐ மீறினால் Analysis தோல்வியடைந்து Rollout தானாக abort செய்து stable version-க்கு traffic-ஐத் திருப்பும். Prometheus metrics-ஐச் சேகரிக்கும்; Slack alerts மற்றும் Fluent Bit → Elasticsearch/Kibana அமைப்புகளை உங்கள் cluster-இல் தனியாக configure செய்யவும்.

## Before using this sample

- Replace all `123456789012`, `ORG`, `REPOSITORY`, host, certificate, KMS, and OIDC placeholders.
- Enable GitHub branch protection, required reviews/checks, and immutable ECR tags.
- Install EKS prerequisites: AWS Load Balancer Controller, Argo CD, Argo Rollouts, External Secrets Operator, Prometheus Operator, and any logging/alerting components.
- Create scoped IAM roles/policies, Secrets Manager entries, and KMS permissions for each environment.
- Configure SonarQube, staging API/integration checks, production approvals, and GitOps auto-merge policy.
- Implement durable, idempotent payment processing and database migrations before treating this demo as a real service.
