# Meu Treino (APK pessoal)

App de treino do Júlio, empacotado como aplicativo Android com o Capacitor. Uso pessoal, não é publicado em loja.

## Como baixar e instalar
1. No celular, abra **Releases** deste repositório (lado direito da página inicial do repositório) e baixe o arquivo `MeuTreino-v1.0.X.apk` mais recente.
2. Ao abrir o arquivo, o Android pede para permitir "instalar apps desta fonte": permita para o navegador ou o app de arquivos.
3. Versões novas instalam **por cima** da anterior, sem apagar os dados (a assinatura é sempre a mesma).

## Como funciona
- `www/index.html`: o app (o mesmo da versão no Claude).
- `.github/workflows/gerar-apk.yml`: a cada envio para a branch `main`, o GitHub gera o APK e publica em Releases.
- `keystore/`: chave que assina o app, protegida pela senha guardada no segredo `SENHA_CHAVE` do repositório. Sem a senha, o arquivo não serve para nada. Precisa ser sempre a mesma para as atualizações instalarem por cima.
- `assets/`: ícone e tela de abertura.

## Dados
Nesta versão os dados ficam no próprio celular. Para trazer o histórico: aba **Montar** → **Importar backup** → escolha o arquivo `meu-treino-backup-AAAA-MM-DD.json` (pasta "Meu Treino – Backups" no Google Drive).
