output "public_ip" {
  description = "Elastic IP of the backend host (point your DNS A record here)."
  value       = aws_eip.ghr.public_ip
}

output "ssh" {
  description = "SSH into the host."
  value       = "ssh ec2-user@${aws_eip.ghr.public_ip}"
}

output "next_steps" {
  description = "Finish bringing the stack up."
  value       = <<-EOT
    1. ssh ec2-user@${aws_eip.ghr.public_ip}
    2. cd /opt/ghr && cp .env.example .env && vi .env   # Supabase DB role, JWKS, CORS origin, GHR_DOMAIN
    3. docker login ghcr.io -u <github-user> -p <PAT-with-read:packages>   # or make the GHCR packages public
    4. docker compose up -d
    5. Point your domain's A record at ${aws_eip.ghr.public_ip}; Caddy auto-issues TLS.
  EOT
}
