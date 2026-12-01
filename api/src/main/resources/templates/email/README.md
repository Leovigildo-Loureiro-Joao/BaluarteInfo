# Templates de email — Igreja Baluarte

Templates HTML autónomos, em português, com identidade visual preta e vermelha (vermelho do site `#CB2020`) e cabeçalho tipográfico.

## Ficheiros
- `galeria.html`
- `limite-inscritos.html`
- `lembrete.html`
- `vistos.html`
- `artigo.html`
- `video.html`
- `inscricao.html`
- `password-recovery.html`

## Placeholders
Substitui os placeholders `{{...}}` antes de enviar o email:
- Comuns: `{{ano}}`, `{{urlPortal}}`
- Galeria: `{{nome}}`, `{{actividade}}`, `{{urlGaleria}}`
- Limite de inscrições: `{{nome}}`, `{{actividade}}`, `{{urlActividade}}`
- Lembrete: `{{nome}}`, `{{actividade}}`, `{{data}}`, `{{urlActividade}}`
- Vistos: `{{nome}}`, `{{titulo}}`, `{{total}}`, `{{urlConteudo}}`
- Artigo: `{{nome}}`, `{{titulo}}`, `{{urlConteudo}}`
- Vídeo: `{{nome}}`, `{{actividade}}`, `{{urlVideo}}`
- Inscrição: `{{nome}}`, `{{email}}`, `{{telefone}}`, `{{idInscrito}}`, `{{actividade}}`, `{{moderador}}`, `{{dataHora}}`, `{{programacao}}` (lista), `{{urlActividade}}`
- Recuperação da palavra-passe: `nome`, `resetLink`, `validadeMinutos` (variáveis Thymeleaf)

## Integração
Os ficheiros `galeria.html`, `limite-inscritos.html`, `lembrete.html` e `vistos.html` são HTML puro e não dependem de Thymeleaf: carrega o ficheiro correspondente como texto e substitui cada placeholder pelos valores reais.

Os ficheiros `artigo.html`, `video.html`, `inscricao.html` e `password-recovery.html` usam sintaxe Thymeleaf (`th:text`, `th:href`, `th:each`) e são processados por `EmailTemplateService` com prefixo `email/`. As variáveis comuns `ano` e `urlPortal` são preenchidas pelo próprio serviço.

Em todos os casos, faz escape de conteúdo dinâmico antes de o inserir no HTML (por exemplo, nomes e títulos) e valida os URLs antes de os usar em `href`.

O template `vistos.html` foi redigido para comunicação administrativa à equipa responsável pelo portal, não como mensagem geral para todos os membros.

Os templates são apenas a camada de apresentação. O envio, persistência, retries e regras de destinatários continuam sob responsabilidade dos serviços existentes.
