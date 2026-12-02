# 🙌 Site Oficial da Igreja Baluarte
🚧 Projeto em Desenvolvimento | Última atualização: 21/06/2025
> “Transformar fé em presença digital — com excelência, segurança e propósito.”

---

## 🛠️ Ferramentas Utilizadas

- **VS Code** – Edição e desenvolvimento geral
- **Lunacy** – Prototipagem visual e design de interface
- **Postman** – Testes de endpoints da API

---

## 💡 Tecnologias e Arquitetura

- **Spring Boot** – Backend com API RESTful, autenticação via JWT e Spring Security
- **ReactJS** – Interface web para membros, visitantes e administração (site responsivo)
- **Cloudinary** – Armazenamento de artigos e áudios da igreja (nuvem)
- **Java 25 (Temurin)** – Ambiente de execução do backend (imagens Docker)
- **Maven**

---

## 📱 Dispositivos Atendidos

- 📲 **Web & Mobile**: Usuário final e administração (ReactJS responsivo)

---

## 📅 Planeamento da Implementação

### ✅ Fase 1: Preparação
- [x] Criação do protótipo (Lunacy)
- [x] Definição das funcionalidades essenciais

### ✅ Fase 2: Desenvolvimento
- [x] Criação da API REST (Spring Boot)
- [x] Criação do Frontend:
  - [x] ReactJS (usuário + administração)

### 🔄 Fase 3: Integração da API
- [ ] Consumo da API no painel do **admin**
  - [x] Models
  - [ ] Services
  - [ ] Fetch de dados
  - [ ] Testes de inserção
- [ ] Consumo da API no **site do usuário**
  - [ ] Models
  - [ ] Services
  - [ ] Fetch de dados
  - [ ] Testes de inserção

### 🔬 Fase 4: Testes & Validação
- [ ] Testes de fluxo e usabilidade
- [ ] Revisão com equipe da igreja

### 🚀 Fase 5: Lançamento
- [ ] Apresentação oficial
- [ ] Documentação do sistema
- [ ] Publicação online

---
### Como rodar api
``` bash
mvn spring-boot:run -f api/pom.xml \
  -Dspring-boot.run.jvmArguments="-Xms256m -Xmx512m"
  ```

## Deploy no Render

O frontend e a API comunicam através de `/api` no mesmo domínio do site. O serviço Docker
do frontend encaminha esses pedidos para `baluarte-api.onrender.com` e ajusta o caminho
dos cookies de autenticação, evitando depender de cookies de terceiros do browser.

No Render, configura `VITE_GOOGLE_CLIENT_ID` no serviço `baluarte-web` com o mesmo ID
público configurado como `GOOGLE_CLIENT_ID` no serviço `baluarte-api`. Não definas
`VITE_API_URL` para o domínio direto da API no frontend publicado.



## 🙏 Agradecimentos

A Deus, por ter despertado a visão e mantido acesa a chama da motivação — mesmo nos dias mais difíceis.  
À Igreja Baluarte, por todo apoio direto e indireto, por cada palavra, oração e espaço dado para que este projeto florescesse.

---

## 🧭 Reflexão Final

> “Programar para Deus é mais do que código — é plantar presença no digital onde vidas podem ser tocadas.”  
>  
> — *Leovigildo João, Fase do Flow, Junho 2025*
