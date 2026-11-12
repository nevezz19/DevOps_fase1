output "url_health" {
  description = "Endpoint HTTP de monitoramento local."
  value       = "http://localhost:${var.host_port}/health"
}

output "url_planos" {
  description = "Endpoint HTTP da listagem de planos."
  value       = "http://localhost:${var.host_port}/planos"
}
