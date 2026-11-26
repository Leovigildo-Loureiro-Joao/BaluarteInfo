# Templates de email — Igreja Baluarte

Templates HTML autónomos, em português, com identidade visual preta e dourada e cabeçalho tipográfico.

## Ficheiros
- `galeria.html`
- `limite-inscritos.html`
- `lembrete.html`
- `vistos.html`

## Placeholders
Substitui os placeholders `{{...}}` antes de enviar o email:
- Comuns: `{{ano}}`, `{{urlPortal}}`
- Galeria: `{{nome}}`, `{{actividade}}`, `{{urlGaleria}}`
- Limite de inscrições: `{{nome}}`, `{{actividade}}`, `{{urlActividade}}`
- Lembrete: `{{nome}}`, `{{actividade}}`, `{{data}}`, `{{urlActividade}}`
- Vistos: `{{nome}}`, `{{titulo}}`, `{{total}}`, `{{urlConteudo}}`

## Integração
Os ficheiros são HTML puro e não dependem de Thymeleaf. Carrega o ficheiro correspondente como texto e substitui cada placeholder pelos valores reais. Faz escape de conteúdo dinâmico antes de o inserir no HTML (por exemplo, nomes e títulos) e valida os URLs antes de os usar em `href`.

O template `vistos.html` foi redigido para comunicação administrativa à equipa responsável pelo portal, não como mensagem geral para todos os membros.

Os templates são apenas a camada de apresentação. O envio, persistência, retries e regras de destinatários continuam sob responsabilidade dos serviços existentes.
