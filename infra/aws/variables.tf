variable "region" {
  description = "AWS region (us-east-1 is cheapest and has the most capacity)."
  type        = string
  default     = "us-east-1"
}

variable "instance_type" {
  description = "EC2 size. 4 Spring services + Redis + Caddy need ~4 GB; t3.medium is the safe default. t3.small (2 GB) is cheaper but tight."
  type        = string
  default     = "t3.medium"
}

variable "key_name" {
  description = "Name of an existing EC2 key pair for SSH (create one in the console or with `aws ec2 create-key-pair`)."
  type        = string
}

variable "ssh_ingress_cidr" {
  description = "CIDR allowed to SSH (port 22). Set to YOUR.IP/32 — never 0.0.0.0/0. Find it: curl ifconfig.me"
  type        = string
}

variable "budget_limit_usd" {
  description = "Monthly AWS spend cap that triggers email alerts (protects your free credits)."
  type        = number
  default     = 50
}

variable "alert_email" {
  description = "Email to receive budget alerts."
  type        = string
}

variable "root_volume_gb" {
  description = "Root EBS size (GB)."
  type        = number
  default     = 20
}
