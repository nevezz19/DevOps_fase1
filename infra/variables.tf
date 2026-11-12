variable "container_name" {
  description = "Nome do container Docker gerenciado pelo Terraform."
  type        = string
  default     = "devops-planos-api"

  validation {
    condition     = length(trimspace(var.container_name)) > 0
    error_message = "O nome do container nao pode ser vazio."
  }
}

variable "host_port" {
  description = "Porta local no computador que acessa a API (apenas localhost)."
  type        = number
  default     = 8080

  validation {
    condition     = var.host_port >= 1024 && var.host_port <= 65535
    error_message = "Use uma porta entre 1024 e 65535."
  }
}
