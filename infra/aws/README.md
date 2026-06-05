# Deploy the backend to AWS (EC2 + docker-compose)

Hosts the 4 services + Redis + Caddy on **one EC2 instance** running `infra/docker-compose.yml`.
DB stays on **Supabase**, frontend on **Vercel** (unchanged). Terraform provisions the VM, Elastic IP,
security group, and a **budget alarm**.

> ⚠️ **Cost reality.** The AWS new-account "$200" is **credits** (≈ $100 at signup + ≈ $100 from
> activities) on the 6-month Free plan. After 6 months or once credits run out, AWS **bills your
> card**. A t3.medium runs ≈ $30/mo + EIP/EBS. The budget alarm + `terraform destroy` are your
> guardrails. Oracle Always-Free (the original plan) is free *forever* if you prefer.

## 1. Claim the AWS account + credits (you, in a browser — can't be automated)
1. https://aws.amazon.com → **Create a free account**. Enter email, card, phone (identity + payment verification are mandatory).
2. Choose the **Free plan**; complete the onboarding "activities" to unlock the full credit (check the current amount/terms on the offer page — they change).
3. In **Billing → Budgets**, confirm alerts are allowed (Terraform also creates one).

## 2. Local prerequisites
- Terraform ≥ 1.6, AWS CLI.
- `aws configure` with an IAM user that has admin (or EC2 + EIP + Budgets) — **don't use the root user's keys**.
- An EC2 **key pair** for SSH:
  ```bash
  aws ec2 create-key-pair --key-name ghr --query KeyMaterial --output text > ~/.ssh/ghr.pem && chmod 600 ~/.ssh/ghr.pem
  ```

## 3. Configure + apply
```bash
cd infra/aws
cp terraform.tfvars.example terraform.tfvars     # then edit
#   key_name         = "ghr"
#   ssh_ingress_cidr = "<your-ip>/32"   (curl ifconfig.me)
#   alert_email      = "you@example.com"
terraform init
terraform plan
terraform apply
```
Outputs print the Elastic IP + the finish steps.

## 4. Bring the stack up (one-time, on the host)
```bash
ssh -i ~/.ssh/ghr.pem ec2-user@<elastic-ip>
cd /opt/ghr
cp .env.example .env && vi .env        # Supabase DB role+URL, SUPABASE_JWKS_URI, GHR_CORS_ORIGINS, GHR_DOMAIN
docker login ghcr.io -u <github-user> -p <PAT-read:packages>   # or set the GHCR packages to public
docker compose up -d
docker compose ps
```
First push the images from CI (tag `v*` → `deploy.yml`) or locally: `mvn -f backend/pom.xml -pl tracker-service,ingestion-service,api-gateway,watchlist-service jib:build -Djib.to.tags=v1.0.0`.

## 5. DNS + TLS + frontend
- Point an A record (e.g. `api.yourdomain.com`) at the Elastic IP; set `GHR_DOMAIN=api.yourdomain.com` in `.env` and `docker compose up -d` again — Caddy auto-issues TLS.
- In Vercel set `NEXT_PUBLIC_API_BASE=https://api.yourdomain.com` and redeploy.

## 6. Verify
```bash
curl https://api.yourdomain.com/api/v1/diseases
curl http://<elastic-ip>/actuator/health   # via gateway path if exposed
```

## 7. Stop the bill
```bash
terraform destroy      # removes the instance, EIP, SG, budget
```
EBS snapshots / Elastic IPs left attached to nothing still cost money — `destroy` clears them.
