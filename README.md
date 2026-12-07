# AWS DevSecOps: Secure Payment Service Delivery

**Java 21 | Spring Boot | GitHub Actions | AWS EKS | GitOps | Argo CD | Argo Rollouts**

## 1. Project Overview

This project demonstrates an end-to-end **DevSecOps CI/CD architecture on AWS** using GitHub Actions, AWS OIDC, Amazon ECR, Amazon EKS, GitOps, and Progressive Delivery.

The sample implements a secure CI-to-GitOps delivery workflow with automated security scanning, immutable container images, Canary deployments, monitoring, and automated rollback.

> **Important:** This is an in-memory payment API demonstration only. It does not process real payments, persist transactions, or integrate with a payment gateway. Production use requires durable storage, idempotent payment processing, and proper business logic.

### Key Objectives

| Objective | Implementation |
|---|---|
| Shift-Left Security | Gitleaks, SonarQube, Dependency Review |
| Code Quality | Unit Tests, JaCoCo, SonarQube |
| Secure AWS Authentication | GitHub OIDC + AWS IAM |
| Container Security | Distroless Docker + Trivy |
| Image Management | Amazon ECR + Immutable SHA Tags |
| GitOps Deployment | Argo CD + Helm |
| Progressive Delivery | Argo Rollouts + AWS ALB |
| Runtime Secrets | External Secrets Operator + AWS Secrets Manager |
| Monitoring | Prometheus |
| Automated Rollback | Argo Rollouts Analysis |
| Logging | Fluent Bit + Elasticsearch + Kibana |
| Notifications | Slack |

## 2. End-to-End Architecture

```text
Developer Laptop
       |
       v
Feature Branch
       |
       v
Gitleaks Pre-commit
       |
       v
GitHub Pull Request
       |
       v
+-----------------------------+
| GitHub Actions - PR Checks  |
|                             |
| Gitleaks                    |
| Unit Tests + JaCoCo         |
| SonarQube Quality Gate      |
| Dependency Review           |
+-----------------------------+
       |
       v
Peer Approval
       |
       v
Merge to Main
       |
       v
GitHub Actions - CI
       |
       v
AWS OIDC Authentication
       |
       v
AWS STS Temporary Credentials
       |
       v
Docker Multi-stage Build
       |
       v
Trivy Container Scan
       |
       v
Amazon ECR
(Immutable Git SHA Image)
       |
       v
GitOps Repository
       |
       v
Staging Values PR
       |
       v
Argo CD
       |
       v
Staging EKS
       |
       v
Integration / API Tests
       |
       v
Production Approval
       |
       v
Production GitOps PR
       |
       v
Argo CD + Helm
       |
       v
Argo Rollouts
       |
       v
AWS Application Load Balancer
       |
       +----------------------+
       |                      |
       v                      v
  Stable v1              Canary v2
  90% Traffic             10% Traffic
       |                      |
       +----------+-----------+
                  |
                  v
              Prometheus
                  |
                  v
          Argo Rollouts Analysis
                  |
          +-------+-------+
          |               |
          v               v
       Success          Failure
          |               |
          v               v
     100% New       Automatic Rollback
      Version         to Stable v1
```

## 3. Delivery Pipeline – Step-by-Step

| Step | Phase | Tools | Responsibility |
|---|---|---|---|
| 1 | Developer | Git, Gitleaks | Scan secrets before committing code |
| 2 | PR Validation | GitHub Actions | Run automated validation |
| 3 | Code Quality | SonarQube, JaCoCo | SAST, code quality and 80% minimum line coverage |
| 4 | Dependency Security | GitHub Dependency Review | Detect vulnerable dependencies |
| 5 | Approval | GitHub Branch Protection | Require peer approval before merging |
| 6 | Authentication | GitHub OIDC, AWS STS | Obtain temporary AWS credentials |
| 7 | Container Build | Docker, Distroless | Build hardened application image |
| 8 | Image Security | Trivy | Block detected CRITICAL vulnerabilities |
| 9 | Image Registry | Amazon ECR | Store immutable Git SHA-tagged images |
| 10 | GitOps | GitHub, Helm | Update environment configuration through PRs |
| 11 | Deployment | Argo CD, EKS | Deploy application from GitOps repository |
| 12 | Canary | Argo Rollouts, AWS ALB | Gradually shift production traffic |
| 13 | Runtime Security | ESO, Secrets Manager | Deliver application secrets securely |
| 14 | Monitoring | Prometheus | Monitor application metrics |
| 15 | Rollback | Argo Rollouts | Automatically abort failed deployments |
| 16 | Observability | Fluent Bit, ELK, Slack | Centralize logs and deployment notifications |

## 4. Phase 1 – Developer and Pull Request Security

### Developer Laptop

Use Gitleaks with pre-commit hooks to detect hardcoded credentials before code is committed.

**Configuration:** `.pre-commit-config.yaml`

| Security Check | Purpose |
|---|---|
| Gitleaks Pre-commit | Prevent committing detected secrets |
| Git Feature Branch | Isolate developer changes |
| Pull Request | Initiate automated validation |

### GitHub Actions – PR Validation

The PR workflow performs:

| Validation | Tool | Expected Result |
|---|---|---|
| Secret Detection | Gitleaks | No detected secrets |
| Unit Testing | JUnit / Maven | All tests pass |
| Code Coverage | JaCoCo | Minimum 80% line coverage |
| Static Analysis | SonarQube | Quality Gate passes |
| Dependency Security | GitHub Dependency Review | No policy-blocking dependencies |
| Peer Review | GitHub Branch Protection | At least one approval |

**தமிழ் விளக்கம்:** Developer code commit செய்வதற்கு முன்பே Gitleaks secrets scan செய்கிறது. PR உருவாக்கியதும் automated tests, code coverage, SonarQube மற்றும் dependency security checks இயங்குகின்றன. அனைத்து checks மற்றும் peer approval வெற்றிபெற்ற பிறகே `main` branch-ல் merge செய்ய வேண்டும்.

## 5. Phase 2 – AWS OIDC and Container Security

After merging into `main`, GitHub Actions starts the image build pipeline.

### Secure AWS Authentication

| Traditional Approach | OIDC Approach |
|---|---|
| Static AWS access keys | Temporary AWS credentials |
| AWS keys stored in GitHub Secrets | GitHub OIDC token |
| Long-lived credentials | Short-lived STS credentials |
| Higher credential exposure risk | Scoped IAM role access |

**Authentication workflow:**

```text
GitHub Actions
      |
      v
GitHub OIDC Token
      |
      v
AWS STS
      |
      v
Assume IAM Role
      |
      v
Temporary Credentials
      |
      v
Amazon ECR
```

### Docker Build and Image Security

| Component | Purpose |
|---|---|
| Multi-stage Docker | Reduce final image size |
| Distroless | Minimize runtime attack surface |
| Non-root User | Run application without root privileges |
| Trivy | Scan image vulnerabilities |
| Amazon ECR | Store container images |
| Git Commit SHA | Identify exact source revision |
| ECR Tag Immutability | Prevent overwriting existing tags |
| AWS Inspector | Continuous image vulnerability assessment |

**Example image tag:**

```text
123456789012.dkr.ecr.ap-south-1.amazonaws.com/
payment-service:<full-git-commit-sha>
```

**தமிழ் விளக்கம்:** GitHub Actions AWS OIDC மூலம் temporary credentials பெறுகிறது. Docker image உருவாக்கி Trivy மூலம் scan செய்கிறது. பாதுகாப்பு சோதனை வெற்றிபெற்ற image மட்டும் Git commit SHA tag உடன் Amazon ECR-க்கு push செய்யப்படுகிறது.

## 6. Phase 3 – GitOps and Staging Deployment

The GitOps repository is maintained separately from the application repository.

### GitOps Workflow

| Stage | Action |
|---|---|
| Application CI | Builds and scans the Docker image |
| Amazon ECR | Stores the verified image |
| Staging PR | Updates staging image SHA |
| GitOps Repository | Maintains desired environment state |
| Argo CD | Detects Git changes |
| Helm | Renders Kubernetes manifests |
| Staging EKS | Runs the application |
| Integration Tests | Validates application behavior |

### Repository Structure

```text
gitops/
│
├── helm/
│   └── payment-service/
│       ├── Chart.yaml
│       ├── values.yaml
│       └── templates/
│
└── environments/
    ├── staging/
    │   └── values.yaml
    │
    └── production/
        └── values.yaml
```

### Environment Promotion

| Environment | Image Update | Approval |
|---|---|---|
| Staging | Automated PR from CI | Required checks / configured auto-merge |
| Production | Manually triggered promotion workflow | Production approval and PR review |

**தமிழ் விளக்கம்:** CI pipeline staging GitOps values-ஐ புதிய image SHA மூலம் update செய்து PR உருவாக்குகிறது. Merge ஆனதும் Argo CD staging EKS-க்கு deploy செய்கிறது. Integration tests வெற்றிபெற்ற பிறகு production promotion PR உருவாக்கப்படுகிறது.

## 7. Phase 4 – Production Canary Deployment

Production deployment uses Argo Rollouts with AWS Application Load Balancer weighted traffic routing.

### Canary Traffic Strategy

| Deployment Stage | Stable Version | New Canary Version | Action |
|---|---:|---:|---|
| Initial | 100% | 0% | Existing production |
| Stage 1 | 90% | 10% | Initial Canary |
| Stage 2 | 50% | 50% | After successful analysis |
| Stage 3 | 0% | 100% | Promote new version |

### Technology Responsibilities

| Component | Responsibility |
|---|---|
| Argo Rollouts | Manage Canary deployment |
| AWS Load Balancer Controller | Manage ALB integration |
| Application Load Balancer | Route traffic using weighted target groups |
| Kubernetes Services | Separate Stable and Canary workloads |
| Readiness Probe | Check application readiness |
| Liveness Probe | Check application health |
| Resource Limits | Control container resource consumption |

### Runtime Secrets

External Secrets Operator integrates with AWS Secrets Manager.

```text
AWS Secrets Manager
        |
        v
External Secrets Operator
        |
        v
Kubernetes Secret
        |
        v
Payment Service Pod
```

| Component | Purpose |
|---|---|
| AWS Secrets Manager | Store runtime secrets |
| External Secrets Operator | Synchronize secrets |
| IRSA | Provide AWS identity to ESO |
| Kubernetes Secret | Supply secrets to application |

### Database Migration

Use the Expand/Contract pattern for backward-compatible database changes.

| Stage | Description |
|---|---|
| Expand | Add new columns or tables |
| Deploy | Release the updated application |
| Migrate | Move application usage to the new schema |
| Contract | Remove obsolete schema after old versions are retired |

**தமிழ் விளக்கம்:** முதலில் 10% traffic புதிய Canary version-க்கு செல்கிறது. Metrics சரியாக இருந்தால் 50%, பின்னர் 100% ஆக traffic அதிகரிக்கப்படுகிறது. Secrets Manager மூலம் runtime secrets பெறப்படுகின்றன. Database changes backward-compatible ஆக இருக்க வேண்டும்.

## 8. Phase 5 – Monitoring and Automated Rollback

Prometheus monitors application metrics and Argo Rollouts uses AnalysisTemplate to decide whether to promote or abort the deployment.

### Canary Rollback Policy

| Condition | Expected Action |
|---|---|
| 5xx error rate below 2% | Continue analysis |
| 5xx error rate exceeds 2% | Fail analysis |
| Analysis fails | Abort Canary rollout |
| Rollout aborted | Route traffic back to Stable |
| Failed ReplicaSet | Retain temporarily for investigation |

### Observability Stack

| Tool | Responsibility |
|---|---|
| Prometheus | Collect application metrics |
| Argo Rollouts | Evaluate Canary health |
| Slack | Send deployment failure notifications |
| Fluent Bit | Collect and forward container logs |
| Elasticsearch | Store and index logs |
| Kibana | Search and visualize logs |

**தமிழ் விளக்கம்:** புதிய version-ல் 5xx error rate 2%-ஐ மீறினால் Prometheus metrics மூலம் Argo Rollouts failure-ஐ கண்டறிகிறது. Canary deployment abort செய்யப்பட்டு traffic Stable version-க்கு திருப்பப்படுகிறது. Slack-ல் notification கிடைக்கும். Fluent Bit logs-ஐ Elasticsearch-க்கு அனுப்புகிறது.

## 9. Application API Endpoints

The sample application uses Java 21 and Spring Boot.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/payments` | Create demo payment |
| GET | `/api/payments/{id}` | Retrieve demo payment |
| GET | `/actuator/health/liveness` | Kubernetes liveness probe |
| GET | `/actuator/health/readiness` | Kubernetes readiness probe |
| GET | `/actuator/prometheus` | Prometheus metrics |

### Sample API Request

```bash
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -d '{"amount":12.50,"currency":"USD"}'
```

Expected response includes a generated payment ID and `RECEIVED` status.

## 10. Run and Test Locally

### Prerequisites

- Java 21
- Maven
- Docker
- Git

### Run Application

```bash
mvn spring-boot:run
```

### Run Tests

```bash
mvn verify
```

### Verify Health

```bash
curl http://localhost:8080/actuator/health/liveness
```

### Verify Prometheus Metrics

```bash
curl http://localhost:8080/actuator/prometheus
```

## 11. Required AWS and GitHub Configuration

### AWS Prerequisites

| AWS Service / Component | Configuration |
|---|---|
| IAM | GitHub OIDC provider and scoped IAM roles |
| STS | Temporary credential assumption |
| ECR | Image repository with immutable tags |
| Inspector | Container vulnerability assessment |
| EKS | Kubernetes cluster |
| AWS Load Balancer Controller | ALB integration |
| Secrets Manager | Runtime secrets |
| KMS | Encryption permissions |
| IAM OIDC Provider | EKS workload identity for ESO |

### Kubernetes Prerequisites

| Component | Purpose |
|---|---|
| Argo CD | GitOps deployment |
| Argo Rollouts | Canary deployment |
| Helm | Application packaging |
| External Secrets Operator | Runtime secret synchronization |
| Prometheus Operator | Monitoring |
| Fluent Bit | Log forwarding |
| Elasticsearch + Kibana | Centralized logging |

### GitHub Repository Configuration

| Type | Variable / Secret | Purpose |
|---|---|---|
| Variable | `AWS_ROLE_ARN` | IAM role for OIDC |
| Variable | `AWS_REGION` | AWS deployment region |
| Variable | `ECR_REPOSITORY` | ECR repository name |
| Variable | `GITOPS_REPOSITORY` | GitOps repository |
| Secret | `GITOPS_TOKEN` | Permission to open GitOps PRs |
| Secret | `SONAR_HOST_URL` | SonarQube endpoint |
| Secret | `SONAR_TOKEN` | SonarQube authentication |

Additional configuration:

- Create the `staging-verified` GitHub Environment.
- Configure production environment approval.
- Enable branch protection and required reviews.
- Configure GitOps auto-merge policy for staging.
- Replace all account, organization, repository, OIDC, certificate, host, KMS and secret ARN placeholders.

## 12. Security and Production Readiness Checklist

| # | Requirement | Status |
|---:|---|---|
| 1 | Gitleaks pre-commit and CI scanning | To configure |
| 2 | SonarQube quality gate | To configure |
| 3 | Minimum 80% JaCoCo line coverage | To verify |
| 4 | GitHub dependency review | To configure |
| 5 | GitHub OIDC with restricted IAM trust | To configure |
| 6 | Distroless non-root container | To verify |
| 7 | Trivy CRITICAL vulnerability gate | To verify |
| 8 | ECR tag immutability | To configure |
| 9 | GitOps repository separation | To configure |
| 10 | Argo CD staging deployment | To configure |
| 11 | Production approval workflow | To configure |
| 12 | Argo Rollouts + ALB traffic routing | To configure |
| 13 | External Secrets Operator + IRSA | To configure |
| 14 | Prometheus analysis and rollback | To verify |
| 15 | Slack notifications | To configure |
| 16 | Fluent Bit centralized logging | To configure |
| 17 | Durable payment storage and idempotency | Not implemented |
| 18 | Production database migration strategy | To implement |

## 13. Key DevSecOps Concepts Demonstrated

| Concept | Implementation |
|---|---|
| Shift-Left Security | Gitleaks, SonarQube, Dependency Review |
| Zero-Trust Authentication | GitHub OIDC + AWS IAM |
| Immutable Artifacts | Git SHA image tags + ECR immutability |
| Defense in Depth | Multiple security scanning layers |
| GitOps | Argo CD + Git repository |
| Progressive Delivery | Argo Rollouts + Canary |
| Blast-Radius Reduction | 10% initial Canary traffic |
| Automated Recovery | Prometheus + Argo Rollouts |
| Secret Management | AWS Secrets Manager + ESO |
| Observability | Prometheus + ELK + Slack |

## 14. Final Summary

This project demonstrates how to implement a secure and automated software delivery platform on AWS.

The pipeline begins with developer-side secret detection and PR validation. GitHub Actions then authenticates securely to AWS through OIDC, builds hardened Docker images, scans vulnerabilities, and publishes immutable artifacts to Amazon ECR.

Argo CD manages GitOps-based deployment to EKS, while Argo Rollouts introduces controlled Canary releases through AWS ALB. Prometheus monitors application health and automatically triggers rollback when the configured error threshold is exceeded.

**The main objective is to demonstrate:**

- Secure software development.
- Automated CI/CD.
- Zero-trust AWS authentication.
- GitOps-based Kubernetes delivery.
- Progressive production deployments.
- Automated monitoring and rollback.

**Technologies:** Java 21, Spring Boot, Maven, GitHub Actions, Gitleaks, SonarQube, JaCoCo, Trivy, Docker, AWS IAM, OIDC, STS, ECR, EKS, Helm, Argo CD, Argo Rollouts, AWS ALB, Secrets Manager, External Secrets Operator, Prometheus, Fluent Bit, Elasticsearch, Kibana and Slack.

---

*This is a learning and demonstration project. All AWS infrastructure, IAM permissions, GitHub settings, Kubernetes operators, monitoring integrations and production application controls must be configured and validated before production use.*