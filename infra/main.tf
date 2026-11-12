# Terraform gerencia a imagem e o container na máquina com Docker instalado.
resource "docker_image" "planos_api" {
  name = "devops-planos-api:local"

  build {
    context    = "${path.module}/.."
    dockerfile = "Dockerfile"
  }

  keep_locally = true
}

resource "docker_container" "planos_api" {
  name    = var.container_name
  image   = docker_image.planos_api.image_id
  restart = "unless-stopped"

  ports {
    internal = 8080
    external = var.host_port
    ip       = "127.0.0.1"
  }
}
