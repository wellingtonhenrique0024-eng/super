# SuperPlay — Painel Administrativo Web Externo

Este painel funciona **fora do aplicativo Android**, diretamente no navegador, para administrar:
- **Clientes (Linhas)** com geração de usuário/senha, validade (+30 dias), bloqueio, cópia de acesso para o app e link **M3U+**.
- **Revendedores** com controle de créditos (`+10`, `+50`, `-1`), nível e suspensão.
- **Fontes XUI.one e Listas M3U** com sincronização via `player_api.php` e `api.php` do XUI.one.
- **Portal APK** para configurar e distribuir o link de download do `SuperPlay.apk` no seu site.

## Como publicar / usar no navegador
1. Hospede a pasta `web-admin` (por exemplo via Firebase Hosting, Vercel, Netlify ou seu próprio servidor web HTTPS).
2. No **Firebase Console** do projeto `gen-lang-client-0240992938`, abra **Authentication > Settings > Authorized domains** e adicione o domínio onde você publicou o painel (para que o login com Google funcione).
3. Para que o navegador consiga chamar diretamente a API do seu painel **XUI.one**, certifique-se de que o servidor XUI.one esteja em HTTPS (ou habilite cabeçalhos CORS para o domínio do seu painel administrativo).

## Como os clientes usam o App SuperPlay
O aplicativo Android/TV/Desktop (**SuperPlay**) exibe apenas a tela de **Login e Senha** (compatível com XUI.one `player_api.php` ou URL/texto M3U) e o catálogo de **TV ao Vivo, Filmes, Séries e Favoritos**.
